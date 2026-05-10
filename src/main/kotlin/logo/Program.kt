package org.smakosz.logo_lsp.logo

import org.eclipse.lsp4j.Position
import org.eclipse.lsp4j.Range
import org.eclipse.lsp4j.SemanticTokenTypes
import org.eclipse.lsp4j.jsonrpc.messages.Either

interface Visitor {
    fun visitCall(expr: Expr.Call) = Unit

    fun visitTo(expr: Expr.To) = Unit
}

enum class Primitive(val arity: Int?) {
    Make(2),
    Name(2),
    To(null),
    Define(2),
    Add(2),
    Sub(2),
    Mul(2),
    Div(2),
    Mod(2),
    Pow(2),
    Equal(2),
    Lt(2),
    Gt(2),
    Leq(2),
    Geq(2)
}

private val OPERATORS = listOf("Add", "Sub", "Mul", "Div", "Mod", "Pow", "Equal", "Lt", "Gt", "Leq", "Geq")
val PRIMITIVES = Primitive.entries.filter { it.name !in OPERATORS }.associateBy { it.name.lowercase() }

sealed class Procedure(val token: Token) {
    class Prim(val prim: Primitive, token: Token) : Procedure(token)
    class User(token: Token) : Procedure(token)
}

fun Range.join(other: Range?): Range {
    if (other == null) return this
    return if (start.line < other.end.line || start.line == other.end.line && start.character < other.end.character) {
        Range(start, other.end)
    } else {
        Range(other.start, end)
    }
}

sealed interface Expr {
    val range: Range
    data class Literal(val item: Item) : Expr {
        override val range: Range = item.range
        override fun emitTokens(emit: (Span, String) -> Unit) {
            item.emitTokens(emit)
        }
    }
    data class ListExpr(val start: Token, val content: Block, val end: Token?) : Expr {
        override val range: Range = start.span.range.join(content.range).join(end?.span?.range)
        override fun emitTokens(emit: (Span, String) -> Unit) {
            emit(start.span, SemanticTokenTypes.Operator)
            content.emitTokens(emit)
            if (end != null) emit(end.span, SemanticTokenTypes.Operator)
        }
        override fun accept(visitor: Visitor) {
            content.accept(visitor)
        }
    }
    // Due to potentially erroneous scripts, the ending paren may not be present
    data class Nested(val start: Token.OpenParen, val content: Block, val end: Token.CloseParen?) : Expr {
        override val range: Range = start.span.range.join(content.range).join(end?.span?.range)
        override fun emitTokens(emit: (Span, String) -> Unit) {
            emit(start.span, SemanticTokenTypes.Operator)
            content.emitTokens(emit)
            if (end != null) emit(end.span, SemanticTokenTypes.Operator)
        }
        override fun accept(visitor: Visitor) {
            content.accept(visitor)
        }
    }
    data class To(
        val token: Token.Ident,
        val name: Token?,
        val params: List<Expr>,
        val body: Block,
        val end: Token.Ident?
    ) : Expr {
        override val range: Range = token.span.range
            .join(name?.span?.range)
            .join(params.lastOrNull()?.range)
            .join(body.range)
            .join(end?.span?.range)

        override fun emitTokens(emit: (Span, String) -> Unit) {
            emit(token.span, SemanticTokenTypes.Keyword)
            if (name != null) emit(name.span, SemanticTokenTypes.Function)
            for (param in params) {
                param.emitTokens { span, _ -> emit(span, SemanticTokenTypes.Parameter) }
            }
            body.emitTokens(emit)
            if (end != null) emit(end.span, SemanticTokenTypes.Keyword)
        }

        override fun accept(visitor: Visitor) {
            visitor.visitTo(this)
            body.accept(visitor)
        }
    }
    data class Call(val procedure: Procedure, val params: List<Expr>, val trueParams: List<Expr>) : Expr {
        override val range = procedure.token.span.range.join(params.lastOrNull()?.range)
        override fun emitTokens(emit: (Span, String) -> Unit) {
            if (procedure.token is Token.Op && trueParams.isNotEmpty()) {
                // Switch back so that first operand is on the left
                var operandsEmitted = 0
                for (param in params) {
                    if (param !is Comment) {
                        if (++operandsEmitted == 2) {
                            emit(procedure.token.span, SemanticTokenTypes.Operator)
                        }
                    }
                    param.emitTokens(emit)
                }

                if (operandsEmitted < 2) {
                    emit(procedure.token.span, SemanticTokenTypes.Operator)
                }
            } else {
                emit(procedure.token.span, SemanticTokenTypes.Function)
                for (param in params) {
                    param.emitTokens(emit)
                }
            }
        }

        override fun accept(visitor: Visitor) {
            visitor.visitCall(this)
            for (param in params) {
                param.accept(visitor)
            }
        }
    }
    data class Comment(val comment: Token) : Expr {
        override val range: Range = comment.span.range
        override fun emitTokens(emit: (Span, String) -> Unit) {
            emit(comment.span, SemanticTokenTypes.Comment)
        }
    }

    fun emitTokens(emit: (Span, String) -> Unit)
    fun accept(visitor: Visitor) = Unit
}

private data class Frame(
    val arity: Int?,
    val procedure: Procedure,
    var accumulatedParams: Int = 0,
    val params: MutableList<Expr> = mutableListOf(),
)

private class BlockBuilder(
    val expressions: MutableList<Expr> = mutableListOf(),
    val frames: MutableList<Frame> = mutableListOf(),
    var ending: Either<Token.CloseParen, Token.Ident>? = null,
) {
    fun pushExpr(expr: Expr) {
        if (frames.isEmpty()) {
            expressions += expr
        } else {
            frames.last().accumulatedParams++
            frames.last().params += expr
        }
    }

    fun pushComment(comment: Expr.Comment) {
        if (frames.isEmpty()) {
            expressions += comment
        } else {
            frames.last().params += comment
        }
    }
}

private fun parseBlock(it: Iterator<Item>, breakOnEnd: Boolean): Pair<Block, Either<Token.CloseParen, Token.Ident>?> {
    val builder = BlockBuilder()

    while (it.hasNext()) {
        // If a literal of some sort, push to the parameter stack.
        // Otherwise, it's a call. Push a frame
        when (val item = it.next()) {
            is Item.Word, is Item.Number, is Item.Container -> {
                builder.pushExpr(Expr.Literal(item))
            }
            is Item.Comment -> {
                builder.pushComment(Expr.Comment(item.token))
            }
            is Item.Call -> {
                if (breakOnEnd && item.token.name == "end") {
                    builder.ending = Either.forRight(item.token)
                    break
                }

                if (item.token.name == "to") {
                    // Next non-comment token is the name
                    var next: Item? = null
                    while (it.hasNext()) {
                        next = it.next()
                        if (next !is Item.Comment) break
                    }
                    val (content, ending) = parseBlock(it, true)
                    val name = (next as? Item.Call)?.token
                    val params = content.expressions.takeWhile {
                        (it is Expr.Literal && it.item is Item.Container) || it is Expr.Comment
                    }
                    val body = Block(content.expressions.drop(params.size))

                    builder.pushExpr(Expr.To(item.token, name, params, body, ending?.right))
                }

                builder.frames += PRIMITIVES[item.token.name]?.let {
                    Frame(it.arity, Procedure.Prim(it, item.token))
                } ?: Frame(null, Procedure.User(item.token))
            }
            is Item.Op -> {
                val prim = when(item.token) {
                    is Token.Op.Plus -> Primitive.Add
                    is Token.Op.Minus -> Primitive.Sub
                    is Token.Op.Asterisk -> Primitive.Mul
                    is Token.Op.Slash -> Primitive.Div
                    is Token.Op.Pow -> Primitive.Pow
                    is Token.Op.Percent -> Primitive.Mod
                    is Token.Op.Equal -> Primitive.Equal
                    is Token.Op.Gt -> Primitive.Gt
                    is Token.Op.Lt -> Primitive.Lt
                    is Token.Op.Leq -> Primitive.Leq
                    is Token.Op.Geq -> Primitive.Geq
                }
                builder.frames += Frame(prim.arity, Procedure.Prim(prim, item.token))
            }
            is Item.ImmediateList -> {
                builder.pushExpr(Expr.ListExpr(item.start, parseBlock(item.items.iterator(), false).first, item.end))
            }
            is Item.LazyList -> {
                builder.pushExpr(Expr.ListExpr(item.start, parseBlock(item.items.iterator(), false).first, item.end))
            }
            is Item.OpenParen -> {
                val (block, paren) = parseBlock(it, false)
                builder.pushExpr(Expr.Nested(item.token, block, paren?.left))
            }
            is Item.CloseParen -> {
                builder.ending = Either.forLeft(item.token)
                break
            }
        }

        while (builder.frames.isNotEmpty() && builder.frames.last().accumulatedParams == builder.frames.last().arity) {
            val last = builder.frames.removeLast()
            builder.pushExpr(
                Expr.Call(last.procedure, last.params, last.params.filter { it !is Expr.Comment })
            )
        }
    }
    while (builder.frames.isNotEmpty()) {
        val last = builder.frames.removeLast()
        builder.pushExpr(
            Expr.Call(last.procedure, last.params, last.params.filter { it !is Expr.Comment })
        )
    }

    return Block(builder.expressions) to builder.ending
}

class Block(val expressions: List<Expr>) {
    val range = (expressions.firstOrNull()?.range ?: Range(Position(0, 0), Position(0, 0)))
        .join(expressions.lastOrNull()?.range)
    fun emitTokens(emit: (Span, String) -> Unit) {
        for (expr in expressions) {
            expr.emitTokens(emit)
        }
    }

    fun accept(visitor: Visitor) {
        for (expr in expressions) {
            expr.accept(visitor)
        }
    }
}

class Program(file: File) {
    val block: Block
    init {
        // As ugly as that sounds, we're gonna treat ALL operators as right-associative
        // and not care about EMDAS. Fortunately, we never actually have to. As such, we
        // push every operator in front of its first operand.
        // This is to make parsing much easier.
        var items = mutableListOf<Item>()
        var lhs = mutableListOf<Item>()
        for (item in file.items) {
            when (item) {
                is Item.Comment -> {
                    lhs += item
                }

                is Item.Op -> {
                    items += item
                    items.addAll(lhs)
                    lhs.clear()
                }

                else -> {
                    items.addAll(lhs)
                    lhs.clear()
                    lhs += item
                }
            }
        }

        items.addAll(lhs)

        this.block = parseBlock(items.iterator(), false).first
    }

    fun emitTokens(emit: (Span, String) -> Unit) {
        block.emitTokens(emit)
    }

    fun accept(visitor: Visitor) {
        block.accept(visitor)
    }
}
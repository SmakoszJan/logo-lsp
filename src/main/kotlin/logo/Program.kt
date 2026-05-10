package org.smakosz.logo_lsp.logo

import org.eclipse.lsp4j.SemanticTokenTypes

sealed class Expr {
    class Literal(val item: Item) : Expr() {
        override fun emitTokens(emit: (Span, String) -> Unit) {
            item.emitTokens(emit)
        }
    }
    class ListExpr(val start: Token, val content: Block, val end: Token?) : Expr() {
        override fun emitTokens(emit: (Span, String) -> Unit) {
            emit(start.span, SemanticTokenTypes.Operator)
            content.emitTokens(emit)
            if (end != null) emit(end.span, SemanticTokenTypes.Operator)
        }
    }
    // Due to potentially erroneous scripts, the ending paren may not be present
    class Nested(val start: Token.OpenParen, val content: Block, val end: Token.CloseParen?) : Expr() {
        override fun emitTokens(emit: (Span, String) -> Unit) {
            emit(start.span, SemanticTokenTypes.Operator)
            content.emitTokens(emit)
            if (end != null) emit(end.span, SemanticTokenTypes.Operator)
        }
    }
    class Call(val procedure: Token, val params: List<Expr>) : Expr() {
        override fun emitTokens(emit: (Span, String) -> Unit) {
            emit(
                procedure.span,
                if (procedure is Token.Op) SemanticTokenTypes.Operator else SemanticTokenTypes.Function
            )
            for (param in params) {
                param.emitTokens(emit)
            }
        }
    }
    class Comment(val comment: Token) : Expr() {
        override fun emitTokens(emit: (Span, String) -> Unit) {
            emit(comment.span, SemanticTokenTypes.Comment)
        }
    }

    abstract fun emitTokens(emit: (Span, String) -> Unit)
}

private data class Frame(val arity: Int?, val procedure: Token, val params: MutableList<Expr>)

private fun parseBlock(it: Iterator<Item>): Pair<Block, Token.CloseParen?> {
    val expressions = mutableListOf<Expr>()
    val frames = mutableListOf<Frame>()
    var ending = null as Token.CloseParen?

    while (it.hasNext()) {
        // If a literal of some sort, push to the parameter stack.
        // Otherwise, it's a call. Push a frame
        when (val item = it.next()) {
            is Item.Word, is Item.Number, is Item.Container -> {
                if (frames.isEmpty()) {
                    expressions += Expr.Literal(item)
                } else {
                    frames.last().params += Expr.Literal(item)
                }
            }
            is Item.Comment -> {
                if (frames.isEmpty()) {
                    expressions += Expr.Comment(item.token)
                } else {
                    frames.last().params += Expr.Comment(item.token)
                }
            }
            is Item.Call -> {
                frames += Frame(null, item.token, mutableListOf())
            }
            is Item.Op -> {
                frames += Frame(null, item.token, mutableListOf())
            }
            is Item.ImmediateList -> {
                if (frames.isEmpty()) {
                    expressions +=
                        Expr.ListExpr(item.start, parseBlock(item.items.iterator()).first, item.end)
                } else {
                    frames.last().params += Expr.ListExpr(
                        item.start, parseBlock(item.items.iterator()).first, item.end
                    )
                }
            }
            is Item.LazyList -> {
                if (frames.isEmpty()) {
                    expressions +=
                        Expr.ListExpr(item.start, parseBlock(item.items.iterator()).first, item.end)
                } else {
                    frames.last().params += Expr.ListExpr(
                        item.start, parseBlock(item.items.iterator()).first, item.end
                    )
                }
            }
            is Item.OpenParen -> {
                val (block, paren) = parseBlock(it)
                if (frames.isEmpty()) {
                    expressions += Expr.Nested(item.token, block, paren)
                } else {
                    frames.last().params += Expr.Nested(item.token, block, paren)
                }
            }
            is Item.CloseParen -> {
                ending = item.token
                break
            }
        }
    }

    if (frames.isNotEmpty()) {
        val last = frames.removeLast()
        var expr = Expr.Call(last.procedure, last.params)

        while (frames.isNotEmpty()) {
            frames.last().params += expr
            expr = Expr.Call(frames.last().procedure, frames.removeLast().params)
        }

        expressions += expr
    }

    return Block(expressions) to ending
}

class Block(val expressions: List<Expr>) {
    fun emitTokens(emit: (Span, String) -> Unit) {
        for (expr in expressions) {
            expr.emitTokens(emit)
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
        var op = null as Item.Op?
        for (item in file.items) {
            if (item is Item.Op) {
                op = item
            } else {
                if (op != null) {
                    items.add(op)
                    op = null
                }
                items.add(item)
            }
        }

        this.block = parseBlock(items.iterator()).first
    }

    fun emitTokens(emit: (Span, String) -> Unit) {
        block.emitTokens(emit)
    }
}
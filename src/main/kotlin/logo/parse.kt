package org.smakosz.logo_lsp.logo

import org.eclipse.lsp4j.Range
import org.eclipse.lsp4j.SemanticTokenTypes

sealed interface Item {
    val range: Range
    fun emitTokens(emit: (Span, String) -> Unit)

    data class Container(val token: Token.Container) : Item {
        override val range: Range = token.span.range
        override fun emitTokens(emit: (Span, String) -> Unit) {
            emit(token.span, SemanticTokenTypes.Variable)
        }
    }
    data class Comment(val token: Token.Comment) : Item {
        override val range: Range = token.span.range
        override fun emitTokens(emit: (Span, String) -> Unit) {
            emit(token.span, SemanticTokenTypes.Comment)
        }
    }
    data class Word(val token: Token.StrLit) : Item {
        override val range: Range = token.span.range
        override fun emitTokens(emit: (Span, String) -> Unit) {
            emit(token.span, SemanticTokenTypes.String)
        }
    }
    data class Number(val token: Token.Number) : Item {
        override val range: Range = token.span.range
        override fun emitTokens(emit: (Span, String) -> Unit) {
            emit(token.span, SemanticTokenTypes.Number)
        }
    }
    data class Call(val token: Token.Ident) : Item {
        override val range: Range = token.span.range
        override fun emitTokens(emit: (Span, String) -> Unit) {
            emit(token.span, SemanticTokenTypes.Function)
        }
    }
    data class Op(val token: Token.Op) : Item {
        override val range: Range = token.span.range
        override fun emitTokens(emit: (Span, String) -> Unit) {
            emit(token.span, SemanticTokenTypes.Operator)
        }
    }
    // Technically, tokens not separated by whitespace are treated by
    // the Logo implementation mimicked here as "cojoined". As in
    // `butfirst [(2)] = []` while `butfirst [( 2)] = [(]
    // While we will match the behavior of parentheses as individual
    // items (this is pretty simple actually), we will ignore the joining
    // behavior. As long as we don't perform overly ambitious analysis,
    // it doesn't make a difference. In the real world, however,
    // we would probably have to eventually match it. As such, I feel obligated to note that
    // TODO: Joining tokens not separated by whitespace
    data class LazyList(val start: Token.ListStart, val items: List<Item>, val end: Token.ListEnd?) : Item {
        override val range: Range = start.span.range.join(items.lastOrNull()?.range).join(end?.span?.range)
        override fun emitTokens(emit: (Span, String) -> Unit) {
            emit(start.span, SemanticTokenTypes.Operator)
            items.forEach { it.emitTokens(emit) }
            if (end != null) emit(end.span, SemanticTokenTypes.Operator)
        }
    }
    data class ImmediateList(
        val start: Token.CurlyListStart,
        val items: List<Item>,
        val end: Token.CurlyListEnd?
    ) : Item {
        override val range: Range = start.span.range.join(items.lastOrNull()?.range).join(end?.span?.range)
        override fun emitTokens(emit: (Span, String) -> Unit) {
            emit(start.span, SemanticTokenTypes.Operator)
            items.forEach { it.emitTokens(emit) }
            if (end != null) emit(end.span, SemanticTokenTypes.Operator)
        }
    }
    data class OpenParen(val token: Token.OpenParen) : Item {
        override val range: Range = token.span.range
        override fun emitTokens(emit: (Span, String) -> Unit) {
            emit(token.span, SemanticTokenTypes.Operator)
        }
    }
    data class CloseParen(val token: Token.CloseParen) : Item {
        override val range: Range = token.span.range
        override fun emitTokens(emit: (Span, String) -> Unit) {
            emit(token.span, SemanticTokenTypes.Operator)
        }
    }
}

// Semantically, a file is a list of statements. The issue with that approach is that
// we don't really have a way of separating individual statements. Logo functions more
// as a polish notation stack machine. As such, we simply interpret
// a file as a list of items. We will also interpret TO as a function.
// We will also accept operators and common parenthesis at face value
// as they don't get interpreted in lists
class File(val items: List<Item>)

fun parse(tokens: Iterable<Token>, errors: MutableList<in LogoError.Parse>): File {
    val it = tokens.iterator()
    val stack = mutableListOf<MutableList<Item>>()
    val listStack = mutableListOf<Token>()
    var items = mutableListOf<Item>()

    while (it.hasNext()) {
        when (val token = it.next()) {
            is Token.Container -> items += Item.Container(token)
            is Token.Comment -> items += Item.Comment(token)
            is Token.StrLit -> items += Item.Word(token)
            is Token.Number -> items += Item.Number(token)
            is Token.Ident -> items += Item.Call(token)
            is Token.Op -> items += Item.Op(token)
            is Token.OpenParen -> items += Item.OpenParen(token)
            is Token.CloseParen -> items += Item.CloseParen(token)
            is Token.ListStart -> {
                stack += items
                items = mutableListOf()
                listStack += token
            }
            is Token.ListEnd -> {
                if (listStack.isNotEmpty() && listStack.last() is Token.ListStart) {
                    val start = listStack.removeLast() as Token.ListStart
                    val list = Item.LazyList(start, items, token)
                    items = stack.removeLast()
                    items += list
                } else {
                    errors.add(LogoError.Parse.UnexpectedToken(token))
                }
            }
            is Token.CurlyListStart -> {
                stack += items
                items = mutableListOf()
                listStack += token
            }
            is Token.CurlyListEnd -> {
                if (listStack.isNotEmpty() && listStack.last() is Token.CurlyListStart) {
                    val start = listStack.removeLast() as Token.CurlyListStart
                    val list = Item.ImmediateList(start, items, token)
                    items = stack.removeLast()
                    items += list
                } else {
                    errors.add(LogoError.Parse.UnexpectedToken(token))
                }
            }
        }
    }

    if (stack.isNotEmpty()) {
        errors.add(LogoError.Parse.MissingClosingBracket(listStack.last()))
    }
    while (stack.isNotEmpty()) {
        val start = listStack.removeLast()
        if (start is Token.ListStart) {
            val list = Item.LazyList(start, items, null)
            items = stack.removeLast()
            items += list
        } else if (start is Token.CurlyListStart) {
            val list = Item.ImmediateList(start, items, null)
            items = stack.removeLast()
            items += list
        }
    }

    return File(items)
}
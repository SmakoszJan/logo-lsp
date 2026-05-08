package org.smakosz.logo_lsp.logo

sealed class Item {
    data class Container(val token: Token.Container) : Item()
    data class Word(val token: Token.StrLit) : Item()
    data class Number(val token: Token.Number) : Item()
    data class Call(val token: Token.Ident) : Item()
    data class Op(val token: Token.Op) : Item()
    // Technically, tokens not separated by whitespace are treated by
    // the Logo implementation mimicked here as "cojoined". As in
    // `butfirst [(2)] = []` while `butfirst [( 2)] = [(]
    // While we will match the behavior of parentheses as individual
    // items (this is pretty simple actually), we will ignore the joining
    // behavior. As long as we don't perform overly ambitious analysis,
    // it doesn't make a difference. In the real world, however,
    // we would probably have to eventually match it. As such, I feel obligated to note that
    // TODO: Joining tokens not separated by whitespace
    data class LazyList(val items: List<Item>) : Item()
    data class ImmediateList(val items: List<Item>) : Item()
    data class OpenParen(val token: Token.OpenParen) : Item()
    data class CloseParen(val token: Token.CloseParen) : Item()
}

// Semantically, a file is a list of statements. The issue with that approach is that
// we don't really have a way of separating individual statements. Logo functions more
// as a polish notation stack machine. As such, we simply interpret
// a file as a list of items. We will also interpret TO as a function.
// We will also accept operators and common parenthesis at face value
// as they don't get interpreted in lists
class File(val items: List<Item>)

enum class ListType {
    LAZY, IMMEDIATE
}

fun parse(tokens: Iterable<Token>, errors: MutableList<in LogoError.Parse>): File {
    val it = tokens.iterator()
    val stack = mutableListOf<MutableList<Item>>()
    val listStack = mutableListOf<ListType>()
    var items = mutableListOf<Item>()

    while (it.hasNext()) {
        when (val token = it.next()) {
            is Token.Container -> items += Item.Container(token)
            is Token.StrLit -> items += Item.Word(token)
            is Token.Number -> items += Item.Number(token)
            is Token.Ident -> items += Item.Call(token)
            is Token.Op -> items += Item.Op(token)
            is Token.OpenParen -> items += Item.OpenParen(token)
            is Token.CloseParen -> items += Item.CloseParen(token)
            is Token.ListStart -> {
                stack += items
                items = mutableListOf()
                listStack += ListType.LAZY
            }
            is Token.ListEnd -> {
                if (listStack.isNotEmpty() && listStack.last() == ListType.LAZY) {
                    val list = Item.LazyList(items)
                    items = stack.removeLast()
                    items += list
                    listStack.removeLast()
                } else {
                    errors.add(LogoError.Parse.UnexpectedToken(token))
                }
            }
            is Token.CurlyListStart -> {
                stack += items
                items = mutableListOf()
                listStack += ListType.IMMEDIATE
            }
            is Token.CurlyListEnd -> {
                if (listStack.isNotEmpty() && listStack.last() == ListType.IMMEDIATE) {
                    val list = Item.ImmediateList(items)
                    items = stack.removeLast()
                    items += list
                    listStack.removeLast()
                } else {
                    errors.add(LogoError.Parse.UnexpectedToken(token))
                }
            }
        }
    }

    if (stack.isNotEmpty()) {
        errors.add(LogoError.Parse.MissingClosingBracket(listStack.last()))
    }

    return File(items)
}
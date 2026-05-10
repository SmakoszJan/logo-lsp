package org.smakosz.logo_lsp.logo

import org.eclipse.lsp4j.Position
import org.eclipse.lsp4j.Range
import java.util.Locale.getDefault

data class Span(val range: Range, val length: Int)

sealed class Token(val span: Span) {
    class Ident(val name: String, span: Span) : Token(span)
    class Number(val value: Double, span: Span) : Token(span)
    class StrLit(val value: String, span: Span) : Token(span) {
        override fun toString() = "StrLit($value)"
    }
    class Comment(val value: String, span: Span) : Token(span)
    class Container(val name: String, span: Span) : Token(span)
    class ListStart(pos: Position) : Token(Span(Range(pos, Position(pos.line, pos.character + 1)), 1))
    class ListEnd(pos: Position) : Token(Span(Range(pos, Position(pos.line, pos.character + 1)), 1))
    class CurlyListStart(pos: Position) : Token(Span(Range(pos, Position(pos.line, pos.character + 1)), 1))
    class CurlyListEnd(pos: Position) : Token(Span(Range(pos, Position(pos.line, pos.character + 1)), 1))
    class OpenParen(pos: Position) : Token(Span(Range(pos, Position(pos.line, pos.character + 1)), 1))
    class CloseParen(pos: Position) : Token(Span(Range(pos, Position(pos.line, pos.character + 1)), 1))
    sealed class Op(span: Span) : Token(span) {
        class Plus(pos: Position) : Op(Span(Range(pos, Position(pos.line, pos.character + 1)), 1))
        class Minus(pos: Position) : Op(Span(Range(pos, Position(pos.line, pos.character + 1)), 1))
        class Asterisk(pos: Position) : Op(Span(Range(pos, Position(pos.line, pos.character + 1)), 1))
        class Slash(pos: Position) : Op(Span(Range(pos, Position(pos.line, pos.character + 1)), 1))
        class Percent(pos: Position) : Op(Span(Range(pos, Position(pos.line, pos.character + 1)), 1))
        class Equal(pos: Position) : Op(Span(Range(pos, Position(pos.line, pos.character + 1)), 1))
        class Gt(pos: Position) : Op(Span(Range(pos, Position(pos.line, pos.character + 1)), 1))
        class Lt(pos: Position) : Op(Span(Range(pos, Position(pos.line, pos.character + 1)), 1))
        class Geq(range: Range) : Op(Span(range, 2))
        class Leq(range: Range) : Op(Span(range, 2))
    }
}

data class SourceChar(val char: Char?, val escaped: Boolean) {
    fun isDigit() = char != null && char.isDigit()
    fun isWhitespace() = !escaped && char != null && char.isWhitespace()
}

/** Iterates chars, allows peeking, keeps track of position.
 * Also handles backslashes - they escape whitespace and themselves. */
class SourceIterator(private val it: Iterator<Char>): Iterator<SourceChar> {
    private var peeked: SourceChar? = null
    private var _offset = 0
    val offset get() = _offset
    private var _pos: Position = Position(0, 0)
    private var slashSkipped = false
    val pos get() = _pos

    fun tryPeek(): SourceChar? {
        if (peeked != null) return peeked
        if (!it.hasNext()) return null

        val res = it.next()
        if (res == '\\') {
            peeked = SourceChar(if (it.hasNext()) it.next() else null, true)
            slashSkipped = true
        } else {
            peeked = SourceChar(res, false)
        }

        return peeked
    }

    /** Throws `NoSuchElementException` if the iterator is empty. */
    fun peek() = tryPeek() ?: throw NoSuchElementException()

    // I suppose this shouldn't mutate, but we need a lookahead
    override fun hasNext(): Boolean {
        tryPeek()
        return peeked != null
    }

    override fun next(): SourceChar {
        val next = peek()

        _pos = if (next.char == '\n') {
            Position(_pos.line + 1, 0)
        } else {
            Position(_pos.line, _pos.character + if (slashSkipped) 2 else 1)
        }
        _offset += if (slashSkipped) 2 else 1

        slashSkipped = false
        peeked = null
        return next
    }
}

val BRACKETS = listOf('[', ']', '(', ')', '{', '}')
val OPERATORS = listOf('+', '-', '*', '/', '%', '=', '<', '>', '^')
val INDICATORS = listOf(':', '"', ';')

fun readNumber(it: SourceIterator): Double {
    val neg = it.peek().char == '-'
    if (neg) it.next()

    var result = 0.0
    var hasDecimal = false
    while (it.hasNext()) {
        val c = it.peek()
        if (c.isDigit()) {
            result = result * 10 + (c.char!! - '0')
        } else if (c.char == '.') {
            if (hasDecimal) break
            hasDecimal = true
        } else break

        it.next()
    }

    return if (neg) -result else result
}

/** Identifiers are broken by whitespace, brackets, and operators. */
fun readIdentifier(it: SourceIterator): String {
    val result = StringBuilder()
    while (it.hasNext()) {
        val c = it.peek()
        if (c.isWhitespace() || !c.escaped && (c.char in OPERATORS || c.char in BRACKETS || c.char == ';')) {
            break
        }

        it.next()
        result.append(c.char)
    }

    return result.toString().lowercase(getDefault())
}

/** String literals are only broken by whitespace or brackets. */
fun readStrLit(it: SourceIterator): String {
    val result = StringBuilder()
    while (it.hasNext()) {
        val c = it.peek()
        if (c.isWhitespace() || !c.escaped && (c.char in BRACKETS || c.char == ';')) {
            break
        }

        it.next()
        result.append(c.char)
    }

    return result.toString()
}

fun readComment(it: SourceIterator): String {
    val result = StringBuilder()
    while (it.hasNext()) {
        val c = it.peek()
        if (!c.escaped && c.char == '\n') {
            break
        }
        it.next()
        result.append(c.char)
    }

    return result.toString()
}

fun lex(text: String): List<Token> {
    val tokens = mutableListOf<Token>()

    val it = SourceIterator(text.iterator())
    while (it.hasNext()) {
        val c = it.peek()
        val pos = it.pos
        val offset = it.offset
        if (c.isWhitespace()) {
            it.next()
            continue
        } else if (c.isDigit() || c.char == '.') {
            tokens += Token.Number( readNumber(it), Span(Range(pos, it.pos), it.offset - offset))
        } else if (c.char !in BRACKETS && c.char !in OPERATORS && c.char !in INDICATORS) {
            tokens += Token.Ident(readIdentifier(it), Span(Range(pos, it.pos), it.offset - offset))
        } else {
            val pos = it.pos
            when (it.next().char) {
                ';' -> tokens += Token.Comment(readComment(it), Span(Range(pos, it.pos), it.offset - offset))
                ':' -> tokens += Token.Container(readStrLit(it), Span(Range(pos, it.pos), it.offset - offset))
                '"' -> tokens += Token.StrLit(readStrLit(it), Span(Range(pos, it.pos), it.offset - offset))
                '[' -> tokens += Token.ListStart(pos)
                ']' -> tokens += Token.ListEnd(pos)
                '{' -> tokens += Token.CurlyListStart(pos)
                '}' -> tokens += Token.CurlyListEnd(pos)
                '(' -> tokens += Token.OpenParen(pos)
                ')' -> tokens += Token.CloseParen(pos)
                '+' -> tokens += Token.Op.Plus(pos)
                '-' -> tokens += Token.Op.Minus(pos)
                '*' -> tokens += Token.Op.Asterisk(pos)
                '/' -> tokens += Token.Op.Slash(pos)
                '%' -> tokens += Token.Op.Percent(pos)
                '=' -> tokens += Token.Op.Equal(pos)
                '>' -> {
                    if (it.tryPeek()?.char == '=') {
                        it.next()
                        tokens += Token.Op.Geq(Range(pos, it.pos))
                    } else {
                        tokens += Token.Op.Gt(pos)
                    }
                }
                '<' -> {
                    if (it.tryPeek()?.char == '=') {
                        it.next()
                        tokens += Token.Op.Leq(Range(pos, it.pos))
                    } else {
                        tokens += Token.Op.Lt(pos)
                    }
                }
            }
        }
    }

    return tokens
}
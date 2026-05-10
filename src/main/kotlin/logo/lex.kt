package org.smakosz.logo_lsp.logo

import org.eclipse.lsp4j.Position
import org.eclipse.lsp4j.Range

data class Span(val range: Range, val length: Int)

sealed interface Token {
    val span: Span

    data class Ident(val name: String, override val span: Span) : Token
    data class Number(val value: Double, override val span: Span) : Token
    data class StrLit(val value: String, override val span: Span) : Token {
        override fun toString() = "StrLit($value)"
    }

    data class Comment(val value: String, override val span: Span) : Token
    data class Container(val name: String, override val span: Span) : Token
    data class ListStart(override val span: Span) : Token {
        constructor(pos: Position) : this(Span(Range(pos, Position(pos.line, pos.character + 1)), 1))
    }

    data class ListEnd(override val span: Span) : Token {
        constructor(pos: Position) : this(Span(Range(pos, Position(pos.line, pos.character + 1)), 1))
    }

    data class CurlyListStart(override val span: Span) : Token {
        constructor(pos: Position) : this(Span(Range(pos, Position(pos.line, pos.character + 1)), 1))
    }

    data class CurlyListEnd(override val span: Span) : Token {
        constructor(pos: Position) : this(Span(Range(pos, Position(pos.line, pos.character + 1)), 1))
    }

    data class OpenParen(override val span: Span) : Token {
        constructor(pos: Position) : this(Span(Range(pos, Position(pos.line, pos.character + 1)), 1))
    }

    data class CloseParen(override val span: Span) : Token {
        constructor(pos: Position) : this(Span(Range(pos, Position(pos.line, pos.character + 1)), 1))
    }

    sealed interface Op : Token {
        data class Plus(override val span: Span) : Op {
            constructor(pos: Position) : this(Span(Range(pos, Position(pos.line, pos.character + 1)), 1))
        }

        data class Minus(override val span: Span) : Op {
            constructor(pos: Position) : this(Span(Range(pos, Position(pos.line, pos.character + 1)), 1))
        }

        data class Asterisk(override val span: Span) : Op {
            constructor(pos: Position) : this(Span(Range(pos, Position(pos.line, pos.character + 1)), 1))
        }

        data class Slash(override val span: Span) : Op {
            constructor(pos: Position) : this(Span(Range(pos, Position(pos.line, pos.character + 1)), 1))
        }

        data class Percent(override val span: Span) : Op {
            constructor(pos: Position) : this(Span(Range(pos, Position(pos.line, pos.character + 1)), 1))
        }

        data class Pow(override val span: Span) : Op {
            constructor(pos: Position) : this(Span(Range(pos, Position(pos.line, pos.character + 1)), 1))
        }

        data class Equal(override val span: Span) : Op {
            constructor(pos: Position) : this(Span(Range(pos, Position(pos.line, pos.character + 1)), 1))
        }

        data class Gt(override val span: Span) : Op {
            constructor(pos: Position) : this(Span(Range(pos, Position(pos.line, pos.character + 1)), 1))
        }

        data class Lt(override val span: Span) : Op {
            constructor(pos: Position) : this(Span(Range(pos, Position(pos.line, pos.character + 1)), 1))
        }

        data class Geq(override val span: Span) : Op {
            constructor(range: Range) : this(Span(range, 2))
        }

        data class Leq(override val span: Span) : Op {
            constructor(range: Range) : this(Span(range, 2))
        }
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
    val pos get() = Position(_pos.line, _pos.character)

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

private val BRACKETS = listOf('[', ']', '(', ')', '{', '}')
private val OPERATORS = listOf('+', '-', '*', '/', '%', '=', '<', '>', '^')
private val INDICATORS = listOf(':', '"', ';')

fun readNumber(it: SourceIterator): Double {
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

    return result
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
        if (c.char != null) result.append(c.char)
    }

    return result.toString().lowercase()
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
        if (c.char != null) result.append(c.char)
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
        if (c.char != null) result.append(c.char)
    }

    return result.toString()
}

fun lex(text: String): List<Token> {
    val tokens = mutableListOf<Token>()
    var wasWhitespace = true

    val it = SourceIterator(text.iterator())
    while (it.hasNext()) {
        val c = it.peek()
        val pos = it.pos
        val offset = it.offset
        if (c.isWhitespace()) {
            wasWhitespace = true
            it.next()
            continue
        } else if (c.isDigit() || !c.escaped && c.char == '.') {
            tokens += Token.Number( readNumber(it), Span(Range(pos, it.pos), it.offset - offset))
        } else if (c.escaped || (c.char !in BRACKETS && c.char !in OPERATORS && c.char !in INDICATORS)) {
            tokens += Token.Ident(readIdentifier(it), Span(Range(pos, it.pos), it.offset - offset))
        } else {
            val pos = it.pos
            when (it.next().char) {
                ';' -> tokens += Token.Comment(readComment(it), Span(Range(pos, it.pos), it.offset - offset))
                ':' -> tokens += Token.Container(readIdentifier(it), Span(Range(pos, it.pos), it.offset - offset))
                '"' -> tokens += Token.StrLit(readStrLit(it), Span(Range(pos, it.pos), it.offset - offset))
                '[' -> tokens += Token.ListStart(pos)
                ']' -> tokens += Token.ListEnd(pos)
                '{' -> tokens += Token.CurlyListStart(pos)
                '}' -> tokens += Token.CurlyListEnd(pos)
                '(' -> tokens += Token.OpenParen(pos)
                ')' -> tokens += Token.CloseParen(pos)
                '+' -> tokens += Token.Op.Plus(pos)
                '-' -> {
                    // This is a hack. The whole language is, though, so I don't feel bad
                    if (!(it.tryPeek()?.isWhitespace() ?: true) && wasWhitespace) {
                        tokens += Token.Number(0.0, Span(Range(pos, pos), 0))
                    }
                    tokens += Token.Op.Minus(pos)
                }
                '*' -> tokens += Token.Op.Asterisk(pos)
                '/' -> tokens += Token.Op.Slash(pos)
                '^' -> tokens += Token.Op.Pow(pos)
                '%' -> tokens += Token.Op.Percent(pos)
                '=' -> tokens += Token.Op.Equal(pos)
                '>' -> {
                    val peeked = it.tryPeek()
                    if (peeked?.char == '=' && !peeked.escaped) {
                        it.next()
                        tokens += Token.Op.Geq(Range(pos, it.pos))
                    } else {
                        tokens += Token.Op.Gt(pos)
                    }
                }
                '<' -> {
                    val peeked = it.tryPeek()
                    if (peeked?.char == '=' && !peeked.escaped) {
                        it.next()
                        tokens += Token.Op.Leq(Range(pos, it.pos))
                    } else {
                        tokens += Token.Op.Lt(pos)
                    }
                }
            }
        }

        if (!c.isWhitespace()) wasWhitespace = false
    }

    return tokens
}
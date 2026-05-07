package org.smakosz.logo_lsp.logo

import org.eclipse.lsp4j.Position
import java.util.Locale.getDefault

sealed class Token {
    data class Ident(val name: String) : Token()
    data class Number(val value: Double) : Token()
    data class StrLit(val value: String) : Token()
    data class Container(val name: String) : Token()
    class ListStart : Token()
    class ListEnd : Token()
    class CurlyListStart : Token()
    class CurlyListEnd : Token()
    class OpenParen : Token()
    class CloseParen : Token()
    sealed class Op : Token() {
        class Plus : Op()
        class Minus : Op()
        class Asterisk : Op()
        class Slash : Op()
        class Percent : Op()
        class Equal : Op()
        class Gt : Op()
        class Lt : Op()
        class Geq : Op()
        class Leq : Op()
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

        slashSkipped = false
        peeked = null
        return next
    }
}

val BRACKETS = listOf('[', ']', '(', ')', '{', '}')
val OPERATORS = listOf('+', '-', '*', '/', '%', '=', '<', '>', '^')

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
        val c = it.next()
        if (c.isWhitespace() || c.char in OPERATORS || c.char in BRACKETS) {
            break
        }

        result.append(c)
    }

    return result.toString().lowercase(getDefault())
}

/** String literals are only broken by whitespace or brackets. */
fun readStrLit(it: SourceIterator): String {
    val result = StringBuilder()
    while (it.hasNext()) {
        val c = it.next()
        if (c.isWhitespace() || c.char in BRACKETS) {
            break
        }

        result.append(c)
    }

    return result.toString()
}

fun lex(text: String): List<Token> {
    val tokens = mutableListOf<Token>()

    val it = SourceIterator(text.iterator())
    while (it.hasNext()) {
        val c = it.peek()
        if (c.isWhitespace()) {
            it.next()
            continue
        } else if (c.isDigit() || c.char == '.' || c.char == '-') {
            tokens += Token.Number(readNumber(it))
        } else if (c.char !in BRACKETS && c.char !in OPERATORS) {
            tokens += Token.Ident(readIdentifier(it))
        } else {
            when (it.next().char) {
                ':' -> tokens += Token.Container(readStrLit(it))
                '"' -> tokens += Token.StrLit(readStrLit(it))
                '[' -> tokens += Token.ListStart()
                ']' -> tokens += Token.ListEnd()
                '{' -> tokens += Token.CurlyListStart()
                '}' -> tokens += Token.CurlyListEnd()
                '(' -> tokens += Token.OpenParen()
                ')' -> tokens += Token.CloseParen()
                '+' -> tokens += Token.Op.Plus()
                '-' -> tokens += Token.Op.Minus()
                '*' -> tokens += Token.Op.Asterisk()
                '/' -> tokens += Token.Op.Slash()
                '%' -> tokens += Token.Op.Percent()
                '=' -> tokens += Token.Op.Equal()
                '>' -> {
                    if (it.tryPeek()?.char == '=') {
                        it.next()
                        tokens += Token.Op.Geq()
                    } else {
                        tokens += Token.Op.Gt()
                    }
                }
                '<' -> {
                    if (it.tryPeek()?.char == '=') {
                        it.next()
                        tokens += Token.Op.Leq()
                    } else {
                        tokens += Token.Op.Lt()
                    }
                }
            }
        }
    }

    return tokens
}

class Document(text: String) {
    val tokens: List<Token>
    val errors: List<LogoError>

    init {
        val errors = mutableListOf<LogoError>()

        tokens = lex(text)

        this.errors = errors
    }
}
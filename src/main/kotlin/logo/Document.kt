package org.smakosz.logo_lsp.logo

sealed class Token {
    data class Ident(val name: String) : Token()
    data class Number(val value: Double) : Token()
    data class StrLit(val value: String) : Token()
    data class Primitive(val name: String) : Token()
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

class Peekable(private val it: Iterator<Char>): Iterator<Char> {
    private var peeked: Char? = null

    /** Throws `NoSuchElementException` if the iterator is empty. */
    fun peek(): Char {
        val result = peeked ?: it.next()
        peeked = result
        return result
    }

    override fun hasNext(): Boolean = peeked != null || it.hasNext()

    override fun next(): Char {
        val next = peeked ?: it.next()
        peeked = null
        return next
    }
}

fun readNumber(it: Peekable): Double {
    val neg = it.peek() == '-'
    if (neg) it.next()

    var result = 0.0
    var hasDecimal = false
    while (it.hasNext()) {
        val c = it.peek()
        if (c.isDigit()) {
            result = result * 10 + (c - '0')
        } else if (c == '.') {
            if (hasDecimal) break
            hasDecimal = true
        } else break

        it.next()
    }

    return if (neg) -result else result
}

fun readIdentifier(it: Peekable): String {
    val result = StringBuilder(it.next().toString())
    while (it.hasNext()) {
        val c = it.peek()
        if (c.isLetterOrDigit() || c == '_') {
            result.append(it.next())
        } else break
    }
    return result.toString()
}

fun readStrLit(it: Peekable): String {
    val result = StringBuilder()
    while (it.hasNext()) {
        val c = it.next()
        if (c.isWhitespace()) {
            break
        }

        result.append(c)
    }

    return result.toString()
}

fun lex(text: String): List<Token> {
    val tokens = mutableListOf<Token>()

    val it = Peekable(text.iterator())
    while (it.hasNext()) {
        val c = it.peek()
        if (c.isWhitespace()) {
            it.next()
            continue
        } else if (c.isDigit() || c == '.' || c == '-') {
            tokens += Token.Number(readNumber(it))
        } else if (c.isLetter()) {
            tokens += Token.Ident(readIdentifier(it))
        } else {
            when (it.next()) {
                '@' -> tokens += Token.Primitive(readIdentifier(it))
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
                    if (it.peek() == '=') {
                        it.next()
                        tokens += Token.Op.Geq()
                    } else {
                        tokens += Token.Op.Gt()
                    }
                }
                '<' -> {
                    if (it.peek() == '=') {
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

class Document(val text: String, val tokens: List<Token> = lex(text)) {
}
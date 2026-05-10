package org.smakosz.logo_lsp.logo

import org.eclipse.lsp4j.Position
import org.eclipse.lsp4j.Range

class Variable {
    val mutations = mutableListOf<Range>()
}

class Document(text: String) {
    val variables: Map<String, Variable>
    val tokens: List<Token> = lex(text)
    val file: Program
    val errors: List<LogoError>

    init {
        val errors = mutableListOf<LogoError>()
        val variables = mutableMapOf<String, Variable>()

        file = Program(parse(tokens, errors))
        file.accept(object : Visitor {
            override fun visitCall(expr: Expr.Call) {
                if (expr.procedure !is Procedure.Prim) return
                if (expr.procedure.prim != Primitive.Make) return
                if (expr.params.isEmpty()) return
                val name = expr.params[0]
                if (name !is Expr.Literal) return
                if (name.item !is Item.Word) return

                variables.getOrPut(name.item.token.value) { Variable() }.mutations.add(expr.range)
            }
        })

        this.errors = errors
        this.variables = variables
    }

    fun getToken(at: Position): Token? {
        var left = 0
        var right = tokens.size - 1

        while (left <= right) {
            val mid = left + (right - left) / 2
            val token = tokens[mid]
            val range = token.span.range

            if (at.line < range.start.line || (at.line == range.start.line && at.character < range.start.character)) {
                right = mid - 1
            } else if (at.line > range.end.line || (at.line == range.end.line && at.character >= range.end.character)) {
                left = mid + 1
            } else {
                return token
            }
        }

        return null
    }
}
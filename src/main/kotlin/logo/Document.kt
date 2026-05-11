package org.smakosz.logo_lsp.logo

import org.eclipse.lsp4j.Position
import org.eclipse.lsp4j.Range

private class VariableMut {
    val mutations = mutableListOf<Range>()
}
class Variable(val mutations: List<Range>)

private class FunctionMut {
    val definitions = mutableListOf<Range>()
}
class Function(val definitions: List<Range>)

class Document(text: String) {
    val variables: Map<String, Variable>
    val functions: Map<String, Function>
    val tokens: List<Token> = lex(text)
    val file: Program
    val errors: List<LogoError>

    init {
        val errors = mutableListOf<LogoError>()
        val variables = mutableMapOf<String, VariableMut>()
        val functions = mutableMapOf<String, FunctionMut>()

        file = Program(parse(tokens, errors))
        file.accept(object : Visitor {
            fun visitMake(expr: Expr.Call) {
                if (expr.procedure !is Procedure.Prim) return
                if (expr.procedure.prim != Primitive.Make && expr.procedure.prim != Primitive.LocalMake) return
                if (expr.params.isEmpty()) return
                val name = expr.params[0]
                if (name !is Expr.Literal) return
                if (name.item !is Item.Word) return

                variables.getOrPut(name.item.token.value) { VariableMut() }.mutations.add(expr.range)
            }

            fun visitName(expr: Expr.Call) {
                if (expr.procedure !is Procedure.Prim) return
                if (expr.procedure.prim != Primitive.Name) return
                if (expr.params.size < 2) return
                val name = expr.params[1]
                if (name !is Expr.Literal) return
                if (name.item !is Item.Word) return

                variables.getOrPut(name.item.token.value) { VariableMut() }.mutations.add(expr.range)
            }

            fun visitDefine(expr: Expr.Call) {
                if (expr.procedure !is Procedure.Prim) return
                if (expr.procedure.prim != Primitive.Define) return
                if (expr.params.size < 2) return
                // definition is given as [[param names][procedure code]]
                val definition = expr.params[1]
                if (definition !is Expr.ListExpr) return
                if (definition.content.expressions.size < 2) return
                if (definition.content.expressions[0] !is Expr.ListExpr) return
                val params = definition.content.expressions[0] as Expr.ListExpr

                for (param in params.content.expressions) {
                    if (param !is Expr.Literal) continue
                    if (param.item !is Item.Call) continue

                    variables.getOrPut(param.item.token.name) { VariableMut() }.mutations.add(expr.range)
                }
            }

            override fun visitCall(expr: Expr.Call) {
                visitMake(expr)
                visitName(expr)
                visitDefine(expr)
            }

            override fun visitTo(expr: Expr.To) {
                for (param in expr.params) {
                    if (param !is Expr.Literal) continue
                    if (param.item !is Item.Container) continue

                    variables.getOrPut(param.item.token.name) { VariableMut() }.mutations.add(expr.range)
                }
            }
        })
        file.accept(object : Visitor {
            override fun visitTo(expr: Expr.To) {
                if (expr.name == null) return
                if (expr.name !is Token.Ident) return
                functions.getOrPut(expr.name.name) { FunctionMut() }.definitions.add(expr.range)
            }

            override fun visitCall(expr: Expr.Call) {
                if (expr.procedure !is Procedure.Prim) return
                if (expr.procedure.prim != Primitive.Define) return
                if (expr.params.isEmpty()) return
                val name = expr.params[0]
                if (name !is Expr.Literal) return
                if (name.item !is Item.Word) return

                functions.getOrPut(name.item.token.value) { FunctionMut() }.definitions.add(expr.range)
            }
        })

        this.errors = errors
        this.variables = variables.mapValues { Variable(it.value.mutations) }
        this.functions = functions.mapValues { Function(it.value.definitions) }
    }

    fun getToken(at: Position): Token? {
        var left = 0
        var right = tokens.size - 1

        while (left <= right) {
            val mid = left + (right - left) / 2
            val token = tokens[mid]
            val range = token.span.range

            // Technically, we can have a 0-length 0 before a minus. Fortunately, we don't have to care
            // as the lookup in that case would fail anyway
            if (at.line < range.start.line || (at.line == range.start.line && at.character < range.start.character)) {
                right = mid - 1
            } else if (at.line > range.end.line || (at.line == range.end.line && at.character > range.end.character)) {
                left = mid + 1
            } else {
                return token
            }
        }

        return null
    }
}
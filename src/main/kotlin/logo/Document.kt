package org.smakosz.logo_lsp.logo

import org.eclipse.lsp4j.Range

class Variable {
    val mutations = mutableListOf<Range>()
}

class Document(text: String) {
    val variables: Map<String, Variable>
    val file: Program
    val errors: List<LogoError>

    init {
        val errors = mutableListOf<LogoError>()
        val variables = mutableMapOf<String, Variable>()

        file = Program(parse(lex(text), errors))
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
}
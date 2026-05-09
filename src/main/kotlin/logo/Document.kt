package org.smakosz.logo_lsp.logo

class Document(text: String) {
    val file: Program
    val errors: List<LogoError>

    init {
        val errors = mutableListOf<LogoError>()

        file = Program(parse(lex(text), errors))

        this.errors = errors
    }
}
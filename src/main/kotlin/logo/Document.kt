package org.smakosz.logo_lsp.logo

class Document(text: String) {
    val file: Program.Compiled
    val errors: List<LogoError>

    init {
        val errors = mutableListOf<LogoError>()

        file = Program.loadFile(parse(lex(text), errors))

        this.errors = errors
    }
}
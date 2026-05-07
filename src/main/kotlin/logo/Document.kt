package org.smakosz.logo_lsp.logo

class Document(text: String) {
    val file: File
    val errors: List<LogoError>

    init {
        val errors = mutableListOf<LogoError>()

        file = parse(lex(text), errors)

        this.errors = errors
    }
}
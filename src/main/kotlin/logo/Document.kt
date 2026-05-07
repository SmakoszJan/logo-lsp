package org.smakosz.logo_lsp.logo

class Document(text: String) {
    val tokens: List<Token>
    val errors: List<LogoError>

    init {
        val errors = mutableListOf<LogoError>()

        tokens = lex(text)

        this.errors = errors
    }
}
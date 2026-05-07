package org.smakosz.logo_lsp.logo

sealed class LogoError {
    sealed class Parse : LogoError() {
        class UnexpectedToken(val token: Token) : Parse()
        class MissingClosingBracket(val type: ListType) : Parse()
    }
}
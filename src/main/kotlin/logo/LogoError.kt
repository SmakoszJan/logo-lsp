package org.smakosz.logo_lsp.logo

import org.eclipse.lsp4j.Position

sealed class LogoError {
    sealed class Lex : LogoError() {
        class InvalidChar(val char: Char, val at: Position) : Lex()
    }
}
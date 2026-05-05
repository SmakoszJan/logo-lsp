package org.smakosz.logo_lsp

import java.lang.Thread.sleep

fun main() {
    System.err.println("Logo LSP server started")
    JsonRpcReader().listen()
}

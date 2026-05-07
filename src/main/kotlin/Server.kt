package org.smakosz.logo_lsp

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.future.future
import org.eclipse.lsp4j.DidChangeTextDocumentParams
import org.eclipse.lsp4j.DidCloseTextDocumentParams
import org.eclipse.lsp4j.DidOpenTextDocumentParams
import org.eclipse.lsp4j.DidSaveTextDocumentParams
import org.eclipse.lsp4j.InitializeParams
import org.eclipse.lsp4j.InitializeResult
import org.eclipse.lsp4j.ServerCapabilities
import org.eclipse.lsp4j.TextDocumentSyncKind
import org.eclipse.lsp4j.TextDocumentSyncOptions
import org.eclipse.lsp4j.services.LanguageServer
import org.eclipse.lsp4j.services.TextDocumentService
import org.eclipse.lsp4j.services.WorkspaceService
import org.smakosz.logo_lsp.logo.Document
import java.util.concurrent.CompletableFuture
import kotlin.system.exitProcess

class LogoLanguageServer : LanguageServer
{
    private val textDocumentService: TextDocumentService = LogoTextDocumentService()
    private val scope = CoroutineScope(Dispatchers.Default)

    override fun initialize(params: InitializeParams): CompletableFuture<InitializeResult> {
        return scope.future { InitializeResult(ServerCapabilities().apply {
            setTextDocumentSync(TextDocumentSyncOptions().apply {
                openClose = true
                change = TextDocumentSyncKind.Full
            })
        }) }
    }

    override fun shutdown(): CompletableFuture<Any> {
        scope.cancel()
        return CompletableFuture.completedFuture(null)
    }

    override fun exit() {
        exitProcess(0)
    }

    override fun getTextDocumentService(): TextDocumentService = textDocumentService

    override fun getWorkspaceService(): WorkspaceService? = null
}

class LogoTextDocumentService : TextDocumentService {
    private val documents = mutableMapOf<String, Document>()

    override fun didSave(params: DidSaveTextDocumentParams?) {}

    override fun didOpen(params: DidOpenTextDocumentParams) {
        if (params.textDocument.languageId != "logo") return

        documents[params.textDocument.uri] = Document(params.textDocument.text)
    }

    override fun didChange(params: DidChangeTextDocumentParams) {
        documents[params.textDocument.uri] = Document(params.contentChanges.lastOrNull()?.text ?: "")
    }

    override fun didClose(params: DidCloseTextDocumentParams) {
        documents.remove(params.textDocument.uri)
    }
}
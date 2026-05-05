package org.smakosz.logo_lsp

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.future.future
import org.eclipse.lsp4j.InitializeParams
import org.eclipse.lsp4j.InitializeResult
import org.eclipse.lsp4j.ServerCapabilities
import org.eclipse.lsp4j.services.LanguageServer
import org.eclipse.lsp4j.services.TextDocumentService
import org.eclipse.lsp4j.services.WorkspaceService
import java.util.concurrent.CompletableFuture
import kotlin.system.exitProcess

class LogoLanguageServer : LanguageServer
{
    private val scope = CoroutineScope(Dispatchers.Default)

    override fun initialize(params: InitializeParams): CompletableFuture<InitializeResult> {
        return scope.future { InitializeResult(ServerCapabilities()) }
    }

    override fun shutdown(): CompletableFuture<Any> {
        scope.cancel()
        return CompletableFuture.completedFuture(null)
    }

    override fun exit() {
        exitProcess(0)
    }

    override fun getTextDocumentService(): TextDocumentService? = null

    override fun getWorkspaceService(): WorkspaceService? = null
}
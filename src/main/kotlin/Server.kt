package org.smakosz.logo_lsp

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.future.future
import org.eclipse.lsp4j.DefinitionParams
import org.eclipse.lsp4j.DidChangeTextDocumentParams
import org.eclipse.lsp4j.DidCloseTextDocumentParams
import org.eclipse.lsp4j.DidOpenTextDocumentParams
import org.eclipse.lsp4j.DidSaveTextDocumentParams
import org.eclipse.lsp4j.InitializeParams
import org.eclipse.lsp4j.InitializeResult
import org.eclipse.lsp4j.Location
import org.eclipse.lsp4j.LocationLink
import org.eclipse.lsp4j.MarkupKind
import org.eclipse.lsp4j.Position
import org.eclipse.lsp4j.SemanticTokenModifiers
import org.eclipse.lsp4j.SemanticTokenTypes
import org.eclipse.lsp4j.SemanticTokens
import org.eclipse.lsp4j.SemanticTokensLegend
import org.eclipse.lsp4j.SemanticTokensParams
import org.eclipse.lsp4j.SemanticTokensServerFull
import org.eclipse.lsp4j.SemanticTokensWithRegistrationOptions
import org.eclipse.lsp4j.ServerCapabilities
import org.eclipse.lsp4j.TextDocumentSyncKind
import org.eclipse.lsp4j.TextDocumentSyncOptions
import org.eclipse.lsp4j.jsonrpc.messages.Either
import org.eclipse.lsp4j.services.LanguageServer
import org.eclipse.lsp4j.services.TextDocumentService
import org.eclipse.lsp4j.services.WorkspaceService
import org.smakosz.logo_lsp.logo.Document
import org.smakosz.logo_lsp.logo.PRIMITIVES
import org.smakosz.logo_lsp.logo.Token
import java.util.concurrent.CompletableFuture
import kotlin.system.exitProcess

class LogoLanguageServer : LanguageServer
{
    private val scope = CoroutineScope(Dispatchers.Default)
    private val textDocumentService: LogoTextDocumentService = LogoTextDocumentService(scope)

    override fun initialize(params: InitializeParams): CompletableFuture<InitializeResult> {
        return scope.future { InitializeResult(ServerCapabilities().apply {
            if (params.capabilities?.textDocument?.hover?.contentFormat?.isNotEmpty() == true) {
                this@LogoLanguageServer.textDocumentService.preferredMarkupKind =
                    params.capabilities.textDocument.hover.contentFormat[0]
            }
            setTextDocumentSync(TextDocumentSyncOptions().apply {
                openClose = true
                change = TextDocumentSyncKind.Full
            })

            semanticTokensProvider = SemanticTokensWithRegistrationOptions(
                SemanticTokensLegend(listOf(
                    SemanticTokenTypes.String,
                    SemanticTokenTypes.Variable,
                    SemanticTokenTypes.Comment,
                    SemanticTokenTypes.Function,
                    SemanticTokenTypes.Number,
                    SemanticTokenTypes.Parameter,
                    SemanticTokenTypes.Keyword,
                    SemanticTokenTypes.Operator
                ), listOf(
                    SemanticTokenModifiers.Definition
                )),
                SemanticTokensServerFull()
            )

            setDefinitionProvider(true)
            setHoverProvider(true)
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

class LogoTextDocumentService(private val scope: CoroutineScope) : TextDocumentService {
    private val documents = mutableMapOf<String, Document>()
    var preferredMarkupKind = MarkupKind.MARKDOWN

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

    override fun semanticTokensFull(params: SemanticTokensParams): CompletableFuture<SemanticTokens?> {
        return scope.future {
            val document = documents[params.textDocument.uri] ?: return@future null
            val tokens = mutableListOf<Int>()

            var pos = Position(0, 0)
            document.file.emitTokens { span, type ->
                // Line delta
                tokens.add(span.range.start.line - pos.line)
                // Col delta
                tokens.add(if (span.range.start.line != pos.line) {
                    span.range.start.character
                } else {
                    span.range.start.character - pos.character
                })
                // Length TODO: Handle multiline tokens properly (we don't make sure the client can take them)
                tokens.add(span.length)
                // Type index
                tokens.add(when(type) {
                    SemanticTokenTypes.String -> 0
                    SemanticTokenTypes.Variable -> 1
                    SemanticTokenTypes.Comment -> 2
                    SemanticTokenTypes.Function -> 3
                    SemanticTokenTypes.Number -> 4
                    SemanticTokenTypes.Parameter -> 5
                    SemanticTokenTypes.Keyword -> 6
                    SemanticTokenTypes.Operator -> 7
                    else -> throw IllegalStateException("Unknown token type: $type")
                })
                // Modifier bitmask
                tokens.add(0)
                pos = span.range.start
            }

            return@future SemanticTokens(tokens)
        }
    }

    override fun definition(params: DefinitionParams): CompletableFuture<Either<List<Location>, List<LocationLink>>?> {
        return scope.future {
            val document = documents[params.textDocument.uri] ?: return@future null
            val token = document.getToken(params.position) ?: return@future null

            System.err.println("Definition requested for $token at ${token.span.range.start}")
            System.err.println("Document variables: ${document.variables.keys}")
            System.err.println("Document functions: ${document.functions.keys}")

            if (token is Token.Container) {
                val locs = document.variables[token.name] ?: return@future null
                return@future Either.forLeft(locs.mutations.map { Location(params.textDocument.uri, it) })
            } else if (token is Token.Ident) {
                val locs = document.functions[token.name] ?: return@future null
                return@future Either.forLeft(locs.definitions.map { Location(params.textDocument.uri, it) })
            }

            return@future Either.forLeft(listOf())
        }
    }

    override fun hover(params: org.eclipse.lsp4j.HoverParams): CompletableFuture<org.eclipse.lsp4j.Hover?> {
        return scope.future {
            val document = documents[params.textDocument.uri] ?: return@future null
            val token = document.getToken(params.position) ?: return@future null
            if (token !is Token.Ident) return@future null
            val prim = PRIMITIVES[token.name] ?: return@future null

            // We're providing Markdown even for text format, as it's good enough
            return@future org.eclipse.lsp4j.Hover(org.eclipse.lsp4j.MarkupContent().apply {
                kind = preferredMarkupKind
                value = prim.docstring
            }, token.span.range)
        }
    }
}
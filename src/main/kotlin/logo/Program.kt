package org.smakosz.logo_lsp.logo

import org.eclipse.lsp4j.SemanticTokenTypes

/** This shall be the primary abstraction of Logo - the structure we will
 * extract everything else from. A program is structurally a list of items,
 * not necessarily interpreted. It represents the main top-level program,
 * procedures, and lazy lists. Programs guaranteed to be executed are always
 * checked. Procedures are assumed to be guaranteed to execute, even though that's
 * not really true. Lazy lists are treated as executed based on a set of loosely defined
 * heuristics, mostly coming down to whether or not it "looks" possible that it will be executed
 * in an unaltered state. This makes it correct in most real-world cases, but will inevitably yield
 * false results of both kinds. */
sealed class Program(val items: List<Item>) {
    class Plain(items: List<Item>) : Program(items)
    class Compiled(items: List<Item>) : Program(items) {
        init {

        }
    }

    companion object {
        fun loadFile(file: File) = Compiled(file.items)
    }

    fun emitTokens(emit: (Token, String) -> Unit) {
        for (item in items) {
            item.emitTokens(emit)
        }
    }
}
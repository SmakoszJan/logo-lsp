package org.smakosz.logo_lsp

import java.io.BufferedInputStream
import java.nio.charset.StandardCharsets

class JsonRpcReader {
    fun listen() {
        val input = BufferedInputStream(System.`in`)

        while (true) {
            val headers = readHeaders(input) ?: break
            val contentLength = headers["content-length"]?.toIntOrNull() ?: break

            val body = input.readNBytes(contentLength)
            if (body.size != contentLength) break

            val message = body.toString(StandardCharsets.UTF_8)

            System.err.println("Received JSON-RPC message: $message")
        }
    }

    private fun readHeaders(input: BufferedInputStream): Map<String, String>? {
        val headers = mutableMapOf<String, String>()

        while (true) {
            val line = readLine(input) ?: return null

            if (line.isEmpty()) {
                return headers
            }

            val separatorIndex = line.indexOf(':')
            if (separatorIndex == -1) {
                continue
            }

            val name = line.substring(0, separatorIndex).trim().lowercase()
            val value = line.substring(separatorIndex + 1).trim()

            headers[name] = value
        }
    }

    private fun readLine(input: BufferedInputStream): String? {
        val bytes = mutableListOf<Byte>()

        while (true) {
            val next = input.read()
            if (next == -1) {
                return if (bytes.isEmpty()) null else bytes.toByteArray().toString(StandardCharsets.UTF_8)
            }

            if (next == '\n'.code) {
                if (bytes.isNotEmpty() && bytes.last() == '\r'.code.toByte()) {
                    bytes.removeAt(bytes.lastIndex)
                }

                return bytes.toByteArray().toString(StandardCharsets.UTF_8)
            }

            bytes += next.toByte()
        }
    }
}
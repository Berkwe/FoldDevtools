package io.github.achyuki.folddevtools.service

import io.github.achyuki.folddevtools.appContext
import io.github.achyuki.folddevtools.preferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Dispatchers

object McpRuntime {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var server: McpServer? = null
    fun restart() {
        server?.stop(); server = null
        if (preferences.getBoolean("mcpEnabled", false)) {
            val port = preferences.getInt("mcpPort", 8765)
            server = runCatching { McpServer("0.0.0.0", port, preferences.getInt("bindport", 9223)).also { it.start(scope) } }.onFailure { server = null }.getOrNull()
        }
    }
    fun isRunning() = server != null
    fun url() = "http://127.0.0.1:${preferences.getInt("mcpPort", 8765)}/mcp"
}

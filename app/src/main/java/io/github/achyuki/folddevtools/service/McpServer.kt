package io.github.achyuki.folddevtools.service

import io.github.achyuki.folddevtools.core.DevtoolsClient
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.ServerSocket
import java.net.Socket

/** Small, local-only MCP JSON-RPC endpoint. It deliberately binds to the configured address. */
class McpServer(private val host: String, private val port: Int, private val devtoolsPort: Int) {
    private var job: Job? = null
    fun start(scope: CoroutineScope) {
        stop()
        job = scope.launch(Dispatchers.IO) {
            ServerSocket().use { server ->
                server.reuseAddress = true
                server.bind(java.net.InetSocketAddress(host, port))
                while (isActive) launch { handle(server.accept()) }
            }
        }
    }
    fun stop() { job?.cancel(); job = null }
    private suspend fun handle(socket: Socket) { socket.use { s ->
        val r = BufferedReader(InputStreamReader(s.getInputStream()))
        val request = generateSequence { r.readLine() }.takeWhile { it.isNotEmpty() }.toList()
        val body = request.firstOrNull { it.startsWith("{") } ?: "{}"
        val out = dispatch(JSONObject(body))
        val bytes = out.toString().toByteArray()
        s.getOutputStream().write(("HTTP/1.1 200 OK\r\nContent-Type: application/json\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n").toByteArray())
        s.getOutputStream().write(bytes); s.getOutputStream().flush()
    }}
    private suspend fun dispatch(req: JSONObject): JSONObject {
        val id = req.opt("id"); val method = req.optString("method")
        val result = when (method) {
            "initialize" -> JSONObject().put("protocolVersion", "2024-11-05").put("capabilities", JSONObject()).put("serverInfo", JSONObject().put("name", "FoldDevtools").put("version", "1"))
            "tools/list" -> JSONObject().put("tools", JSONArray(listOf(
                JSONObject().put("name", "devtools_pages").put("description", "List debuggable WebView/browser pages"),
                JSONObject().put("name", "devtools_close_page").put("description", "Close a debuggable page; argument id"),
                JSONObject().put("name", "devtools_version").put("description", "Read Chrome DevTools protocol version")
            )))
            "tools/call" -> call(req.optJSONObject("params") ?: JSONObject())
            else -> JSONObject()
        }
        return JSONObject().put("jsonrpc", "2.0").put("id", id).put("result", result)
    }
    private suspend fun call(params: JSONObject): JSONObject {
        val name = params.optString("name"); val args = params.optJSONObject("arguments") ?: JSONObject(); val c = DevtoolsClient("127.0.0.1", devtoolsPort)
        val text = when (name) {
            "devtools_pages" -> c.getPages().toString()
            "devtools_version" -> c.getVersion().toString()
            "devtools_close_page" -> c.closePage(args.optString("id")).toString()
            else -> JSONObject().put("error", "unknown tool").toString()
        }
        return JSONObject().put("content", JSONArray().put(JSONObject().put("type", "text").put("text", text)))
    }
}

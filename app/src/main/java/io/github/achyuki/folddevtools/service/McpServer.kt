package io.github.achyuki.folddevtools.service

import android.util.Log
import io.github.achyuki.folddevtools.TAG
import io.github.achyuki.folddevtools.core.DevtoolsClient
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.*
import java.net.*

class McpServer(private val host: String, private val port: Int, private val devtoolsPort: Int) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile private var running = false
    private var serverSocket: ServerSocket? = null
    private var selectedApp: String? = null
    private var selectedPage: String? = null
    fun start(scopeIgnored: CoroutineScope = scope) {
        if (running) return
        val socket = ServerSocket()
        socket.reuseAddress = true
        socket.bind(InetSocketAddress(host, port))
        serverSocket = socket
        running = true
        Log.i(TAG, "MCP listening on $host:$port")
        scope.launch {
            try { while (isActive && running) { val client = socket.accept(); launch { handle(client) } } }
            catch (e: Exception) { if (running) Log.e(TAG, "MCP accept failed", e) }
        }
    }
    fun stop() { running = false; runCatching { serverSocket?.close() }; serverSocket = null }
    fun isRunning() = running && serverSocket?.isBound == true && !serverSocket!!.isClosed
    private suspend fun handle(s: Socket) { s.use { socket ->
        val input = BufferedInputStream(socket.getInputStream()); val output = socket.getOutputStream()
        val headers = mutableMapOf<String,String>(); val first = readLine(input) ?: return
        var line: String?; do { line = readLine(input); if (!line.isNullOrBlank() && line!!.contains(':')) { val p=line!!.indexOf(':'); headers[line!!.substring(0,p).lowercase()] = line!!.substring(p+1).trim() } } while (!line.isNullOrEmpty())
        if (first.startsWith("GET")) { respond(output, "200 OK", "text/plain", "FoldDevtools MCP server"); return }
        val length = headers["content-length"]?.toIntOrNull() ?: 0; val body = ByteArray(length); var n=0
        while (n < length) { val r=input.read(body,n,length-n); if (r<0) break; n+=r }
        if (n == 0) { respond(output,"202 Accepted","application/json",""); return }
        val response = dispatch(JSONObject(String(body,0,n))); respond(output,"200 OK","application/json",response.toString())
    }}
    private fun readLine(input: InputStream): String? { val b=ByteArrayOutputStream(); var c:Int; while (true) { c=input.read(); if(c<0)return if(b.size()==0)null else b.toString(); if(c==10) return b.toString(Charsets.UTF_8.name()).trimEnd('\r'); b.write(c) } }
    private suspend fun dispatch(req: JSONObject): JSONObject { val id=req.opt("id"); val result=when(req.optString("method")){"initialize"->JSONObject().put("protocolVersion","2024-11-05").put("capabilities",JSONObject().put("tools",JSONObject())).put("serverInfo",JSONObject().put("name","FoldDevtools").put("version","1"));"tools/list"->JSONObject().put("tools",JSONArray(listOf(
            tool("devtools_apps", "List debuggable applications and browser targets", ""),
            tool("devtools_pages", "List pages for the selected application", "app"),
            tool("devtools_select_app", "Select an application", "app"),
            tool("devtools_select_page", "Select a page for DevTools", "page"),
            tool("devtools_page_info", "Read the selected page", ""),
            tool("devtools_close_page", "Close a page", "page"),
            tool("devtools_version", "Read Chrome DevTools Protocol version", "")
        )));"tools/call"->call(req.optJSONObject("params")?:JSONObject());else->JSONObject()}; return JSONObject().put("jsonrpc","2.0").put("id",id).put("result",result) }
    private fun tool(name: String, description: String, required: String): JSONObject = JSONObject().put("name", name).put("description", description).put("inputSchema", JSONObject().put("type", "object").put("properties", JSONObject().put(required, JSONObject().put("type", "string"))).put("required", if (required.isEmpty()) JSONArray() else JSONArray().put(required)))
    private suspend fun call(p: JSONObject): JSONObject { val c=DevtoolsClient("127.0.0.1",devtoolsPort); val a=p.optJSONObject("arguments") ?: JSONObject(); val name=p.optString("name"); val text=when(name){"devtools_apps","devtools_pages"->c.getPages().toString();"devtools_select_app"->{selectedApp=a.optString("app"); "Selected app: $selectedApp"};"devtools_select_page"->{selectedPage=a.optString("page"); "Selected page: $selectedPage"};"devtools_page_info"->c.getPages().toString();"devtools_close_page"->c.closePage(a.optString("page")).toString();"devtools_version"->c.getVersion().toString();else->"unknown tool: $name"}; return JSONObject().put("content",JSONArray().put(JSONObject().put("type","text").put("text",text))) }
    private fun respond(o:OutputStream,status:String,type:String,body:String){val b=body.toByteArray();o.write("HTTP/1.1 $status\r\nContent-Type: $type\r\nContent-Length: ${b.size}\r\nConnection: close\r\nAccess-Control-Allow-Origin: *\r\n\r\n".toByteArray());o.write(b);o.flush()}
}

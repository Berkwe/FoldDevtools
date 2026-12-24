package io.github.achyuki.folddevtools.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.SettingsEthernet
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material3.*
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.foundation.clickable
import androidx.compose.ui.unit.dp
import io.github.achyuki.folddevtools.preferences
import io.github.achyuki.folddevtools.service.McpRuntime

@Composable
fun McpSettingsContent() {
    var enabled by remember { mutableStateOf(preferences.getBoolean("mcpEnabled", false)) }
    var port by remember { mutableStateOf(preferences.getInt("mcpPort", 8765).toString()) }
    val clipboard = LocalClipboardManager.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
        ListItem(
            headlineContent = { Text("Çalışma durumu") },
            supportingContent = { Text(if (enabled) "Etkin · localhost:$port üzerinde hazır" else "Devre dışı · MCP server çalışmıyor") },
            leadingContent = { Icon(Icons.Outlined.Hub, contentDescription = null) }
        )
        val url = "http://127.0.0.1:$port/mcp"
        ListItem(
            headlineContent = { Text("MCP adresi") },
            supportingContent = { Text(url) },
            leadingContent = { Icon(Icons.Outlined.Link, contentDescription = null) },
            modifier = Modifier.fillMaxWidth().clickable { clipboard.setText(AnnotatedString(url)) }
        )
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("MCP server", Modifier.alignByBaseline())
            Switch(checked = enabled, onCheckedChange = {
                enabled = it
                preferences.edit().putBoolean("mcpEnabled", it).apply()
                runCatching { McpRuntime.restart() }
            })
        }
        OutlinedTextField(
            value = port,
            onValueChange = { value ->
                if (value.all(Char::isDigit) && value.length <= 5) {
                    port = value
                    value.toIntOrNull()?.takeIf { it in 1024..65535 }?.let { preferences.edit().putInt("mcpPort", it).apply(); runCatching { McpRuntime.restart() } }
                }
            },
            label = { Text("MCP server port") },
            leadingIcon = { Icon(Icons.Outlined.SettingsEthernet, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

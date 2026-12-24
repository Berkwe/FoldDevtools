package io.github.achyuki.folddevtools.ui.screen

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SettingsEthernet
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.achyuki.folddevtools.preferences
import me.zhanghai.compose.preference.*

@Composable
fun McpSettingsContent() {
    val enabled = preferences.getBoolean("mcpEnabled", false)
    val port = preferences.getInt("mcpPort", 8765)
    Column(modifier = Modifier.fillMaxWidth()) {
        Card(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp).fillMaxWidth()) {
            ListItem(
                headlineContent = { Text("Çalışma durumu") },
                supportingContent = { Text(if (enabled) "Etkin · localhost:$port üzerinde hazır" else "Devre dışı · MCP server çalışmıyor") },
                leadingContent = { Icon(Icons.Outlined.Hub, contentDescription = null) }
            )
        }
        switchPreference(
            key = "mcpEnabled",
            defaultValue = false,
            title = { Text("MCP server") },
            icon = { Icon(Icons.Outlined.Hub, contentDescription = null) },
            summary = { Text(if (it) "Expose DevTools tools to a local MCP client" else "MCP disabled") }
        )
        textFieldPreference(
            key = "mcpPort",
            defaultValue = 8765,
            title = { Text("MCP server port") },
            textToValue = { it.toIntOrNull()?.coerceIn(1024, 65535) ?: 8765 },
            icon = { Icon(Icons.Outlined.SettingsEthernet, contentDescription = null) },
            summary = { Text(it.toString()) }
        )
    }
}

package com.seuprojeto.limpadorcache

import android.app.AppOpsManager
import android.app.usage.StorageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.os.Process
import android.os.storage.StorageManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private data class AppCacheInfo(
    val name: String,
    val packageName: String,
    val cacheBytes: Long,
    val systemApp: Boolean,
    val icon: Bitmap?,
    val selected: Boolean = true
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Color(0xFF63E6F2),
                secondary = Color(0xFF80CBC4),
                background = Color(0xFF101418),
                surface = Color(0xFF1A2228)
            )) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    CacheCleanerScreen()
                }
            }
        }
    }
}

@Composable
private fun CacheCleanerScreen() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var apps by remember { mutableStateOf(emptyList<AppCacheInfo>()) }
    var scanning by remember { mutableStateOf(false) }
    var includeSystem by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("Conceda o acesso ao uso para consultar os tamanhos de cache.") }
    var error by remember { mutableStateOf<String?>(null) }

    val selectedBytes = apps.filter { it.selected }.sumOf { it.cacheBytes }
    val selectedCount = apps.count { it.selected }
    val allSelected = apps.isNotEmpty() && apps.all { it.selected }

    fun scan() {
        if (!hasUsageAccess(context)) {
            message = "É necessário permitir o acesso aos dados de uso."
            context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            return
        }
        scope.launch {
            scanning = true
            error = null
            try {
                val result = withContext(Dispatchers.IO) { scanApps(context, includeSystem) }
                apps = result
                message = if (result.isEmpty()) "Nenhum aplicativo compatível encontrado." else
                    "${result.size} aplicativos analisados. Toque em um item para abrir suas configurações."
            } catch (e: Exception) {
                error = e.localizedMessage ?: "Não foi possível analisar os aplicativos."
            } finally {
                scanning = false
            }
        }
    }

    Column(
        Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 20.dp)
    ) {
        Text("Limpador de Cache", fontSize = 27.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Spacer(Modifier.height(6.dp))
        Text("Análise de armazenamento do Android", color = Color.LightGray, fontSize = 14.sp)
        Spacer(Modifier.height(18.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            ActionButton("Permissão de uso") {
                context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            }
            ActionButton(if (includeSystem) "Sistema: visíveis" else "Sistema: ocultos") {
                includeSystem = !includeSystem
                if (apps.isNotEmpty()) scan()
            }
            ActionButton("Escanear", enabled = !scanning) { scan() }
        }

        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            Text("Selecionados: $selectedCount", color = Color.White, fontWeight = FontWeight.SemiBold)
            Text("Cache estimado: ${formatBytes(selectedBytes)}", color = Color(0xFF63E6F2), fontWeight = FontWeight.Bold)
            if (apps.isNotEmpty()) {
                ActionButton(if (allSelected) "Desmarcar todos" else "Marcar todos") {
                    apps = apps.map { it.copy(selected = !allSelected) }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Text(
            "Importante: o Android não permite que aplicativos comuns apaguem diretamente o cache de outros apps. Use “Abrir configurações” e confirme a limpeza manualmente.",
            color = Color(0xFFFFD180), fontSize = 13.sp
        )
        Spacer(Modifier.height(12.dp))

        if (scanning) {
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(12.dp))
                    Text("Analisando aplicativos…")
                }
            }
        } else if (apps.isEmpty()) {
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Text(error ?: message, color = if (error != null) Color(0xFFFF8A80) else Color.LightGray)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                items(apps, key = { it.packageName }) { app ->
                    AppRow(
                        app = app,
                        onToggle = {
                            apps = apps.map { if (it.packageName == app.packageName) it.copy(selected = !it.selected) else it }
                        },
                        onOpen = { openAppSettings(context, app.packageName) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionButton(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.onFocusChanged { focused = it.isFocused }
            .then(if (focused) Modifier.border(2.dp, Color.Cyan, RoundedCornerShape(10.dp)) else Modifier),
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
    ) { Text(text, fontSize = 13.sp) }
}

@Composable
private fun AppRow(app: AppCacheInfo, onToggle: () -> Unit, onOpen: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth()
            .onFocusChanged { focused = it.isFocused }
            .border(if (focused) 2.dp else 0.dp, if (focused) Color.Cyan else Color.Transparent, RoundedCornerShape(12.dp))
            .clickable { onToggle() }
            .focusable(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1A2228))
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(checked = app.selected, onCheckedChange = { onToggle() })
            if (app.icon != null) {
                Image(app.icon.asImageBitmap(), contentDescription = null, modifier = Modifier.size(38.dp).clip(RoundedCornerShape(8.dp)))
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(app.name, color = Color.White, fontWeight = FontWeight.SemiBold)
                Text(app.packageName, color = Color.LightGray, fontSize = 11.sp)
                if (app.systemApp) Text("Aplicativo do sistema", color = Color(0xFF80CBC4), fontSize = 11.sp)
            }
            Text(formatBytes(app.cacheBytes), color = Color(0xFF63E6F2), fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(10.dp))
            TextButton(onClick = onOpen) { Text("Abrir configurações") }
        }
    }
}

private fun hasUsageAccess(context: Context): Boolean {
    val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
    @Suppress("DEPRECATION")
    val mode = appOps.checkOpNoThrow(
        AppOpsManager.OPSTR_GET_USAGE_STATS,
        Process.myUid(),
        context.packageName
    )
    return mode == AppOpsManager.MODE_ALLOWED
}

private fun scanApps(context: Context, includeSystem: Boolean): List<AppCacheInfo> {
    val statsManager = context.getSystemService(Context.STORAGE_STATS_SERVICE) as StorageStatsManager
    val pm = context.packageManager
    val installed = pm.getInstalledApplications(0)
    val result = mutableListOf<AppCacheInfo>()

    for (info in installed) {
        val isSystem = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0
        if (!includeSystem && isSystem) continue
        try {
            val stats = statsManager.queryStatsForPackage(
                StorageManager.UUID_DEFAULT,
                info.packageName,
                Process.myUserHandle()
            )
            val label = pm.getApplicationLabel(info).toString()
            val icon = try { pm.getApplicationIcon(info).toBitmap(96, 96) } catch (_: Exception) { null }
            result.add(AppCacheInfo(label, info.packageName, stats.cacheBytes, isSystem, icon))
        } catch (_: Exception) {
            // Alguns pacotes/profiles não permitem consulta; são ignorados.
        }
    }
    return result.sortedByDescending { it.cacheBytes }
}

private fun openAppSettings(context: Context, packageName: String) {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.parse("package:$packageName")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
}

private fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val units = arrayOf("KB", "MB", "GB", "TB")
    var value = bytes / 1024.0
    var index = 0
    while (value >= 1024 && index < units.lastIndex) {
        value /= 1024.0
        index++
    }
    return String.format(Locale.getDefault(), "%.1f %s", value, units[index])
}

package com.worktil.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun WorkTilDesktopApp() {
    var themeId by remember { mutableStateOf(DesktopThemeId.NAVY) }
    var lang by remember { mutableStateOf(DesktopLang.ID) }
    var route by remember { mutableStateOf("home") }
    var activeFile by remember { mutableStateOf<File?>(null) }
    val recentFiles = remember { mutableStateListOf<File>() }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val notify: (String) -> Unit = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
    val recordFile: (File) -> Unit = { f ->
        recentFiles.removeAll { it.absolutePath == f.absolutePath }
        recentFiles.add(0, f)
    }

    WorkTilDesktopTheme(themeId = themeId) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background
        ) { inner ->
            Row(modifier = Modifier.fillMaxSize().padding(inner)) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxHeight().width(92.dp)
                ) {
                    Spacer(Modifier.height(12.dp))
                    Text("WorkTil", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(16.dp))
                    val items = listOf(
                        Triple("home", if (lang == DesktopLang.ID) "Beranda" else "Home", Icons.Outlined.Home),
                        Triple("viewer", "Viewer", Icons.Outlined.PictureAsPdf),
                        Triple("pdf_tools", if (lang == DesktopLang.ID) "Alat PDF" else "PDF Tools", Icons.Outlined.Compress),
                        Triple("signature", "TTD", Icons.Outlined.Draw),
                        Triple("templates", "Template", Icons.Outlined.Description),
                        Triple("quick", "Tools", Icons.Outlined.Calculate)
                    )
                    items.forEach { (id, label, icon) ->
                        NavigationRailItem(
                            selected = route == id,
                            onClick = { route = id },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label, maxLines = 1) }
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    // Theme swatch quick cycle
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) {
                        DesktopThemeId.entries.forEach { t ->
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(t.previewPrimary)
                                    .clickable { themeId = t }
                            )
                        }
                    }
                    TextButton(onClick = { lang = if (lang == DesktopLang.ID) DesktopLang.EN else DesktopLang.ID }) {
                        Text(lang.code)
                    }
                    Spacer(Modifier.height(10.dp))
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (route) {
                        "home" -> DesktopHomeView(
                            lang = lang,
                            recentFiles = recentFiles,
                            onNavigate = { route = it },
                            onOpenFile = { f -> activeFile = f; recordFile(f); route = "viewer" }
                        )
                        "viewer" -> DesktopViewerView(
                            lang = lang,
                            initialFile = activeFile,
                            onFileOpened = { recordFile(it) },
                            onNotify = notify
                        )
                        "pdf_tools" -> DesktopPdfToolsView(lang = lang, onNotify = notify)
                        "signature" -> DesktopSignatureView(lang = lang, onNotify = notify)
                        "templates" -> DesktopTemplatesView(lang = lang, onNotify = notify)
                        "quick" -> DesktopQuickToolsView(lang = lang, onNotify = notify)
                    }
                }
            }
        }
    }
}

package com.example.app

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.data.DocType
import com.example.core.data.DocumentRecord
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalAppStrings
import com.example.ui.WorkTilViewModel
import com.example.ui.screens.AiStudioScreen
import com.example.ui.screens.ArchiveScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PdfEditorScreen
import com.example.ui.screens.PdfToolsScreen
import com.example.ui.screens.QuickToolsScreen
import com.example.ui.screens.ScannerOcrScreen
import com.example.ui.screens.SettingsSheet
import com.example.ui.screens.SignatureStudioScreen
import com.example.ui.screens.TemplatesScreen
import com.example.ui.screens.ToolsHubScreen
import com.example.ui.screens.ViewerScreen
import com.example.ui.theme.WorkTilTheme
import java.io.File

private enum class MainTab(
    val route: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("tab_home", Icons.Filled.Home, Icons.Outlined.Home),
    TOOLS("tab_tools", Icons.Filled.GridView, Icons.Outlined.GridView),
    AI("tab_ai", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
    ARCHIVE("tab_archive", Icons.Filled.Folder, Icons.Outlined.Folder)
}

@Composable
fun WorkTilApp(viewModel: WorkTilViewModel) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val documents by viewModel.documents.collectAsStateWithLifecycle()
    val signatures by viewModel.signatures.collectAsStateWithLifecycle()
    val activeDoc by viewModel.activeDoc.collectAsStateWithLifecycle()
    val isUnlocked by viewModel.isUnlocked.collectAsStateWithLifecycle()

    val strings = remember(prefs.language) { AppStrings(prefs.language) }
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    var currentRoute by remember { mutableStateOf("tab_home") }
    var showSettings by remember { mutableStateOf(false) }

    // Toast/snackbar relay
    LaunchedEffect(Unit) {
        viewModel.toastEvent.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Unlock automatically if lock disabled
    LaunchedEffect(prefs.biometricLockEnabled) {
        if (!prefs.biometricLockEnabled) viewModel.setUnlocked(true)
    }

    val openDocPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importUri(uri) { doc ->
                currentRoute = "viewer"
            }
        }
    }

    val triggerImport: () -> Unit = {
        openDocPicker.launch(
            arrayOf(
                "application/pdf",
                "image/*",
                "text/plain",
                "text/csv",
                "application/zip",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                "application/vnd.openxmlformats-officedocument.presentationml.presentation",
                "*/*"
            )
        )
    }

    val navigateTo: (String) -> Unit = { route ->
        when (route) {
            "editor_pick" -> {
                val firstPdf = activeDoc?.takeIf { it.docType == DocType.PDF }
                    ?: documents.firstOrNull { it.docType == DocType.PDF }
                if (firstPdf != null) {
                    viewModel.selectDocument(firstPdf)
                    currentRoute = "editor"
                } else {
                    viewModel.emitMessage("Import a PDF first to open the editor.")
                    triggerImport()
                }
            }
            else -> currentRoute = route
        }
    }

    val openDocument: (DocumentRecord) -> Unit = { doc ->
        viewModel.selectDocument(doc)
        currentRoute = "viewer"
    }

    CompositionLocalProvider(LocalAppStrings provides strings) {
        WorkTilTheme(themeId = prefs.themeId) {
            if (prefs.biometricLockEnabled && !isUnlocked) {
                BiometricLockScreen(
                    onUnlockClick = {
                        val activity = context as? FragmentActivity
                        if (activity == null) {
                            viewModel.setUnlocked(true)
                            return@BiometricLockScreen
                        }
                        val manager = BiometricManager.from(activity)
                        val authenticators = BiometricManager.Authenticators.BIOMETRIC_WEAK or
                            BiometricManager.Authenticators.DEVICE_CREDENTIAL
                        if (manager.canAuthenticate(authenticators) != BiometricManager.BIOMETRIC_SUCCESS) {
                            viewModel.setUnlocked(true)
                            return@BiometricLockScreen
                        }
                        val prompt = BiometricPrompt(
                            activity,
                            ContextCompat.getMainExecutor(activity),
                            object : BiometricPrompt.AuthenticationCallback() {
                                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                                    viewModel.setUnlocked(true)
                                }
                                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                                    viewModel.emitMessage(errString.toString())
                                }
                            }
                        )
                        val info = BiometricPrompt.PromptInfo.Builder()
                            .setTitle(strings.unlockTitle)
                            .setSubtitle(strings.unlockDesc)
                            .setAllowedAuthenticators(authenticators)
                            .build()
                        prompt.authenticate(info)
                    }
                )
                return@WorkTilTheme
            }

            val isMainTab = currentRoute.startsWith("tab_")
            if (!isMainTab && currentRoute !in listOf("viewer", "editor", "pdf_tools", "signature", "scanner", "templates", "quick_tools")) {
                currentRoute = "tab_home"
            }
            if (!isMainTab) {
                BackHandler { currentRoute = "tab_home" }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        if (isMainTab && !useRail) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 2.dp
                            ) {
                                MainTab.entries.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    val label = when (tab) {
                                        MainTab.HOME -> strings.navHome
                                        MainTab.TOOLS -> strings.navTools
                                        MainTab.AI -> strings.navAi
                                        MainTab.ARCHIVE -> strings.navArchive
                                    }
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { currentRoute = tab.route },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = label
                                            )
                                        },
                                        label = { Text(label, maxLines = 1) },
                                        modifier = Modifier.testTag("nav_${tab.route}")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (isMainTab && useRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                MainTab.entries.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    val label = when (tab) {
                                        MainTab.HOME -> strings.navHome
                                        MainTab.TOOLS -> strings.navTools
                                        MainTab.AI -> strings.navAi
                                        MainTab.ARCHIVE -> strings.navArchive
                                    }
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { currentRoute = tab.route },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = label
                                            )
                                        },
                                        label = { Text(label, maxLines = 1) }
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            Crossfade(targetState = currentRoute, label = "worktil_nav") { route ->
                                when (route) {
                                    "tab_home" -> HomeScreen(
                                        documents = documents,
                                        signatureCount = signatures.size,
                                        onImportDocument = triggerImport,
                                        onOpenDocument = openDocument,
                                        onToggleFavorite = { viewModel.toggleFavorite(it) },
                                        onNavigateRoute = navigateTo,
                                        onToggleLanguage = { viewModel.toggleLanguage() },
                                        onOpenSettings = { showSettings = true }
                                    )
                                    "tab_tools" -> ToolsHubScreen(
                                        onImportDocument = triggerImport,
                                        onNavigateRoute = navigateTo
                                    )
                                    "tab_ai" -> AiStudioScreen(
                                        documents = documents,
                                        viewModel = viewModel
                                    )
                                    "tab_archive" -> ArchiveScreen(
                                        documents = documents,
                                        signatures = signatures,
                                        onImportDocument = triggerImport,
                                        onOpenDocument = openDocument,
                                        onShareDocument = {
                                            viewModel.repository.shareFile(File(it.filePath), it.docType.mime)
                                        },
                                        onToggleFavorite = { viewModel.toggleFavorite(it) },
                                        onRenameDocument = { doc, name, folder ->
                                            viewModel.renameDocument(doc, name, folder)
                                        },
                                        onDeleteDocument = { viewModel.deleteDocument(it) },
                                        onOpenSignatureStudio = { currentRoute = "signature" },
                                        onDeleteSignature = { viewModel.deleteSignature(it) }
                                    )
                                    "viewer" -> {
                                        val doc = activeDoc ?: documents.firstOrNull()
                                        if (doc != null) {
                                            ViewerScreen(
                                                doc = doc,
                                                allDocuments = documents,
                                                viewModel = viewModel,
                                                onBack = { currentRoute = "tab_home" },
                                                onOpenEditor = {
                                                    viewModel.selectDocument(it)
                                                    currentRoute = "editor"
                                                },
                                                onSendToAi = {
                                                    viewModel.attachDocumentForAi(it)
                                                    currentRoute = "tab_ai"
                                                }
                                            )
                                        } else {
                                            currentRoute = "tab_home"
                                        }
                                    }
                                    "editor" -> {
                                        val doc = activeDoc ?: documents.firstOrNull { it.docType == DocType.PDF }
                                        if (doc != null) {
                                            PdfEditorScreen(
                                                doc = doc,
                                                signatures = signatures,
                                                viewModel = viewModel,
                                                onBack = { currentRoute = "viewer" },
                                                onExported = { exported ->
                                                    viewModel.selectDocument(exported)
                                                    currentRoute = "viewer"
                                                },
                                                onOpenSignatureStudio = { currentRoute = "signature" }
                                            )
                                        } else {
                                            currentRoute = "tab_home"
                                        }
                                    }
                                    "pdf_tools" -> PdfToolsScreen(
                                        documents = documents,
                                        viewModel = viewModel,
                                        onImportDocument = triggerImport,
                                        onOpenDocument = openDocument,
                                        onBack = { currentRoute = "tab_home" }
                                    )
                                    "signature" -> SignatureStudioScreen(
                                        signatures = signatures,
                                        viewModel = viewModel,
                                        onBack = { currentRoute = "tab_home" }
                                    )
                                    "scanner" -> ScannerOcrScreen(
                                        viewModel = viewModel,
                                        onBack = { currentRoute = "tab_home" },
                                        onPdfCreated = openDocument,
                                        onSendTextToAi = { label, text ->
                                            viewModel.attachRawTextForAi(label, text)
                                            currentRoute = "tab_ai"
                                        }
                                    )
                                    "templates" -> TemplatesScreen(
                                        viewModel = viewModel,
                                        onBack = { currentRoute = "tab_home" },
                                        onCreated = openDocument
                                    )
                                    "quick_tools" -> QuickToolsScreen(
                                        documents = documents,
                                        viewModel = viewModel,
                                        onBack = { currentRoute = "tab_home" }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (showSettings) {
                SettingsSheet(
                    prefs = prefs,
                    onSelectTheme = { viewModel.setTheme(it) },
                    onSelectLanguage = { viewModel.setLanguage(it) },
                    onToggleBiometric = { viewModel.setBiometricLock(it) },
                    onSelectCompression = { viewModel.setDefaultCompression(it) },
                    onDismiss = { showSettings = false }
                )
            }
        }
    }
}

@Composable
private fun BiometricLockScreen(onUnlockClick: () -> Unit) {
    val s = LocalAppStrings.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Outlined.Fingerprint,
                    contentDescription = s.unlockTitle,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(44.dp)
                )
            }
            Text(s.unlockTitle, style = MaterialTheme.typography.headlineMedium)
            Text(
                s.unlockDesc,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = onUnlockClick,
                modifier = Modifier.testTag("biometric_unlock_btn")
            ) {
                Icon(Icons.Outlined.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(s.unlockBtn)
            }
        }
    }
}

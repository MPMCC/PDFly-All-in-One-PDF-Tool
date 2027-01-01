package com.example.ui.navigation

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.data.local.DocumentEntity
import com.example.data.model.ExportFormat
import com.example.data.pdf.FileShareHelper
import com.example.ui.components.AdBannerSlot
import com.example.ui.components.BusyProgressOverlay
import com.example.ui.components.CompressionDialog
import com.example.ui.components.DocumentCardActions
import com.example.ui.components.ExportFormatDialog
import com.example.ui.components.MergeDocumentsDialog
import com.example.ui.components.PasswordDialog
import com.example.ui.components.PickDocumentDialog
import com.example.ui.components.ProPaywallSheet
import com.example.ui.components.SplitRangeDialog
import com.example.ui.components.TextInputDialog
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.PageManagerScreen
import com.example.ui.screens.ScannerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SignaturesScreen
import com.example.ui.screens.ToolsScreen
import com.example.ui.screens.ViewerScreen
import com.example.ui.state.PdflyViewModel
import com.example.ui.state.UiEvent

object PdflyRoutes {
    const val LIBRARY = "library"
    const val TOOLS = "tools"
    const val SCAN = "scan"
    const val SIGNATURES = "signatures"
    const val SETTINGS = "settings"
    const val VIEWER = "viewer/{docId}"
    const val PAGE_MANAGER = "page_manager/{docId}"

    fun viewer(docId: Long) = "viewer/$docId"
    fun pageManager(docId: Long) = "page_manager/$docId"
}

private data class TopDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val topDestinations = listOf(
    TopDestination(PdflyRoutes.LIBRARY, R.string.nav_library, Icons.Filled.Folder, Icons.Outlined.Folder),
    TopDestination(PdflyRoutes.TOOLS, R.string.nav_tools, Icons.Filled.Build, Icons.Outlined.Build),
    TopDestination(PdflyRoutes.SCAN, R.string.nav_scan, Icons.Filled.DocumentScanner, Icons.Outlined.DocumentScanner),
    TopDestination(PdflyRoutes.SIGNATURES, R.string.nav_signatures, Icons.Filled.Draw, Icons.Outlined.Draw),
    TopDestination(PdflyRoutes.SETTINGS, R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings),
)

private enum class PendingPickerAction {
    SPLIT, ORGANIZE, COMPRESS, LOCK, UNLOCK, EXPORT_ANY, EXPORT_PNG, EXPORT_DOCX, EXPORT_XLSX, EXPORT_PPTX, EXPORT_TXT
}

@Composable
fun PdflyApp(
    viewModel: PdflyViewModel,
    incomingPdfUri: Uri? = null,
    onConsumeIncomingUri: () -> Unit = {},
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val libraryState by viewModel.libraryState.collectAsState()
    val allDocs by viewModel.allDocuments.collectAsState()
    val signatures by viewModel.signatures.collectAsState()
    val prefs by viewModel.preferences.collectAsState()
    val busyLabel by viewModel.busyLabel.collectAsState()
    val paywallVisible by viewModel.paywallVisible.collectAsState()
    val paywallReason by viewModel.paywallReason.collectAsState()

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showChrome = currentRoute in topDestinations.map { it.route }

    // Modal state
    var showCreateBlank by remember { mutableStateOf(false) }
    var showMergeDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<DocumentEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<DocumentEntity?>(null) }
    var splitTarget by remember { mutableStateOf<DocumentEntity?>(null) }
    var compressTarget by remember { mutableStateOf<DocumentEntity?>(null) }
    var exportTarget by remember { mutableStateOf<DocumentEntity?>(null) }
    var passwordTarget by remember { mutableStateOf<Pair<DocumentEntity, Boolean>?>(null) } // doc, openAfterUnlock
    var pickerAction by remember { mutableStateOf<PendingPickerAction?>(null) }

    val openPdfPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            viewModel.importPdf(uri, openImmediately = true)
        }
    }

    val imagesToPdfPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(20)
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.imagesToPdf(uris, "Images Bundle")
        }
    }

    LaunchedEffect(incomingPdfUri) {
        if (incomingPdfUri != null) {
            viewModel.importPdf(incomingPdfUri, openImmediately = true)
            onConsumeIncomingUri()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.Message -> snackbarHostState.showSnackbar(event.text)
                is UiEvent.OpenViewer -> navController.navigate(PdflyRoutes.viewer(event.docId))
                is UiEvent.ShareFiles -> FileShareHelper.shareMultipleFiles(
                    context = context,
                    files = event.files,
                    mimeType = event.mimeType,
                    chooserTitle = event.title,
                )
            }
        }
    }

    fun openDocSmart(doc: DocumentEntity) {
        if (doc.isLocked) {
            passwordTarget = doc to true
        } else {
            navController.navigate(PdflyRoutes.viewer(doc.id))
        }
    }

    val cardActions = remember {
        DocumentCardActions(
            onOpen = { openDocSmart(it) },
            onFavorite = { viewModel.toggleFavorite(it) },
            onRename = { renameTarget = it },
            onManagePages = { navController.navigate(PdflyRoutes.pageManager(it.id)) },
            onSplit = { splitTarget = it },
            onCompress = { compressTarget = it },
            onExport = { exportTarget = it },
            onProtectToggle = { passwordTarget = it to false },
            onShare = { viewModel.shareDocument(it) },
            onDelete = { deleteTarget = it },
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 700.dp

        Scaffold(
            contentWindowInsets = if (showChrome) WindowInsets.safeDrawing else WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (showChrome && !useNavRail) {
                    androidx.compose.foundation.layout.Column {
                        if (!prefs.isPro && (currentRoute == PdflyRoutes.LIBRARY || currentRoute == PdflyRoutes.TOOLS)) {
                            AdBannerSlot(onRemoveAds = { viewModel.openPaywall("Remove banner ads with PDFly Pro.") })
                        }
                        NavigationBar(
                            windowInsets = WindowInsets.navigationBars,
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 4.dp,
                        ) {
                            topDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(dest.route) {
                                            popUpTo(PdflyRoutes.LIBRARY) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes),
                                        )
                                    },
                                    label = { Text(stringResource(dest.labelRes)) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    ),
                                    modifier = Modifier.testTag("nav_tab_${dest.route}"),
                                )
                            }
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (showChrome && useNavRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        topDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(dest.route) {
                                        popUpTo(PdflyRoutes.LIBRARY) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = PdflyRoutes.LIBRARY,
                    modifier = Modifier.weight(1f),
                ) {
                    composable(PdflyRoutes.LIBRARY) {
                        LibraryScreen(
                            state = libraryState,
                            cardActions = cardActions,
                            onSearchChange = viewModel::setSearchQuery,
                            onFilterChange = viewModel::setFilter,
                            onToggleViewMode = viewModel::toggleGridView,
                            onSortChange = viewModel::setSortOption,
                            onImportPdf = { openPdfPicker.launch(arrayOf("application/pdf")) },
                            onScanDoc = { navController.navigate(PdflyRoutes.SCAN) },
                            onMergePdfs = { showMergeDialog = true },
                            onConvert = { pickerAction = PendingPickerAction.EXPORT_ANY },
                            onSign = { navController.navigate(PdflyRoutes.SIGNATURES) },
                            onImagesToPdf = {
                                imagesToPdfPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onCreateBlankPdf = { showCreateBlank = true },
                            onOpenPaywall = { viewModel.openPaywall() },
                        )
                    }
                    composable(PdflyRoutes.TOOLS) {
                        ToolsScreen(
                            onMerge = { showMergeDialog = true },
                            onSplit = { pickerAction = PendingPickerAction.SPLIT },
                            onOrganizePages = { pickerAction = PendingPickerAction.ORGANIZE },
                            onCreateBlank = { showCreateBlank = true },
                            onCompress = { pickerAction = PendingPickerAction.COMPRESS },
                            onImagesToPdf = {
                                imagesToPdfPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onPdfToImages = { pickerAction = PendingPickerAction.EXPORT_PNG },
                            onPdfToWord = { pickerAction = PendingPickerAction.EXPORT_DOCX },
                            onPdfToExcel = { pickerAction = PendingPickerAction.EXPORT_XLSX },
                            onPdfToSlides = { pickerAction = PendingPickerAction.EXPORT_PPTX },
                            onPdfToText = { pickerAction = PendingPickerAction.EXPORT_TXT },
                            onOpenScanner = { navController.navigate(PdflyRoutes.SCAN) },
                            onLockPdf = { pickerAction = PendingPickerAction.LOCK },
                            onUnlockPdf = { pickerAction = PendingPickerAction.UNLOCK },
                            onOpenSignatures = { navController.navigate(PdflyRoutes.SIGNATURES) },
                            onImportCloud = { openPdfPicker.launch(arrayOf("application/pdf")) },
                        )
                    }
                    composable(PdflyRoutes.SCAN) {
                        ScannerScreen(viewModel = viewModel)
                    }
                    composable(PdflyRoutes.SIGNATURES) {
                        SignaturesScreen(
                            signatures = signatures,
                            onSaveSignature = viewModel::saveSignature,
                            onDeleteSignature = viewModel::deleteSignature,
                        )
                    }
                    composable(PdflyRoutes.SETTINGS) {
                        SettingsScreen(
                            prefs = prefs,
                            storage = libraryState.storageStats,
                            onAppThemeChange = viewModel::setAppTheme,
                            onReaderThemeChange = viewModel::setReaderTheme,
                            onFontSizeChange = viewModel::setReflowFontSize,
                            onCompressionChange = viewModel::setDefaultCompression,
                            onClearCache = viewModel::clearCache,
                            onImportCloud = { openPdfPicker.launch(arrayOf("application/pdf")) },
                            onOpenPaywall = { viewModel.openPaywall() },
                            onSwitchToFree = { viewModel.setProPlan(com.example.data.model.ProPlan.FREE) },
                            onResetQuota = viewModel::resetDailyQuota,
                        )
                    }
                    composable(
                        route = PdflyRoutes.VIEWER,
                        arguments = listOf(navArgument("docId") { type = NavType.LongType }),
                    ) { entry ->
                        val docId = entry.arguments?.getLong("docId") ?: 0L
                        ViewerScreen(
                            docId = docId,
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                            onOpenPageManager = { id -> navController.navigate(PdflyRoutes.pageManager(id)) },
                        )
                    }
                    composable(
                        route = PdflyRoutes.PAGE_MANAGER,
                        arguments = listOf(navArgument("docId") { type = NavType.LongType }),
                    ) { entry ->
                        val docId = entry.arguments?.getLong("docId") ?: 0L
                        PageManagerScreen(
                            docId = docId,
                            viewModel = viewModel,
                            onBack = { navController.popBackStack() },
                        )
                    }
                }
            }
        }
    }

    // Shared Tool Dialogs
    if (showCreateBlank) {
        TextInputDialog(
            title = "New Blank PDF",
            label = "Document title",
            initialValue = "Quick Notes",
            confirmLabel = "Create",
            hint = "Creates a fresh A4 PDF ready for sketching, notes, and signing.",
            onDismiss = { showCreateBlank = false },
            onConfirm = { title -> viewModel.createBlankPdf(title, 2) },
        )
    }

    if (showMergeDialog) {
        MergeDocumentsDialog(
            documents = allDocs,
            onDismiss = { showMergeDialog = false },
            onConfirm = { selected, title -> viewModel.mergeDocuments(selected, title) },
        )
    }

    renameTarget?.let { doc ->
        TextInputDialog(
            title = "Rename Document",
            label = "New title",
            initialValue = doc.title,
            confirmLabel = "Rename",
            onDismiss = { renameTarget = null },
            onConfirm = { viewModel.renameDocument(doc, it) },
        )
    }

    deleteTarget?.let { doc ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete Document?") },
            text = { Text("This permanently deletes \"${doc.title}\" and its local annotations from this device.") },
            confirmButton = {
                Button(onClick = { viewModel.deleteDocument(doc); deleteTarget = null }) {
                    Text("Delete")
                }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancel") } },
        )
    }

    splitTarget?.let { doc ->
        SplitRangeDialog(
            doc = doc,
            onDismiss = { splitTarget = null },
            onConfirm = { range, outTitle -> viewModel.splitDocument(doc, range, outTitle) },
        )
    }

    compressTarget?.let { doc ->
        CompressionDialog(
            doc = doc,
            initialLevel = prefs.defaultCompression,
            onDismiss = { compressTarget = null },
            onConfirm = { level -> viewModel.compressDocument(doc, level) },
        )
    }

    exportTarget?.let { doc ->
        ExportFormatDialog(
            docTitle = doc.title,
            onDismiss = { exportTarget = null },
            onSelect = { fmt -> viewModel.exportDocument(doc, fmt) },
        )
    }

    passwordTarget?.let { (doc, openAfter) ->
        PasswordDialog(
            title = if (doc.isLocked) "Unlock PDF" else "Protect PDF",
            subtitle = if (doc.isLocked) "Enter the password to decrypt \"${doc.title}\"."
            else "Encrypt \"${doc.title}\" with 128-bit password protection.",
            isUnlock = doc.isLocked,
            onDismiss = { passwordTarget = null },
            onConfirm = { pw ->
                if (doc.isLocked) viewModel.unlockDocument(doc, pw, openAfter)
                else viewModel.protectDocument(doc, pw)
            },
        )
    }

    pickerAction?.let { action ->
        val filteredList = when (action) {
            PendingPickerAction.UNLOCK -> allDocs.filter { it.isLocked }
            else -> allDocs.filter { !it.isLocked }
        }
        val title = when (action) {
            PendingPickerAction.SPLIT -> "Pick PDF to Split"
            PendingPickerAction.ORGANIZE -> "Pick PDF to Organize"
            PendingPickerAction.COMPRESS -> "Pick PDF to Compress"
            PendingPickerAction.LOCK -> "Pick PDF to Encrypt"
            PendingPickerAction.UNLOCK -> "Pick Locked PDF to Unlock"
            PendingPickerAction.EXPORT_ANY -> "Pick PDF to Convert"
            PendingPickerAction.EXPORT_PNG -> "Pick PDF → Images"
            PendingPickerAction.EXPORT_DOCX -> "Pick PDF → Word (.docx)"
            PendingPickerAction.EXPORT_XLSX -> "Pick PDF → Excel (.xlsx)"
            PendingPickerAction.EXPORT_PPTX -> "Pick PDF → Slides (.pptx)"
            PendingPickerAction.EXPORT_TXT -> "Pick PDF → Text (.txt)"
        }
        PickDocumentDialog(
            title = title,
            documents = filteredList,
            includeLocked = action == PendingPickerAction.UNLOCK,
            onDismiss = { pickerAction = null },
            onSelect = { doc ->
                when (action) {
                    PendingPickerAction.SPLIT -> splitTarget = doc
                    PendingPickerAction.ORGANIZE -> navController.navigate(PdflyRoutes.pageManager(doc.id))
                    PendingPickerAction.COMPRESS -> compressTarget = doc
                    PendingPickerAction.LOCK -> passwordTarget = doc to false
                    PendingPickerAction.UNLOCK -> passwordTarget = doc to true
                    PendingPickerAction.EXPORT_ANY -> exportTarget = doc
                    PendingPickerAction.EXPORT_PNG -> viewModel.exportDocument(doc, ExportFormat.PNG)
                    PendingPickerAction.EXPORT_DOCX -> viewModel.exportDocument(doc, ExportFormat.DOCX)
                    PendingPickerAction.EXPORT_XLSX -> viewModel.exportDocument(doc, ExportFormat.XLSX)
                    PendingPickerAction.EXPORT_PPTX -> viewModel.exportDocument(doc, ExportFormat.PPTX)
                    PendingPickerAction.EXPORT_TXT -> viewModel.exportDocument(doc, ExportFormat.TXT)
                }
            },
        )
    }

    if (paywallVisible) {
        ProPaywallSheet(
            reason = paywallReason,
            currentPlan = prefs.proPlan,
            onActivatePreviewPlan = viewModel::setProPlan,
            onSwitchToFree = { viewModel.setProPlan(com.example.data.model.ProPlan.FREE) },
            onDismiss = viewModel::dismissPaywall,
        )
    }

    BusyProgressOverlay(busyLabel)
}

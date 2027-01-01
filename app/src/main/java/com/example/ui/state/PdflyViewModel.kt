package com.example.ui.state

import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AnnotationEntity
import com.example.data.local.BookmarkEntity
import com.example.data.local.DocumentEntity
import com.example.data.local.SignatureEntity
import com.example.data.local.UserPreferences
import com.example.data.model.AppThemeMode
import com.example.data.model.CompressionLevel
import com.example.data.model.ExportFormat
import com.example.data.model.FreemiumLimits
import com.example.data.model.LibraryFilter
import com.example.data.model.PageManagerItem
import com.example.data.model.PdfFormField
import com.example.data.model.PdfSearchMatch
import com.example.data.model.ProPlan
import com.example.data.model.ReaderTheme
import com.example.data.model.ScanFilter
import com.example.data.model.ScannedPage
import com.example.data.model.SortOption
import com.example.data.model.StorageStats
import com.example.data.pdf.FileShareHelper
import com.example.data.repository.PdflyRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

sealed interface UiEvent {
    data class Message(val text: String, val isError: Boolean = false) : UiEvent
    data class OpenViewer(val docId: Long) : UiEvent
    data class ShareFiles(val files: List<File>, val mimeType: String, val title: String) : UiEvent
}

data class LibraryUiState(
    val documents: List<DocumentEntity> = emptyList(),
    val filteredDocuments: List<DocumentEntity> = emptyList(),
    val searchQuery: String = "",
    val activeFilter: LibraryFilter = LibraryFilter.ALL,
    val preferences: UserPreferences = UserPreferences(),
    val storageStats: StorageStats = StorageStats(),
)

class PdflyViewModel(val repository: PdflyRepository) : ViewModel() {
    private val _searchQuery = MutableStateFlow("")
    private val _activeFilter = MutableStateFlow(LibraryFilter.ALL)
    private val _busyLabel = MutableStateFlow<String?>(null)
    val busyLabel: StateFlow<String?> = _busyLabel.asStateFlow()

    private val _paywallVisible = MutableStateFlow(false)
    val paywallVisible: StateFlow<Boolean> = _paywallVisible.asStateFlow()

    private val _paywallReason = MutableStateFlow<String?>(null)
    val paywallReason: StateFlow<String?> = _paywallReason.asStateFlow()

    private val _storageStats = MutableStateFlow(StorageStats())
    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    private val _scannedPages = MutableStateFlow<List<ScannedPage>>(emptyList())
    val scannedPages: StateFlow<List<ScannedPage>> = _scannedPages.asStateFlow()

    val signatures: StateFlow<List<SignatureEntity>> = repository.signaturesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val preferences: StateFlow<UserPreferences> = repository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    val allDocuments: StateFlow<List<DocumentEntity>> = repository.documentsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val libraryState: StateFlow<LibraryUiState> = combine(
        repository.documentsFlow,
        _searchQuery,
        _activeFilter,
        repository.preferencesFlow,
        _storageStats,
    ) { docs, query, filter, prefs, storage ->
        val q = query.trim().lowercase()
        val filtered = docs.filter { doc ->
            val matchesQuery = q.isEmpty() || doc.title.lowercase().contains(q) || doc.folderTag.lowercase().contains(q)
            val matchesFilter = when (filter) {
                LibraryFilter.ALL -> true
                LibraryFilter.RECENT -> (System.currentTimeMillis() - doc.lastOpenedAt) <= 7L * 24L * 3_600_000L
                LibraryFilter.STARRED -> doc.isFavorite
                LibraryFilter.SCANNED -> doc.folderTag.equals("Scanned", ignoreCase = true)
                LibraryFilter.FORMS -> doc.hasForms
                LibraryFilter.LOCKED -> doc.isLocked
                LibraryFilter.ANNOTATED -> doc.hasAnnotations
            }
            matchesQuery && matchesFilter
        }.let { list ->
            when (prefs.sortOption) {
                SortOption.RECENT -> list.sortedByDescending { it.lastOpenedAt }
                SortOption.NAME -> list.sortedBy { it.title.lowercase() }
                SortOption.SIZE -> list.sortedByDescending { it.fileSizeBytes }
                SortOption.PAGES -> list.sortedByDescending { it.pageCount }
            }
        }
        LibraryUiState(
            documents = docs,
            filteredDocuments = filtered,
            searchQuery = query,
            activeFilter = filter,
            preferences = prefs,
            storageStats = storage,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LibraryUiState())

    init {
        viewModelScope.launch {
            runCatching { repository.ensureInitialSamples() }
            refreshStorageStats()
        }
    }

    fun setSearchQuery(q: String) {
        _searchQuery.value = q
    }

    fun setFilter(filter: LibraryFilter) {
        _activeFilter.value = filter
    }

    fun refreshStorageStats() {
        viewModelScope.launch {
            _storageStats.value = repository.getStorageStats(allDocuments.value.size)
        }
    }

    fun importPdf(uri: Uri, openImmediately: Boolean = true) {
        runBusy("Importing PDF...") {
            val doc = repository.importPdf(uri)
            refreshStorageStats()
            _events.emit(UiEvent.Message("Imported \"${doc.title}\""))
            if (openImmediately) _events.emit(UiEvent.OpenViewer(doc.id))
        }
    }

    fun createBlankPdf(title: String, pages: Int) {
        runBusy("Creating document...") {
            val doc = repository.createBlankPdf(title.ifBlank { "Untitled Note" }, pages)
            refreshStorageStats()
            _events.emit(UiEvent.Message("Created \"${doc.title}\""))
            _events.emit(UiEvent.OpenViewer(doc.id))
        }
    }

    fun openPaywall(reason: String? = null) {
        _paywallReason.value = reason
        _paywallVisible.value = true
    }

    fun dismissPaywall() {
        _paywallVisible.value = false
    }

    fun setProPlan(plan: ProPlan) {
        viewModelScope.launch {
            repository.setProPlan(plan)
            _events.emit(
                UiEvent.Message(
                    if (plan == ProPlan.FREE) "Switched to Free tier preview"
                    else "PDFly Pro (${plan.label}) preview unlocked"
                )
            )
        }
    }

    fun resetDailyQuota() {
        viewModelScope.launch {
            repository.resetDailyUtilityUsage()
            _events.emit(UiEvent.Message("Daily utility quota reset (2/2 available)"))
        }
    }

    private fun checkDailyUtilityQuota(taskName: String): Boolean {
        val current = preferences.value
        if (current.isPro) return true
        if (current.remainingDailyUtilities() <= 0) {
            openPaywall("Daily limit reached (2/2 free utility tasks used today). Upgrade to Pro for unlimited $taskName.")
            return false
        }
        return true
    }

    fun mergeDocuments(docs: List<DocumentEntity>, outputTitle: String) {
        if (!checkDailyUtilityQuota("merges")) return
        runBusy("Merging ${docs.size} PDFs...") {
            val doc = repository.mergeDocuments(docs, outputTitle.ifBlank { "Merged PDF" })
            if (!preferences.value.isPro) repository.recordUtilityUsage()
            refreshStorageStats()
            _events.emit(UiEvent.Message("Merged into \"${doc.title}\" (${doc.pageCount} pages)"))
            _events.emit(UiEvent.OpenViewer(doc.id))
        }
    }

    fun splitDocument(doc: DocumentEntity, rangeText: String, outputTitle: String) {
        if (!checkDailyUtilityQuota("splits")) return
        runBusy("Splitting pages...") {
            val out = repository.splitDocument(doc, rangeText, outputTitle.ifBlank { "${doc.title} Split" })
            if (!preferences.value.isPro) repository.recordUtilityUsage()
            refreshStorageStats()
            _events.emit(UiEvent.Message("Saved \"${out.title}\" (${out.pageCount} pages)"))
            _events.emit(UiEvent.OpenViewer(out.id))
        }
    }

    fun compressDocument(doc: DocumentEntity, level: CompressionLevel) {
        if (!checkDailyUtilityQuota("compressions")) return
        runBusy("Compressing (${level.label})...") {
            val (out, originalBytes) = repository.compressDocument(doc, level)
            if (!preferences.value.isPro) repository.recordUtilityUsage()
            refreshStorageStats()
            val savedPct = if (originalBytes > 0) {
                (((originalBytes - out.fileSizeBytes).toDouble() / originalBytes) * 100).toInt()
            } else 0
            val summary = if (savedPct > 0) {
                "${FileShareHelper.formatBytes(originalBytes)} → ${FileShareHelper.formatBytes(out.fileSizeBytes)} ($savedPct% smaller)"
            } else {
                "Saved copy: ${FileShareHelper.formatBytes(out.fileSizeBytes)}"
            }
            _events.emit(UiEvent.Message(summary))
        }
    }

    fun protectDocument(doc: DocumentEntity, password: String) {
        if (!preferences.value.isPro) {
            openPaywall("128-bit password encryption is a PDFly Pro feature.")
            return
        }
        runBusy("Encrypting PDF...") {
            repository.protectDocument(doc, password)
            _events.emit(UiEvent.Message("Protected \"${doc.title}\" with 128-bit encryption"))
        }
    }

    fun unlockDocument(doc: DocumentEntity, password: String, openAfter: Boolean = false) {
        runBusy("Unlocking PDF...") {
            repository.unlockDocument(doc, password)
            _events.emit(UiEvent.Message("Unlocked \"${doc.title}\""))
            if (openAfter) _events.emit(UiEvent.OpenViewer(doc.id))
        }
    }

    fun exportDocument(doc: DocumentEntity, format: ExportFormat) {
        val isOfficeProFormat = format == ExportFormat.DOCX || format == ExportFormat.XLSX || format == ExportFormat.PPTX
        if (isOfficeProFormat && !preferences.value.isPro) {
            openPaywall("Exporting to ${format.label} is included in PDFly Pro.")
            return
        }
        runBusy("Exporting to ${format.label}...") {
            val files = repository.exportDocument(doc, format)
            refreshStorageStats()
            if (files.isEmpty()) {
                _events.emit(UiEvent.Message("No pages available to export.", isError = true))
            } else {
                _events.emit(UiEvent.Message("Exported ${files.size} ${format.extension.uppercase()} file(s)"))
                _events.emit(UiEvent.ShareFiles(files, format.mimeType, "Share ${format.label}"))
            }
        }
    }

    fun imagesToPdf(uris: List<Uri>, title: String) {
        runBusy("Building PDF from ${uris.size} image(s)...") {
            val doc = repository.imagesToPdf(uris, title.ifBlank { "Photo Bundle" })
            refreshStorageStats()
            _events.emit(UiEvent.Message("Created \"${doc.title}\" (${doc.pageCount} pages)"))
            _events.emit(UiEvent.OpenViewer(doc.id))
        }
    }

    fun applyPageChanges(doc: DocumentEntity, items: List<PageManagerItem>, onDone: () -> Unit) {
        runBusy("Updating pages...") {
            repository.applyPageManagerChanges(doc, items)
            refreshStorageStats()
            _events.emit(UiEvent.Message("Saved ${items.size} page(s)"))
            onDone()
        }
    }

    fun extractPages(doc: DocumentEntity, indices: List<Int>, outputTitle: String) {
        runBusy("Extracting ${indices.size} page(s)...") {
            val out = repository.extractSelectedPages(doc, indices, outputTitle)
            refreshStorageStats()
            _events.emit(UiEvent.Message("Extracted to \"${out.title}\""))
            _events.emit(UiEvent.OpenViewer(out.id))
        }
    }

    fun toggleFavorite(doc: DocumentEntity) {
        viewModelScope.launch { repository.toggleFavorite(doc) }
    }

    fun renameDocument(doc: DocumentEntity, newTitle: String) {
        if (newTitle.isBlank()) return
        viewModelScope.launch {
            repository.renameDocument(doc, newTitle)
            _events.emit(UiEvent.Message("Renamed to \"${newTitle.trim()}\""))
        }
    }

    fun deleteDocument(doc: DocumentEntity) {
        viewModelScope.launch {
            repository.deleteDocument(doc)
            refreshStorageStats()
            _events.emit(UiEvent.Message("Deleted \"${doc.title}\""))
        }
    }

    fun shareDocument(doc: DocumentEntity) {
        viewModelScope.launch {
            _events.emit(UiEvent.ShareFiles(listOf(File(doc.filePath)), "application/pdf", "Share PDF"))
        }
    }

    // Scanner & Offline OCR
    fun addScanFromUri(uri: Uri) {
        runBusy("Scanning & running offline OCR...") {
            val page = repository.scanEngine.importScanFromUri(uri)
            if (page != null) {
                _scannedPages.value = _scannedPages.value + page
                _events.emit(
                    UiEvent.Message(
                        if (page.extractedText.isNotBlank()) "Page scanned • Text recognized offline"
                        else "Page added to scan queue"
                    )
                )
            }
        }
    }

    fun addScansFromUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        runBusy("Processing ${uris.size} page(s) with OCR...") {
            val added = uris.mapNotNull { repository.scanEngine.importScanFromUri(it) }
            _scannedPages.value = _scannedPages.value + added
            _events.emit(UiEvent.Message("Added ${added.size} scanned page(s)"))
        }
    }

    fun updateScanFilter(pageId: String, filter: ScanFilter) {
        val current = _scannedPages.value.find { it.id == pageId } ?: return
        runBusy("Applying ${filter.label} filter...") {
            val updated = repository.scanEngine.processExistingScan(current.copy(filter = filter))
            _scannedPages.value = _scannedPages.value.map { if (it.id == pageId) updated else it }
        }
    }

    fun rotateScanPage(pageId: String) {
        val current = _scannedPages.value.find { it.id == pageId } ?: return
        runBusy("Rotating scan...") {
            val updated = repository.scanEngine.processExistingScan(
                current.copy(rotationDegrees = (current.rotationDegrees + 90) % 360)
            )
            _scannedPages.value = _scannedPages.value.map { if (it.id == pageId) updated else it }
        }
    }

    fun updateScanCrop(pageId: String, left: Float, top: Float, right: Float, bottom: Float) {
        val current = _scannedPages.value.find { it.id == pageId } ?: return
        runBusy("Cropping & re-running OCR...") {
            val updated = repository.scanEngine.processExistingScan(
                current.copy(cropLeft = left, cropTop = top, cropRight = right, cropBottom = bottom)
            )
            _scannedPages.value = _scannedPages.value.map { if (it.id == pageId) updated else it }
        }
    }

    fun updateScanOcrText(pageId: String, newText: String) {
        _scannedPages.value = _scannedPages.value.map { if (it.id == pageId) it.copy(extractedText = newText) else it }
    }

    fun removeScanPage(pageId: String) {
        _scannedPages.value = _scannedPages.value.filterNot { it.id == pageId }
    }

    fun clearScans() {
        _scannedPages.value = emptyList()
    }

    fun saveScansAsSearchablePdf(title: String) {
        val pages = _scannedPages.value
        if (pages.isEmpty()) return
        if (pages.size > FreemiumLimits.FREE_SCAN_BATCH_LIMIT && !preferences.value.isPro) {
            openPaywall("Batch OCR scanning (${pages.size} pages) requires PDFly Pro. Free tier supports 1-page scans.")
            return
        }
        runBusy("Creating searchable PDF...") {
            val doc = repository.saveScannedPdf(pages, title.ifBlank { "Scanned Document" })
            _scannedPages.value = emptyList()
            refreshStorageStats()
            _events.emit(UiEvent.Message("Saved searchable PDF \"${doc.title}\""))
            _events.emit(UiEvent.OpenViewer(doc.id))
        }
    }

    // Signatures
    fun saveSignature(label: String, isInitials: Boolean, colorHex: Long, bitmap: Bitmap) {
        if (!preferences.value.isPro && signatures.value.size >= FreemiumLimits.FREE_SIGNATURE_LIMIT) {
            openPaywall("Free tier includes 1 saved signature. Upgrade to PDFly Pro for unlimited signatures & initials.")
            return
        }
        runBusy("Saving signature...") {
            repository.saveSignature(label.ifBlank { if (isInitials) "Initials" else "Signature" }, isInitials, colorHex, bitmap)
            refreshStorageStats()
            _events.emit(UiEvent.Message("Saved to Signature Vault"))
        }
    }

    fun deleteSignature(sig: SignatureEntity) {
        viewModelScope.launch {
            repository.deleteSignature(sig)
            refreshStorageStats()
            _events.emit(UiEvent.Message("Signature removed"))
        }
    }

    // Preferences
    fun setAppTheme(mode: AppThemeMode) = viewModelScope.launch { repository.setAppTheme(mode) }
    fun setReaderTheme(theme: ReaderTheme) = viewModelScope.launch { repository.setReaderTheme(theme) }
    fun setReflowFontSize(sizeSp: Float) = viewModelScope.launch { repository.setReflowFontSize(sizeSp) }
    fun setDefaultCompression(level: CompressionLevel) = viewModelScope.launch { repository.setDefaultCompression(level) }
    fun toggleGridView() = viewModelScope.launch { repository.setGridView(!preferences.value.isGridView) }
    fun setSortOption(option: SortOption) = viewModelScope.launch { repository.setSortOption(option) }
    fun clearCache() = runBusy("Clearing cache...") {
        repository.clearThumbCache()
        refreshStorageStats()
        _events.emit(UiEvent.Message("Cache & temporary exports cleared"))
    }

    // Viewer actions
    fun observeDocument(id: Long) = repository.observeDocument(id)
    fun observeAnnotations(docId: Long) = repository.observeAnnotations(docId)
    fun observeBookmarks(docId: Long) = repository.observeBookmarks(docId)

    fun updateLastRead(docId: Long, page: Int) = viewModelScope.launch { repository.updateLastRead(docId, page) }

    fun addAnnotation(ann: AnnotationEntity) = viewModelScope.launch { repository.addAnnotation(ann) }
    fun deleteAnnotation(id: Long, docId: Long) = viewModelScope.launch { repository.deleteAnnotation(id, docId) }
    fun clearPageAnnotations(docId: Long, page: Int) = viewModelScope.launch { repository.clearPageAnnotations(docId, page) }
    fun toggleBookmark(docId: Long, page: Int, active: Boolean) = viewModelScope.launch {
        repository.toggleBookmark(docId, page, active)
    }

    fun burnAnnotationsCopy(doc: DocumentEntity) {
        runBusy("Flattening annotations into PDF...") {
            val out = repository.saveAnnotationsToCopy(doc)
            refreshStorageStats()
            _events.emit(UiEvent.Message("Saved annotated copy \"${out.title}\""))
            _events.emit(UiEvent.OpenViewer(out.id))
        }
    }

    suspend fun loadReflowText(doc: DocumentEntity): List<String> = repository.extractTextPages(doc)
    suspend fun searchInDocument(doc: DocumentEntity, query: String): List<PdfSearchMatch> =
        repository.searchText(doc, query)
    suspend fun loadFormFields(doc: DocumentEntity): List<PdfFormField> = repository.getFormFields(doc)
    fun saveFormFields(doc: DocumentEntity, values: Map<String, String>) {
        runBusy("Saving form fields...") {
            val ok = repository.saveFormFields(doc, values)
            _events.emit(
                UiEvent.Message(
                    if (ok) "Form fields saved into PDF" else "Could not update form fields",
                    isError = !ok,
                )
            )
        }
    }

    private fun runBusy(label: String, block: suspend () -> Unit) {
        viewModelScope.launch {
            _busyLabel.value = label
            try {
                block()
            } catch (t: Throwable) {
                _events.emit(UiEvent.Message(t.message ?: "Operation failed", isError = true))
            } finally {
                _busyLabel.value = null
            }
        }
    }

    companion object {
        fun factory(repository: PdflyRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return PdflyViewModel(repository) as T
                }
            }
    }
}

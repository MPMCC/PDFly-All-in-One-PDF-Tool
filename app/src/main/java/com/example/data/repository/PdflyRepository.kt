package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.example.data.local.AnnotationEntity
import com.example.data.local.BookmarkEntity
import com.example.data.local.DocumentEntity
import com.example.data.local.FormValueEntity
import com.example.data.local.PdflyDatabase
import com.example.data.local.PreferencesManager
import com.example.data.local.SignatureEntity
import com.example.data.local.UserPreferences
import com.example.data.model.AppThemeMode
import com.example.data.model.CompressionLevel
import com.example.data.model.ExportFormat
import com.example.data.model.PageManagerItem
import com.example.data.model.PdfFormField
import com.example.data.model.PdfSearchMatch
import com.example.data.model.ProPlan
import com.example.data.model.ReaderTheme
import com.example.data.model.ScannedPage
import com.example.data.model.SortOption
import com.example.data.model.StorageStats
import com.example.data.pdf.OcrAndScanEngine
import com.example.data.pdf.PdfEngine
import com.example.data.pdf.PdfExportEngine
import com.example.data.pdf.PdfRenderManager
import com.example.data.pdf.PdflyPaths
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class PdflyRepository(private val context: Context) {
    private val db = PdflyDatabase.getInstance(context)
    private val documentDao = db.documentDao()
    private val annotationDao = db.annotationDao()
    private val signatureDao = db.signatureDao()
    private val bookmarkDao = db.bookmarkDao()
    private val formValueDao = db.formValueDao()

    val prefs = PreferencesManager(context)
    val renderManager = PdfRenderManager(context)
    val pdfEngine = PdfEngine(context, renderManager)
    val exportEngine = PdfExportEngine(context, pdfEngine, renderManager)
    val scanEngine = OcrAndScanEngine(context, pdfEngine)

    val documentsFlow: Flow<List<DocumentEntity>> = documentDao.observeAll()
    val signaturesFlow: Flow<List<SignatureEntity>> = signatureDao.observeAll()
    val preferencesFlow: Flow<UserPreferences> = prefs.preferencesFlow

    fun observeDocument(id: Long): Flow<DocumentEntity?> = documentDao.observeById(id)
    fun observeAnnotations(docId: Long): Flow<List<AnnotationEntity>> = annotationDao.observeForDocument(docId)
    fun observeBookmarks(docId: Long): Flow<List<BookmarkEntity>> = bookmarkDao.observeForDocument(docId)

    suspend fun ensureInitialSamples() = withContext(Dispatchers.IO) {
        val currentPrefs = prefs.preferencesFlow.first()
        if (currentPrefs.seededInitialSamples) return@withContext
        if (documentDao.count() > 0) {
            prefs.markSamplesSeeded()
            return@withContext
        }
        val samples = listOf(
            "PDFly Welcome Guide" to pdfEngine.createSampleWelcomeGuide(),
            "Service Agreement Form" to pdfEngine.createSampleFormPdf(),
            "Q4 Expense Summary" to pdfEngine.createSampleReportPdf(),
        )
        samples.forEachIndexed { idx, (title, file) ->
            registerPdfFile(
                title = title,
                file = file,
                lastOpenedOffset = idx * 3_600_000L,
            )
        }
        prefs.markSamplesSeeded()
    }

    suspend fun registerPdfFile(
        title: String,
        file: File,
        folderTag: String = "General",
        lastOpenedOffset: Long = 0L,
    ): DocumentEntity = withContext(Dispatchers.IO) {
        val inspect = pdfEngine.inspectPdf(file)
        val thumbKey = "${file.nameWithoutExtension}_${System.currentTimeMillis()}"
        val thumb = if (inspect.isEncrypted) {
            renderManager.renderLockedPlaceholderThumb(thumbKey)
        } else {
            renderManager.generateThumbnail(file, thumbKey)
        }
        val now = System.currentTimeMillis() - lastOpenedOffset
        val entity = DocumentEntity(
            title = title.removeSuffix(".pdf"),
            filePath = file.absolutePath,
            thumbnailPath = thumb,
            pageCount = inspect.pageCount.coerceAtLeast(1),
            fileSizeBytes = file.length(),
            isLocked = inspect.isEncrypted,
            hasForms = inspect.hasForms,
            folderTag = folderTag,
            lastOpenedAt = now,
            createdAt = now,
        )
        val id = documentDao.insert(entity)
        entity.copy(id = id)
    }

    suspend fun importPdf(uri: Uri): DocumentEntity = withContext(Dispatchers.IO) {
        val (title, file) = pdfEngine.importFromUri(uri)
        registerPdfFile(title, file, folderTag = "Imported")
    }

    suspend fun createBlankPdf(title: String, pages: Int): DocumentEntity = withContext(Dispatchers.IO) {
        val file = pdfEngine.createBlankPdf(title, pages)
        registerPdfFile(title, file, folderTag = "Created")
    }

    suspend fun mergeDocuments(docs: List<DocumentEntity>, outputTitle: String): DocumentEntity = withContext(Dispatchers.IO) {
        val merged = pdfEngine.mergePdfs(docs.map { File(it.filePath) }, outputTitle)
        registerPdfFile(outputTitle, merged, folderTag = "Merged")
    }

    suspend fun splitDocument(doc: DocumentEntity, rangeText: String, outputTitle: String): DocumentEntity = withContext(Dispatchers.IO) {
        val indices = pdfEngine.parsePageRanges(rangeText, doc.pageCount)
        require(indices.isNotEmpty()) { "Enter a valid page range (e.g., 1-2, 3)." }
        val splitFile = pdfEngine.splitPdf(File(doc.filePath), indices, outputTitle)
        registerPdfFile(outputTitle, splitFile, folderTag = "Split")
    }

    suspend fun applyPageManagerChanges(doc: DocumentEntity, items: List<PageManagerItem>): DocumentEntity = withContext(Dispatchers.IO) {
        val file = File(doc.filePath)
        pdfEngine.applyPageOperations(file, items, file)
        val thumb = renderManager.generateThumbnail(file, "${doc.id}_edited_${System.currentTimeMillis()}")
        val updated = doc.copy(
            pageCount = items.size,
            fileSizeBytes = file.length(),
            thumbnailPath = thumb,
            lastOpenedAt = System.currentTimeMillis(),
        )
        documentDao.update(updated)
        updated
    }

    suspend fun extractSelectedPages(doc: DocumentEntity, indices: List<Int>, outputTitle: String): DocumentEntity = withContext(Dispatchers.IO) {
        val out = pdfEngine.splitPdf(File(doc.filePath), indices, outputTitle)
        registerPdfFile(outputTitle, out, folderTag = "Extracted")
    }

    suspend fun compressDocument(doc: DocumentEntity, level: CompressionLevel): Pair<DocumentEntity, Long> = withContext(Dispatchers.IO) {
        val (compressedFile, originalBytes) = pdfEngine.compressPdf(
            File(doc.filePath),
            level,
            "${doc.title} (${level.label} Compressed)",
        )
        val saved = registerPdfFile("${doc.title} (${level.label} Compressed)", compressedFile, folderTag = "Compressed")
        saved to originalBytes
    }

    suspend fun protectDocument(doc: DocumentEntity, password: String): DocumentEntity = withContext(Dispatchers.IO) {
        val file = File(doc.filePath)
        pdfEngine.encryptPdf(file, password, file)
        val thumb = renderManager.renderLockedPlaceholderThumb("${doc.id}_lock")
        val updated = doc.copy(
            isLocked = true,
            fileSizeBytes = file.length(),
            thumbnailPath = thumb,
            lastOpenedAt = System.currentTimeMillis(),
        )
        documentDao.update(updated)
        updated
    }

    suspend fun unlockDocument(doc: DocumentEntity, password: String): DocumentEntity = withContext(Dispatchers.IO) {
        val file = File(doc.filePath)
        pdfEngine.unlockPdf(file, password, file)
        val thumb = renderManager.generateThumbnail(file, "${doc.id}_unlock_${System.currentTimeMillis()}")
        val updated = doc.copy(
            isLocked = false,
            fileSizeBytes = file.length(),
            thumbnailPath = thumb,
            lastOpenedAt = System.currentTimeMillis(),
        )
        documentDao.update(updated)
        updated
    }

    suspend fun exportDocument(doc: DocumentEntity, format: ExportFormat): List<File> =
        exportEngine.exportPdf(File(doc.filePath), doc.title, format)

    suspend fun imagesToPdf(uris: List<Uri>, title: String): DocumentEntity = withContext(Dispatchers.IO) {
        val file = exportEngine.imagesToPdf(uris, title)
        registerPdfFile(title, file, folderTag = "Converted")
    }

    suspend fun saveScannedPdf(pages: List<ScannedPage>, title: String): DocumentEntity = withContext(Dispatchers.IO) {
        val file = scanEngine.buildSearchablePdf(pages, title)
        registerPdfFile(title, file, folderTag = "Scanned")
    }

    suspend fun saveAnnotationsToCopy(doc: DocumentEntity): DocumentEntity = withContext(Dispatchers.IO) {
        val anns = annotationDao.getForDocument(doc.id)
        val outFile = pdfEngine.burnAnnotationsIntoPdf(File(doc.filePath), anns, "${doc.title} (Annotated)")
        registerPdfFile("${doc.title} (Annotated)", outFile, folderTag = "Annotated")
    }

    suspend fun extractTextPages(doc: DocumentEntity): List<String> =
        pdfEngine.extractTextByPage(File(doc.filePath))

    suspend fun searchText(doc: DocumentEntity, query: String): List<PdfSearchMatch> =
        pdfEngine.searchInPdf(File(doc.filePath), query)

    suspend fun getFormFields(doc: DocumentEntity): List<PdfFormField> =
        pdfEngine.extractFormFields(File(doc.filePath))

    suspend fun saveFormFields(doc: DocumentEntity, values: Map<String, String>): Boolean = withContext(Dispatchers.IO) {
        val ok = pdfEngine.saveFormFields(File(doc.filePath), values)
        if (ok) {
            formValueDao.upsertAll(values.map { (k, v) ->
                FormValueEntity(documentId = doc.id, fieldName = k, value = v)
            })
            documentDao.update(doc.copy(fileSizeBytes = File(doc.filePath).length(), lastOpenedAt = System.currentTimeMillis()))
        }
        ok
    }

    suspend fun addAnnotation(annotation: AnnotationEntity): Long {
        val id = annotationDao.insert(annotation)
        documentDao.setHasAnnotations(annotation.documentId, true)
        return id
    }

    suspend fun deleteAnnotation(id: Long, documentId: Long) {
        annotationDao.deleteById(id)
        val left = annotationDao.countForDocument(documentId)
        documentDao.setHasAnnotations(documentId, left > 0)
    }

    suspend fun clearPageAnnotations(documentId: Long, pageIndex: Int) {
        annotationDao.clearPage(documentId, pageIndex)
        val left = annotationDao.countForDocument(documentId)
        documentDao.setHasAnnotations(documentId, left > 0)
    }

    suspend fun toggleBookmark(documentId: Long, pageIndex: Int, currentlyBookmarked: Boolean) {
        if (currentlyBookmarked) bookmarkDao.remove(documentId, pageIndex)
        else bookmarkDao.insert(BookmarkEntity(documentId = documentId, pageIndex = pageIndex, label = "Page ${pageIndex + 1}"))
    }

    suspend fun saveSignature(label: String, isInitials: Boolean, colorHex: Long, bitmap: Bitmap): SignatureEntity =
        withContext(Dispatchers.IO) {
            val outFile = File(PdflyPaths.signaturesDir(context), "sig_${System.currentTimeMillis()}.png")
            FileOutputStream(outFile).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            val entity = SignatureEntity(label = label, isInitials = isInitials, imagePath = outFile.absolutePath, colorHex = colorHex)
            val id = signatureDao.insert(entity)
            entity.copy(id = id)
        }

    suspend fun deleteSignature(sig: SignatureEntity) = withContext(Dispatchers.IO) {
        runCatching { File(sig.imagePath).delete() }
        signatureDao.delete(sig)
    }

    suspend fun toggleFavorite(doc: DocumentEntity) = documentDao.setFavorite(doc.id, !doc.isFavorite)
    suspend fun renameDocument(doc: DocumentEntity, newTitle: String) = documentDao.rename(doc.id, newTitle.trim())
    suspend fun updateLastRead(docId: Long, page: Int) = documentDao.updateLastRead(docId, page)

    suspend fun deleteDocument(doc: DocumentEntity) = withContext(Dispatchers.IO) {
        runCatching { File(doc.filePath).delete() }
        doc.thumbnailPath?.let { runCatching { File(it).delete() } }
        documentDao.delete(doc)
    }

    suspend fun getStorageStats(docCount: Int): StorageStats = withContext(Dispatchers.IO) {
        PdflyPaths.calculateStorage(context, docCount)
    }

    suspend fun clearThumbCache() = withContext(Dispatchers.IO) {
        PdflyPaths.thumbsDir(context).listFiles()?.forEach { it.delete() }
        PdflyPaths.exportsDir(context).listFiles()?.forEach { it.delete() }
    }

    suspend fun setAppTheme(mode: AppThemeMode) = prefs.setAppTheme(mode)
    suspend fun setReaderTheme(theme: ReaderTheme) = prefs.setReaderTheme(theme)
    suspend fun setReflowFontSize(sizeSp: Float) = prefs.setReflowFontSize(sizeSp)
    suspend fun setDefaultCompression(level: CompressionLevel) = prefs.setDefaultCompression(level)
    suspend fun setGridView(isGrid: Boolean) = prefs.setGridView(isGrid)
    suspend fun setSortOption(option: SortOption) = prefs.setSortOption(option)
    suspend fun setProPlan(plan: ProPlan) = prefs.setProPlan(plan)
    suspend fun recordUtilityUsage() = prefs.recordUtilityUsage()
    suspend fun resetDailyUtilityUsage() = prefs.resetDailyUtilityUsage()
}

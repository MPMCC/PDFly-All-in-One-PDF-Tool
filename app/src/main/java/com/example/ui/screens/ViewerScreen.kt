package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatStrikethrough
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.DynamicForm
import androidx.compose.material.icons.outlined.Highlight
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Rectangle
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ViewQuilt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.local.AnnotationEntity
import com.example.data.local.DocumentEntity
import com.example.data.model.AnnotationType
import com.example.data.model.PdfFormField
import com.example.data.model.PdfSearchMatch
import com.example.data.model.ReaderTheme
import com.example.ui.components.BookmarksSheet
import com.example.ui.components.FormFillerSheet
import com.example.ui.components.ReaderAppearanceSheet
import com.example.ui.components.SignaturePadSheet
import com.example.ui.components.SignaturePickerSheet
import com.example.ui.state.PdflyViewModel
import com.example.ui.theme.NewsreaderFont
import com.example.ui.theme.NightBackground
import com.example.ui.theme.NightInk
import com.example.ui.theme.SepiaBackground
import com.example.ui.theme.SepiaInk
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlin.math.roundToInt

@Composable
fun ViewerScreen(
    docId: Long,
    viewModel: PdflyViewModel,
    onBack: () -> Unit,
    onOpenPageManager: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val doc by viewModel.observeDocument(docId).collectAsState(initial = null)
    val annotations by viewModel.observeAnnotations(docId).collectAsState(initial = emptyList())
    val bookmarks by viewModel.observeBookmarks(docId).collectAsState(initial = emptyList())
    val signatures by viewModel.signatures.collectAsState()
    val prefs by viewModel.preferences.collectAsState()

    var isReflowMode by remember { mutableStateOf(false) }
    var reflowPages by remember { mutableStateOf<List<String>>(emptyList()) }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var searchMatches by remember { mutableStateOf<List<PdfSearchMatch>>(emptyList()) }
    var activeMatchIdx by remember { mutableIntStateOf(0) }

    var markupMode by remember { mutableStateOf(false) }
    var chromeVisible by remember { mutableStateOf(true) }
    var scrubberPage by remember { mutableFloatStateOf(0f) }
    var scrubbing by remember { mutableStateOf(false) }
    var activeTool by remember { mutableStateOf(AnnotationType.HIGHLIGHT) }
    val toolPalette = remember {
        listOf(0xFFFDE047L, 0xFFFF6B52L, 0xFF38BDF8L, 0xFF4ADE80L, 0xFFD91E41L, 0xFF1F1617L)
    }
    var activeColorHex by remember { mutableStateOf(0xFFFDE047L) }

    var showAppearanceSheet by remember { mutableStateOf(false) }
    var showFormSheet by remember { mutableStateOf(false) }
    var formFields by remember { mutableStateOf<List<PdfFormField>>(emptyList()) }
    var showSignaturePicker by remember { mutableStateOf(false) }
    var showSignatureCreator by remember { mutableStateOf(false) }
    var showBookmarksSheet by remember { mutableStateOf(false) }
    var moreMenuExpanded by remember { mutableStateOf(false) }

    var notePromptTarget by remember { mutableStateOf<Triple<Int, Float, Float>?>(null) }
    var notePromptText by remember { mutableStateOf("") }
    var viewingNote by remember { mutableStateOf<AnnotationEntity?>(null) }

    val listState = rememberLazyListState()
    val currentPageIndex by remember {
        derivedStateOf { listState.firstVisibleItemIndex }
    }
    val isCurrentBookmarked = remember(bookmarks, currentPageIndex) {
        bookmarks.any { it.pageIndex == currentPageIndex }
    }

    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    LaunchedEffect(doc?.id, isReflowMode) {
        val current = doc ?: return@LaunchedEffect
        if (isReflowMode && reflowPages.isEmpty() && !current.isLocked) {
            reflowPages = viewModel.loadReflowText(current)
        }
    }

    LaunchedEffect(doc?.id) {
        val current = doc ?: return@LaunchedEffect
        if (current.lastReadPage > 0 && current.lastReadPage < current.pageCount) {
            listState.scrollToItem(current.lastReadPage)
        }
    }

    LaunchedEffect(currentPageIndex, doc?.id) {
        val current = doc ?: return@LaunchedEffect
        if (!scrubbing) scrubberPage = currentPageIndex.toFloat()
        if (currentPageIndex in 0 until current.pageCount) {
            viewModel.updateLastRead(current.id, currentPageIndex)
        }
    }

    val (surfaceBg, inkColor, pageColorFilter) = remember(prefs.readerTheme) {
        when (prefs.readerTheme) {
            ReaderTheme.LIGHT -> Triple(Color(0xFFEBE4E0), Color(0xFF1F1617), null)
            ReaderTheme.SEPIA -> Triple(
                Color(0xFFE7DAC0),
                SepiaInk,
                ColorFilter.colorMatrix(
                    ColorMatrix(
                        floatArrayOf(
                            0.95f, 0f, 0f, 0f, 4f,
                            0f, 0.89f, 0f, 0f, 0f,
                            0f, 0f, 0.76f, 0f, -6f,
                            0f, 0f, 0f, 1f, 0f,
                        )
                    )
                ),
            )
            ReaderTheme.DARK -> Triple(
                Color(0xFF161314),
                Color(0xFFF3ECEB),
                ColorFilter.colorMatrix(
                    ColorMatrix(
                        floatArrayOf(
                            -0.88f, 0f, 0f, 0f, 232f,
                            0f, -0.88f, 0f, 0f, 228f,
                            0f, 0f, -0.86f, 0f, 230f,
                            0f, 0f, 0f, 1f, 0f,
                        )
                    )
                ),
            )
            ReaderTheme.NIGHT -> Triple(
                NightBackground,
                NightInk,
                ColorFilter.colorMatrix(
                    ColorMatrix(
                        floatArrayOf(
                            -0.82f, 0f, 0f, 0f, 214f,
                            0f, -0.74f, 0f, 0f, 184f,
                            0f, 0f, -0.60f, 0f, 142f,
                            0f, 0f, 0f, 1f, 0f,
                        )
                    )
                ),
            )
        }
    }

    val currentDoc = doc
    if (currentDoc == null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val showBars = chromeVisible || markupMode || searchOpen

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(surfaceBg),
    ) {
        // Main Content: PDF Pages OR Liquid Reflow Mode (fills full edge-to-edge canvas)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (!markupMode) {
                        Modifier.pointerInput(Unit) {
                            detectTapGestures(onTap = { chromeVisible = !chromeVisible })
                        }
                    } else Modifier
                )
                .then(
                    if (!markupMode && !isReflowMode) {
                        Modifier.pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val newScale = (zoomScale * zoom).coerceIn(1f, 3.5f)
                                zoomScale = newScale
                                panOffset = if (newScale > 1.05f) {
                                    Offset(
                                        (panOffset.x + pan.x).coerceIn(-600f * newScale, 600f * newScale),
                                        (panOffset.y + pan.y).coerceIn(-600f * newScale, 600f * newScale),
                                    )
                                } else Offset.Zero
                            }
                        }
                    } else Modifier
                ),
        ) {
            if (isReflowMode) {
                val reflowBg = when (prefs.readerTheme) {
                    ReaderTheme.LIGHT -> Color(0xFFFFFDF9)
                    ReaderTheme.SEPIA -> SepiaBackground
                    ReaderTheme.DARK -> Color(0xFF1D191A)
                    ReaderTheme.NIGHT -> NightBackground
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(reflowBg),
                    contentPadding = PaddingValues(
                        start = 22.dp,
                        end = 22.dp,
                        top = if (showBars) 126.dp else 44.dp,
                        bottom = if (showBars) 150.dp else 32.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    val pagesToShow = reflowPages.ifEmpty { listOf("Extracting text from document...") }
                    itemsIndexed(pagesToShow) { idx, text ->
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "PAGE ${idx + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = highlightMatches(
                                    text = text.ifBlank { "(No selectable text on this page — use Smart Scan OCR for scanned images.)" },
                                    query = searchQuery,
                                    highlightBg = Color(0xFFFDE047),
                                    highlightFg = Color(0xFF1F1617),
                                ),
                                fontFamily = NewsreaderFont,
                                fontSize = prefs.reflowFontSizeSp.sp,
                                lineHeight = (prefs.reflowFontSizeSp * 1.55f).sp,
                                color = inkColor,
                            )
                        }
                    }
                }
            } else {
                val pageMatchSet = remember(searchMatches) { searchMatches.map { it.pageIndex }.toSet() }
                LazyColumn(
                    state = listState,
                    userScrollEnabled = !markupMode,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = zoomScale
                            scaleY = zoomScale
                            translationX = panOffset.x
                            translationY = panOffset.y
                        },
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        end = 12.dp,
                        top = if (showBars) 126.dp else 36.dp,
                        bottom = if (showBars) 190.dp else 36.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    items(currentDoc.pageCount, key = { it }) { pageIndex ->
                        val pageAnnotations = annotations.filter { it.pageIndex == pageIndex }
                        PdfInteractivePage(
                            pdfFile = File(currentDoc.filePath),
                            pageIndex = pageIndex,
                            viewModel = viewModel,
                            colorFilter = pageColorFilter,
                            hasSearchMatch = pageIndex in pageMatchSet,
                            markupMode = markupMode,
                            activeTool = activeTool,
                            activeColorHex = activeColorHex,
                            annotations = pageAnnotations,
                            onAddAnnotation = { ann -> viewModel.addAnnotation(ann.copy(documentId = currentDoc.id, pageIndex = pageIndex)) },
                            onRequestTextNote = { type, nx, ny ->
                                activeTool = type
                                notePromptTarget = Triple(pageIndex, nx, ny)
                                notePromptText = ""
                            },
                            onTapNote = { viewingNote = it },
                        )
                    }
                }
            }
        }

        // Auto-hiding Top Toolbar + Quick Dark/Sepia/Reflow Toggles
        AnimatedVisibility(
            visible = showBars,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                tonalElevation = 4.dp,
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.statusBarsPadding()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("viewer_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentDoc.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Page ${currentPageIndex + 1} of ${currentDoc.pageCount}" +
                                if (isReflowMode) " · Reflow" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = { searchOpen = !searchOpen },
                        modifier = Modifier.testTag("viewer_search_button"),
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = "Search text")
                    }
                    IconButton(
                        onClick = {
                            viewModel.toggleBookmark(currentDoc.id, currentPageIndex, isCurrentBookmarked)
                        },
                    ) {
                        Icon(
                            imageVector = if (isCurrentBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = "Bookmark page",
                            tint = if (isCurrentBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Box {
                        IconButton(onClick = { moreMenuExpanded = true }) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "Viewer options")
                        }
                        DropdownMenu(expanded = moreMenuExpanded, onDismissRequest = { moreMenuExpanded = false }) {
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Outlined.ViewQuilt, null) },
                                text = { Text("Organize Pages") },
                                onClick = { moreMenuExpanded = false; onOpenPageManager(currentDoc.id) },
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Filled.Bookmark, null) },
                                text = { Text("View Bookmarks (${bookmarks.size})") },
                                onClick = { moreMenuExpanded = false; showBookmarksSheet = true },
                            )
                            if (annotations.isNotEmpty()) {
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Outlined.Save, null) },
                                    text = { Text("Burn Markups into PDF Copy") },
                                    onClick = { moreMenuExpanded = false; viewModel.burnAnnotationsCopy(currentDoc) },
                                )
                            }
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Outlined.Share, null) },
                                text = { Text("Share PDF") },
                                onClick = { moreMenuExpanded = false; viewModel.shareDocument(currentDoc) },
                            )
                        }
                    }
                }

                // Inline Full-Text Search Bar
                AnimatedVisibility(visible = searchOpen) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { q ->
                                searchQuery = q
                                scope.launch {
                                    searchMatches = viewModel.searchInDocument(currentDoc, q)
                                    activeMatchIdx = 0
                                    searchMatches.firstOrNull()?.let { match ->
                                        listState.animateScrollToItem(match.pageIndex)
                                    }
                                }
                            },
                            placeholder = { Text("Search inside PDF...") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("viewer_search_input"),
                        )
                        if (searchMatches.isNotEmpty()) {
                            Text(
                                text = "${activeMatchIdx + 1}/${searchMatches.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            IconButton(onClick = {
                                activeMatchIdx = (activeMatchIdx - 1 + searchMatches.size) % searchMatches.size
                                scope.launch { listState.animateScrollToItem(searchMatches[activeMatchIdx].pageIndex) }
                            }) {
                                Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Previous match")
                            }
                            IconButton(onClick = {
                                activeMatchIdx = (activeMatchIdx + 1) % searchMatches.size
                                scope.launch { listState.animateScrollToItem(searchMatches[activeMatchIdx].pageIndex) }
                            }) {
                                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Next match")
                            }
                        }
                        IconButton(onClick = { searchOpen = false; searchQuery = ""; searchMatches = emptyList() }) {
                            Icon(Icons.Filled.Close, contentDescription = "Close search")
                        }
                    }
                }
                // Quick one-tap toggle bar for Paper / Sepia / Dark / Reflow
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    QuickModePill("Paper", !isReflowMode && prefs.readerTheme == ReaderTheme.LIGHT) {
                        isReflowMode = false; viewModel.setReaderTheme(ReaderTheme.LIGHT)
                    }
                    QuickModePill("Sepia", !isReflowMode && prefs.readerTheme == ReaderTheme.SEPIA) {
                        isReflowMode = false; viewModel.setReaderTheme(ReaderTheme.SEPIA)
                    }
                    QuickModePill("Dark", !isReflowMode && prefs.readerTheme == ReaderTheme.DARK) {
                        isReflowMode = false; viewModel.setReaderTheme(ReaderTheme.DARK)
                    }
                    QuickModePill("Night", !isReflowMode && prefs.readerTheme == ReaderTheme.NIGHT) {
                        isReflowMode = false; viewModel.setReaderTheme(ReaderTheme.NIGHT)
                    }
                    QuickModePill("Reflow", isReflowMode) {
                        isReflowMode = !isReflowMode
                    }
                }
            }
        }
        }

        // Bottom Container: Floating Annotation Pill Toolbar + Scrubber + Dock
        AnimatedVisibility(
            visible = showBars,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Floating Annotation Toolbar (elevated rounded pill)
                AnimatedVisibility(
                    visible = markupMode && !isReflowMode,
                    enter = fadeIn() + slideInVertically(initialOffsetY = { it / 2 }),
                    exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 2 }),
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(24.dp),
                        tonalElevation = 8.dp,
                        shadowElevation = 10.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("floating_annotation_toolbar"),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                MarkupToolChip(Icons.Outlined.Highlight, "Highlight", activeTool == AnnotationType.HIGHLIGHT) {
                                    activeTool = AnnotationType.HIGHLIGHT; activeColorHex = 0xFFFDE047L
                                }
                                MarkupToolChip(Icons.Filled.FormatUnderlined, "Underline", activeTool == AnnotationType.UNDERLINE) {
                                    activeTool = AnnotationType.UNDERLINE; activeColorHex = 0xFFD91E41L
                                }
                                val proSuffix = if (prefs.isPro) "" else " · PRO"
                                MarkupToolChip(Icons.Filled.FormatStrikethrough, "Strike$proSuffix", activeTool == AnnotationType.STRIKETHROUGH) {
                                    if (prefs.isPro) {
                                        activeTool = AnnotationType.STRIKETHROUGH; activeColorHex = 0xFFD91E41L
                                    } else viewModel.openPaywall("Strikethrough markup is a PDFly Pro tool.")
                                }
                                MarkupToolChip(Icons.Filled.Edit, "Pen$proSuffix", activeTool == AnnotationType.FREEHAND) {
                                    if (prefs.isPro) {
                                        activeTool = AnnotationType.FREEHAND; activeColorHex = 0xFF1F1617L
                                    } else viewModel.openPaywall("Freehand stylus & finger drawing is a PDFly Pro tool.")
                                }
                                MarkupToolChip(Icons.Outlined.Rectangle, "Box$proSuffix", activeTool == AnnotationType.SHAPE_RECT) {
                                    if (prefs.isPro) {
                                        activeTool = AnnotationType.SHAPE_RECT; activeColorHex = 0xFFD91E41L
                                    } else viewModel.openPaywall("Shapes & geometry markups are PDFly Pro tools.")
                                }
                                MarkupToolChip(Icons.Outlined.Circle, "Circle$proSuffix", activeTool == AnnotationType.SHAPE_CIRCLE) {
                                    if (prefs.isPro) {
                                        activeTool = AnnotationType.SHAPE_CIRCLE; activeColorHex = 0xFF38BDF8L
                                    } else viewModel.openPaywall("Shapes & geometry markups are PDFly Pro tools.")
                                }
                                MarkupToolChip(Icons.Filled.StickyNote2, "Note$proSuffix", activeTool == AnnotationType.NOTE) {
                                    if (prefs.isPro) activeTool = AnnotationType.NOTE
                                    else viewModel.openPaywall("Sticky notes are included in PDFly Pro.")
                                }
                                MarkupToolChip(Icons.Filled.TextFields, "Callout$proSuffix", activeTool == AnnotationType.CALLOUT) {
                                    if (prefs.isPro) activeTool = AnnotationType.CALLOUT
                                    else viewModel.openPaywall("Text callouts are included in PDFly Pro.")
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                toolPalette.forEach { hex ->
                                    val selected = activeColorHex == hex
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(Color(hex))
                                            .border(
                                                width = if (selected) 3.dp else 1.dp,
                                                color = if (selected) MaterialTheme.colorScheme.primary else Color.LightGray,
                                                shape = CircleShape,
                                            )
                                            .clickable { activeColorHex = hex },
                                    )
                                }
                                Spacer(Modifier.weight(1f))
                                IconButton(onClick = { viewModel.clearPageAnnotations(currentDoc.id, currentPageIndex) }) {
                                    Icon(Icons.Outlined.DeleteSweep, contentDescription = "Clear page markups", tint = MaterialTheme.colorScheme.error)
                                }
                                IconButton(onClick = { markupMode = false }) {
                                    Icon(Icons.Filled.Check, contentDescription = "Done annotating", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }

                // Bottom Page Scrubber + Action Dock
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    tonalElevation = 4.dp,
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.navigationBarsPadding()) {
                        if (currentDoc.pageCount > 1) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = "${(scrubberPage.roundToInt() + 1).coerceIn(1, currentDoc.pageCount)} / ${currentDoc.pageCount}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.width(44.dp),
                                )
                                Slider(
                                    value = scrubberPage.coerceIn(0f, (currentDoc.pageCount - 1).toFloat()),
                                    onValueChange = {
                                        scrubbing = true
                                        scrubberPage = it
                                    },
                                    onValueChangeFinished = {
                                        val target = scrubberPage.roundToInt().coerceIn(0, currentDoc.pageCount - 1)
                                        scrubbing = false
                                        scope.launch { listState.scrollToItem(target) }
                                    },
                                    valueRange = 0f..(currentDoc.pageCount - 1).toFloat(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("viewer_page_scrubber"),
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                ViewerDockButton(
                    icon = Icons.Outlined.Palette,
                    label = "Theme",
                    active = isReflowMode,
                    onClick = { showAppearanceSheet = true },
                    testTag = "viewer_theme_button",
                )
                ViewerDockButton(
                    icon = Icons.Filled.Edit,
                    label = "Markup",
                    active = markupMode,
                    onClick = {
                        isReflowMode = false
                        markupMode = !markupMode
                    },
                    testTag = "viewer_markup_button",
                )
                ViewerDockButton(
                    icon = Icons.Outlined.DynamicForm,
                    label = "Forms",
                    active = false,
                    onClick = {
                        scope.launch {
                            formFields = viewModel.loadFormFields(currentDoc)
                            showFormSheet = true
                        }
                    },
                    testTag = "viewer_forms_button",
                )
                ViewerDockButton(
                    icon = Icons.Outlined.Draw,
                    label = "Sign",
                    active = false,
                    onClick = { showSignaturePicker = true },
                    testTag = "viewer_sign_button",
                )
                ViewerDockButton(
                    icon = Icons.Outlined.ViewQuilt,
                    label = "Pages",
                    active = false,
                    onClick = { onOpenPageManager(currentDoc.id) },
                    testTag = "viewer_pages_button",
                )
                        }
                    }
                }
            }
        }
    }

    // Dialogs & Sheets
    if (showAppearanceSheet) {
        ReaderAppearanceSheet(
            currentTheme = prefs.readerTheme,
            reflowFontSizeSp = prefs.reflowFontSizeSp,
            isReflowMode = isReflowMode,
            onSelectTheme = viewModel::setReaderTheme,
            onFontSizeChange = viewModel::setReflowFontSize,
            onToggleReflow = { isReflowMode = !isReflowMode },
            onDismiss = { showAppearanceSheet = false },
        )
    }

    if (showFormSheet) {
        FormFillerSheet(
            fields = formFields,
            onDismiss = { showFormSheet = false },
            onSave = { values -> viewModel.saveFormFields(currentDoc, values) },
        )
    }

    if (showSignaturePicker) {
        SignaturePickerSheet(
            signatures = signatures,
            onPick = { sig ->
                val rect = JSONObject()
                    .put("left", 0.16)
                    .put("top", 0.72)
                    .put("right", 0.56)
                    .put("bottom", 0.84)
                viewModel.addAnnotation(
                    AnnotationEntity(
                        documentId = currentDoc.id,
                        pageIndex = currentPageIndex,
                        type = AnnotationType.SIGNATURE.name,
                        colorHex = sig.colorHex,
                        rectJson = rect.toString(),
                        imagePath = sig.imagePath,
                        text = sig.label,
                    )
                )
            },
            onCreateNew = {
                showSignaturePicker = false
                showSignatureCreator = true
            },
            onDismiss = { showSignaturePicker = false },
        )
    }

    if (showSignatureCreator) {
        SignaturePadSheet(
            onDismiss = { showSignatureCreator = false },
            onSave = { label, isInitials, colorHex, bmp ->
                viewModel.saveSignature(label, isInitials, colorHex, bmp)
            },
        )
    }

    if (showBookmarksSheet) {
        BookmarksSheet(
            bookmarks = bookmarks,
            onJumpToPage = { p -> scope.launch { listState.animateScrollToItem(p) } },
            onDismiss = { showBookmarksSheet = false },
        )
    }

    notePromptTarget?.let { (pIdx, nx, ny) ->
        AlertDialog(
            onDismissRequest = { notePromptTarget = null },
            title = { Text(if (activeTool == AnnotationType.NOTE) "Add Sticky Note" else "Add Text Callout") },
            text = {
                OutlinedTextField(
                    value = notePromptText,
                    onValueChange = { notePromptText = it },
                    label = { Text("Enter text") },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val rect = JSONObject()
                            .put("left", nx.toDouble())
                            .put("top", ny.toDouble())
                            .put("right", (nx + 0.35f).coerceAtMost(0.95f).toDouble())
                            .put("bottom", (ny + 0.1f).coerceAtMost(0.95f).toDouble())
                        viewModel.addAnnotation(
                            AnnotationEntity(
                                documentId = currentDoc.id,
                                pageIndex = pIdx,
                                type = activeTool.name,
                                colorHex = activeColorHex,
                                rectJson = rect.toString(),
                                text = notePromptText.trim(),
                            )
                        )
                        notePromptTarget = null
                    },
                    enabled = notePromptText.isNotBlank(),
                ) { Text("Place") }
            },
            dismissButton = { TextButton(onClick = { notePromptTarget = null }) { Text("Cancel") } },
        )
    }

    viewingNote?.let { note ->
        AlertDialog(
            onDismissRequest = { viewingNote = null },
            title = { Text(if (note.type == AnnotationType.NOTE.name) "Sticky Note" else "Annotation") },
            text = { Text(note.text.ifBlank { note.type }, style = MaterialTheme.typography.bodyLarge) },
            confirmButton = {
                TextButton(onClick = { viewingNote = null }) { Text("Close") }
            },
            dismissButton = {
                TextButton(onClick = {
                    viewModel.deleteAnnotation(note.id, currentDoc.id)
                    viewingNote = null
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
        )
    }
}

@Composable
private fun PdfInteractivePage(
    pdfFile: File,
    pageIndex: Int,
    viewModel: PdflyViewModel,
    colorFilter: ColorFilter?,
    hasSearchMatch: Boolean,
    markupMode: Boolean,
    activeTool: AnnotationType,
    activeColorHex: Long,
    annotations: List<AnnotationEntity>,
    onAddAnnotation: (AnnotationEntity) -> Unit,
    onRequestTextNote: (AnnotationType, Float, Float) -> Unit,
    onTapNote: (AnnotationEntity) -> Unit,
) {
    var bitmap by remember(pdfFile.absolutePath, pdfFile.lastModified(), pageIndex) { mutableStateOf<Bitmap?>(null) }
    var pageBoxSize by remember { mutableStateOf(IntSize(1, 1)) }
    val draftPoints = remember { mutableStateListOf<Offset>() }

    LaunchedEffect(pdfFile.absolutePath, pdfFile.lastModified(), pageIndex) {
        bitmap = viewModel.repository.renderManager.renderPage(pdfFile, pageIndex, 1080)
    }

    val aspect = remember(bitmap) {
        val b = bitmap
        if (b != null && b.height > 0) b.width.toFloat() / b.height.toFloat() else 0.707f
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (hasSearchMatch) 2.5.dp else 0.5.dp,
                color = if (hasSearchMatch) Color(0xFFF59E0B) else Color.Black.copy(alpha = 0.08f),
                shape = RoundedCornerShape(10.dp),
            ),
        shape = RoundedCornerShape(10.dp),
        color = Color.White,
        shadowElevation = 3.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(aspect)
                .onSizeChanged { pageBoxSize = it }
                .then(
                    if (markupMode) {
                        Modifier
                            .pointerInput(activeTool, activeColorHex, pageBoxSize) {
                                if (activeTool == AnnotationType.NOTE || activeTool == AnnotationType.CALLOUT) {
                                    detectTapGestures { offset ->
                                        val nx = (offset.x / pageBoxSize.width.coerceAtLeast(1)).coerceIn(0.05f, 0.85f)
                                        val ny = (offset.y / pageBoxSize.height.coerceAtLeast(1)).coerceIn(0.05f, 0.9f)
                                        onRequestTextNote(activeTool, nx, ny)
                                    }
                                } else {
                                    detectDragGestures(
                                        onDragStart = { offset ->
                                            draftPoints.clear()
                                            draftPoints.add(offset)
                                        },
                                        onDrag = { change, _ ->
                                            change.consume()
                                            draftPoints.add(change.position)
                                        },
                                        onDragEnd = {
                                            if (draftPoints.size >= 2) {
                                                val w = pageBoxSize.width.coerceAtLeast(1).toFloat()
                                                val h = pageBoxSize.height.coerceAtLeast(1).toFloat()
                                                when (activeTool) {
                                                    AnnotationType.SHAPE_RECT, AnnotationType.SHAPE_CIRCLE -> {
                                                        val p1 = draftPoints.first()
                                                        val p2 = draftPoints.last()
                                                        val rect = JSONObject()
                                                            .put("left", (minOf(p1.x, p2.x) / w).toDouble())
                                                            .put("top", (minOf(p1.y, p2.y) / h).toDouble())
                                                            .put("right", (maxOf(p1.x, p2.x) / w).toDouble())
                                                            .put("bottom", (maxOf(p1.y, p2.y) / h).toDouble())
                                                        onAddAnnotation(
                                                            AnnotationEntity(
                                                                documentId = 0,
                                                                pageIndex = pageIndex,
                                                                type = activeTool.name,
                                                                colorHex = activeColorHex,
                                                                strokeWidth = 3.5f,
                                                                rectJson = rect.toString(),
                                                            )
                                                        )
                                                    }
                                                    else -> {
                                                        val arr = JSONArray()
                                                        val finalPts = if (activeTool == AnnotationType.UNDERLINE || activeTool == AnnotationType.STRIKETHROUGH) {
                                                            val y = draftPoints.first().y
                                                            listOf(Offset(draftPoints.first().x, y), Offset(draftPoints.last().x, y))
                                                        } else draftPoints.toList()
                                                        finalPts.forEach { p ->
                                                            arr.put(JSONObject().put("x", (p.x / w).toDouble()).put("y", (p.y / h).toDouble()))
                                                        }
                                                        onAddAnnotation(
                                                            AnnotationEntity(
                                                                documentId = 0,
                                                                pageIndex = pageIndex,
                                                                type = activeTool.name,
                                                                colorHex = activeColorHex,
                                                                strokeWidth = if (activeTool == AnnotationType.HIGHLIGHT) 18f else 4f,
                                                                pointsJson = arr.toString(),
                                                            )
                                                        )
                                                    }
                                                }
                                            }
                                            draftPoints.clear()
                                        },
                                        onDragCancel = { draftPoints.clear() },
                                    )
                                }
                            }
                    } else Modifier
                ),
        ) {
            val bmp = bitmap
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "PDF page ${pageIndex + 1}",
                    contentScale = ContentScale.FillBounds,
                    colorFilter = colorFilter,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                CircularProgressIndicator(
                    modifier = Modifier
                        .size(28.dp)
                        .align(Alignment.Center),
                    strokeWidth = 2.5.dp,
                )
            }

            // Saved + Draft vector annotations layer
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cw = size.width
                val ch = size.height
                annotations.forEach { ann ->
                    val type = runCatching { AnnotationType.valueOf(ann.type) }.getOrNull() ?: return@forEach
                    val color = Color(ann.colorHex)
                    when (type) {
                        AnnotationType.FREEHAND, AnnotationType.HIGHLIGHT,
                        AnnotationType.UNDERLINE, AnnotationType.STRIKETHROUGH -> {
                            val arr = runCatching { JSONArray(ann.pointsJson) }.getOrNull() ?: return@forEach
                            if (arr.length() < 2) return@forEach
                            val path = Path()
                            val p0 = arr.getJSONObject(0)
                            path.moveTo(p0.getDouble("x").toFloat() * cw, p0.getDouble("y").toFloat() * ch)
                            for (i in 1 until arr.length()) {
                                val p = arr.getJSONObject(i)
                                path.lineTo(p.getDouble("x").toFloat() * cw, p.getDouble("y").toFloat() * ch)
                            }
                            drawPath(
                                path = path,
                                color = if (type == AnnotationType.HIGHLIGHT) color.copy(alpha = 0.36f) else color,
                                style = Stroke(
                                    width = if (type == AnnotationType.HIGHLIGHT) 36f else ann.strokeWidth * 2f,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round,
                                ),
                            )
                        }
                        AnnotationType.SHAPE_RECT -> {
                            val r = runCatching { JSONObject(ann.rectJson) }.getOrNull() ?: return@forEach
                            val left = r.optDouble("left", 0.1).toFloat() * cw
                            val top = r.optDouble("top", 0.1).toFloat() * ch
                            val right = r.optDouble("right", 0.3).toFloat() * cw
                            val bottom = r.optDouble("bottom", 0.3).toFloat() * ch
                            drawRect(
                                color = color,
                                topLeft = Offset(left, top),
                                size = Size(right - left, bottom - top),
                                style = Stroke(width = 6f),
                            )
                        }
                        AnnotationType.SHAPE_CIRCLE -> {
                            val r = runCatching { JSONObject(ann.rectJson) }.getOrNull() ?: return@forEach
                            val left = r.optDouble("left", 0.1).toFloat() * cw
                            val top = r.optDouble("top", 0.1).toFloat() * ch
                            val right = r.optDouble("right", 0.3).toFloat() * cw
                            val bottom = r.optDouble("bottom", 0.3).toFloat() * ch
                            drawOval(
                                color = color,
                                topLeft = Offset(left, top),
                                size = Size(right - left, bottom - top),
                                style = Stroke(width = 6f),
                            )
                        }
                        else -> Unit
                    }
                }
                if (draftPoints.size >= 2) {
                    val path = Path().apply {
                        moveTo(draftPoints.first().x, draftPoints.first().y)
                        draftPoints.drop(1).forEach { lineTo(it.x, it.y) }
                    }
                    val draftColor = Color(activeColorHex)
                    drawPath(
                        path = path,
                        color = if (activeTool == AnnotationType.HIGHLIGHT) draftColor.copy(alpha = 0.35f) else draftColor,
                        style = Stroke(
                            width = if (activeTool == AnnotationType.HIGHLIGHT) 36f else 7f,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        ),
                    )
                }
            }

            // Sticky Notes, Callouts, and Placed Signatures
            annotations.forEach { ann ->
                val type = runCatching { AnnotationType.valueOf(ann.type) }.getOrNull() ?: return@forEach
                val r = runCatching { JSONObject(ann.rectJson) }.getOrNull() ?: return@forEach
                val x = (r.optDouble("left", 0.15).toFloat() * pageBoxSize.width).roundToInt()
                val y = (r.optDouble("top", 0.15).toFloat() * pageBoxSize.height).roundToInt()
                when (type) {
                    AnnotationType.NOTE -> {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFFDE047),
                            shadowElevation = 3.dp,
                            modifier = Modifier
                                .offset { IntOffset(x, y) }
                                .clickable { onTapNote(ann) },
                        ) {
                            Icon(
                                imageVector = Icons.Filled.StickyNote2,
                                contentDescription = "Sticky note",
                                tint = Color(0xFF422006),
                                modifier = Modifier.padding(6.dp).size(18.dp),
                            )
                        }
                    }
                    AnnotationType.CALLOUT -> {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color.White.copy(alpha = 0.92f),
                            modifier = Modifier
                                .offset { IntOffset(x, y) }
                                .border(1.dp, Color(ann.colorHex), RoundedCornerShape(6.dp))
                                .clickable { onTapNote(ann) },
                        ) {
                            Text(
                                text = ann.text,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(ann.colorHex),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                    AnnotationType.SIGNATURE -> {
                        val path = ann.imagePath ?: return@forEach
                        val widthDp = ((r.optDouble("right", 0.56) - r.optDouble("left", 0.16)).toFloat() * 340f).coerceAtLeast(100f).dp
                        AsyncImage(
                            model = File(path),
                            contentDescription = "Placed signature",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .offset { IntOffset(x, y) }
                                .width(widthDp)
                                .height(48.dp)
                                .clickable { onTapNote(ann) },
                        )
                    }
                    else -> Unit
                }
            }

            // Page number pill
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp),
                shape = RoundedCornerShape(6.dp),
                color = if (hasSearchMatch) Color(0xFFF59E0B) else Color.Black.copy(alpha = 0.5f),
            ) {
                Text(
                    text = if (hasSearchMatch) "Match · ${pageIndex + 1}" else "${pageIndex + 1}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun MarkupToolChip(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun QuickModePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("viewer_mode_${label.lowercase()}"),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun ViewerDockButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun highlightMatches(
    text: String,
    query: String,
    highlightBg: Color,
    highlightFg: Color,
) = buildAnnotatedString {
    val q = query.trim()
    if (q.isEmpty()) {
        append(text)
        return@buildAnnotatedString
    }
    val lower = text.lowercase()
    val qLower = q.lowercase()
    var cursor = 0
    while (cursor < text.length) {
        val found = lower.indexOf(qLower, cursor)
        if (found < 0) {
            append(text.substring(cursor))
            break
        }
        if (found > cursor) append(text.substring(cursor, found))
        withStyle(SpanStyle(background = highlightBg, color = highlightFg, fontWeight = FontWeight.Bold)) {
            append(text.substring(found, found + q.length))
        }
        cursor = found + q.length
    }
}

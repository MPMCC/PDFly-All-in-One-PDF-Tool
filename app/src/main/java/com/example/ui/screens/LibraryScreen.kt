package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.outlined.CallMerge
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.LibraryFilter
import com.example.data.model.SortOption
import com.example.data.pdf.FileShareHelper
import com.example.ui.components.DocumentCardActions
import com.example.ui.components.DocumentGridCard
import com.example.ui.components.DocumentListRow
import com.example.ui.components.PdflyBrandMark
import com.example.ui.components.ProBadgePill
import com.example.ui.components.SectionHeader
import com.example.ui.state.LibraryUiState
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.ToolBlue
import com.example.ui.theme.ToolEmerald
import com.example.ui.theme.ToolViolet

@Composable
fun LibraryScreen(
    state: LibraryUiState,
    cardActions: DocumentCardActions,
    onSearchChange: (String) -> Unit,
    onFilterChange: (LibraryFilter) -> Unit,
    onToggleViewMode: () -> Unit,
    onSortChange: (SortOption) -> Unit,
    onImportPdf: () -> Unit,
    onScanDoc: () -> Unit,
    onMergePdfs: () -> Unit,
    onConvert: () -> Unit,
    onSign: () -> Unit,
    onImagesToPdf: () -> Unit,
    onCreateBlankPdf: () -> Unit,
    onOpenPaywall: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var fabMenuExpanded by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val gridColumns = when {
                maxWidth >= 900.dp -> 4
                maxWidth >= 600.dp -> 3
                else -> 2
            }

            if (state.preferences.isGridView) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(gridColumns),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(span = { GridItemSpan(gridColumns) }) {
                        LibraryHeaderContent(
                            state = state,
                            sortMenuExpanded = sortMenuExpanded,
                            onSortMenuToggle = { sortMenuExpanded = it },
                            onSearchChange = onSearchChange,
                            onFilterChange = onFilterChange,
                            onToggleViewMode = onToggleViewMode,
                            onSortChange = onSortChange,
                            onImportPdf = onImportPdf,
                            onScanDoc = onScanDoc,
                            onMergePdfs = onMergePdfs,
                            onConvert = onConvert,
                            onSign = onSign,
                            onImagesToPdf = onImagesToPdf,
                            onOpenPaywall = onOpenPaywall,
                        )
                    }
                    if (state.filteredDocuments.isEmpty()) {
                        item(span = { GridItemSpan(gridColumns) }) {
                            EmptyLibraryState(
                                hasFilter = state.searchQuery.isNotBlank() || state.activeFilter != LibraryFilter.ALL,
                                onImportPdf = onImportPdf,
                                onScanDoc = onScanDoc,
                            )
                        }
                    } else {
                        items(state.filteredDocuments, key = { it.id }) { doc ->
                            DocumentGridCard(doc = doc, actions = cardActions)
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        LibraryHeaderContent(
                            state = state,
                            sortMenuExpanded = sortMenuExpanded,
                            onSortMenuToggle = { sortMenuExpanded = it },
                            onSearchChange = onSearchChange,
                            onFilterChange = onFilterChange,
                            onToggleViewMode = onToggleViewMode,
                            onSortChange = onSortChange,
                            onImportPdf = onImportPdf,
                            onScanDoc = onScanDoc,
                            onMergePdfs = onMergePdfs,
                            onConvert = onConvert,
                            onSign = onSign,
                            onImagesToPdf = onImagesToPdf,
                            onOpenPaywall = onOpenPaywall,
                        )
                    }
                    if (state.filteredDocuments.isEmpty()) {
                        item {
                            EmptyLibraryState(
                                hasFilter = state.searchQuery.isNotBlank() || state.activeFilter != LibraryFilter.ALL,
                                onImportPdf = onImportPdf,
                                onScanDoc = onScanDoc,
                            )
                        }
                    } else {
                        items(state.filteredDocuments, key = { it.id }) { doc ->
                            DocumentListRow(doc = doc, actions = cardActions)
                        }
                    }
                }
            }
        }

        // Expandable FAB menu
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 18.dp),
            horizontalAlignment = Alignment.End,
        ) {
            Box {
                FloatingActionButton(
                    onClick = { fabMenuExpanded = true },
                    shape = RoundedCornerShape(18.dp),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("library_fab"),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.cd_add_document))
                }
                DropdownMenu(
                    expanded = fabMenuExpanded,
                    onDismissRequest = { fabMenuExpanded = false },
                ) {
                    DropdownMenuItem(
                        leadingIcon = { Icon(Icons.Outlined.UploadFile, contentDescription = null) },
                        text = { Text("Import PDF (Device / Drive)") },
                        onClick = { fabMenuExpanded = false; onImportPdf() },
                    )
                    DropdownMenuItem(
                        leadingIcon = { Icon(Icons.Outlined.DocumentScanner, contentDescription = null) },
                        text = { Text("Scan Document (OCR)") },
                        onClick = { fabMenuExpanded = false; onScanDoc() },
                    )
                    DropdownMenuItem(
                        leadingIcon = { Icon(Icons.Outlined.Image, contentDescription = null) },
                        text = { Text("Photos to PDF") },
                        onClick = { fabMenuExpanded = false; onImagesToPdf() },
                    )
                    DropdownMenuItem(
                        leadingIcon = { Icon(Icons.Outlined.NoteAdd, contentDescription = null) },
                        text = { Text("New Blank PDF") },
                        onClick = { fabMenuExpanded = false; onCreateBlankPdf() },
                    )
                }
            }
        }
    }
}

@Composable
private fun LibraryHeaderContent(
    state: LibraryUiState,
    sortMenuExpanded: Boolean,
    onSortMenuToggle: (Boolean) -> Unit,
    onSearchChange: (String) -> Unit,
    onFilterChange: (LibraryFilter) -> Unit,
    onToggleViewMode: () -> Unit,
    onSortChange: (SortOption) -> Unit,
    onImportPdf: () -> Unit,
    onScanDoc: () -> Unit,
    onMergePdfs: () -> Unit,
    onConvert: () -> Unit,
    onSign: () -> Unit,
    onImagesToPdf: () -> Unit,
    onOpenPaywall: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Brand top row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PdflyBrandMark(size = 40.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "PDFly",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "${state.documents.size} docs · ${FileShareHelper.formatBytes(state.storageStats.pdfBytes)} local",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            ProBadgePill(
                isPro = state.preferences.isPro,
                remainingTasks = state.preferences.remainingDailyUtilities(),
                onClick = onOpenPaywall,
            )
            Spacer(Modifier.width(4.dp))
            Box {
                IconButton(onClick = { onSortMenuToggle(true) }) {
                    Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = "Sort documents")
                }
                DropdownMenu(
                    expanded = sortMenuExpanded,
                    onDismissRequest = { onSortMenuToggle(false) },
                ) {
                    SortOption.entries.forEach { option ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    option.label,
                                    fontWeight = if (state.preferences.sortOption == option) FontWeight.Bold else FontWeight.Normal,
                                )
                            },
                            onClick = { onSortMenuToggle(false); onSortChange(option) },
                        )
                    }
                }
            }
            IconButton(
                onClick = onToggleViewMode,
                modifier = Modifier.testTag("toggle_view_mode_button"),
            ) {
                Icon(
                    imageVector = if (state.preferences.isGridView) Icons.Outlined.ViewAgenda else Icons.Outlined.GridView,
                    contentDescription = stringResource(R.string.cd_view_mode),
                )
            }
        }

        // Search input
        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("Search PDFs, forms, or folders...") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = stringResource(R.string.cd_search)) },
            trailingIcon = {
                if (state.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("library_search_input"),
        )

        // Quick action horizontal carousel: Scan, Merge, Convert, Sign (+ Import)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            QuickActionTile(
                icon = Icons.Outlined.DocumentScanner,
                label = "Scan",
                accent = CrimsonPrimary,
                onClick = onScanDoc,
                testTag = "quick_scan_button",
            )
            QuickActionTile(
                icon = Icons.AutoMirrored.Outlined.CallMerge,
                label = "Merge",
                accent = ToolBlue,
                onClick = onMergePdfs,
                testTag = "quick_merge_button",
            )
            QuickActionTile(
                icon = Icons.Outlined.SwapHoriz,
                label = "Convert",
                accent = ToolEmerald,
                onClick = onConvert,
                testTag = "quick_convert_button",
            )
            QuickActionTile(
                icon = Icons.Outlined.Draw,
                label = "Sign",
                accent = ToolViolet,
                onClick = onSign,
                testTag = "quick_sign_button",
            )
            QuickActionTile(
                icon = Icons.Outlined.UploadFile,
                label = "Import",
                accent = CoralAccent,
                onClick = onImportPdf,
                testTag = "quick_import_button",
            )
            QuickActionTile(
                icon = Icons.Outlined.Image,
                label = "Img → PDF",
                accent = ToolEmerald,
                onClick = onImagesToPdf,
                testTag = "quick_img_to_pdf_button",
            )
        }

        // Filter chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            LibraryFilter.entries.forEach { filter ->
                val selected = state.activeFilter == filter
                FilterChip(
                    selected = selected,
                    onClick = { onFilterChange(filter) },
                    label = { Text(filter.label) },
                    shape = CircleShape,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                    modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}"),
                )
            }
        }

        SectionHeader(
            title = if (state.activeFilter == LibraryFilter.ALL) "Recent Documents" else state.activeFilter.label,
            subtitle = "${state.filteredDocuments.size} shown · Sorted by ${state.preferences.sortOption.label}",
        )
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(19.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun EmptyLibraryState(
    hasFilter: Boolean,
    onImportPdf: () -> Unit,
    onScanDoc: () -> Unit,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_library)
    } else null

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 28.dp, horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AsyncImage(
            model = R.drawable.img_empty_library,
            contentDescription = "Folded paper sheets becoming an origami plane",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth(0.75f)
                .aspectRatio(4f / 3f)
                .clip(RoundedCornerShape(20.dp)),
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = if (hasFilter) "No matching PDFs" else stringResource(R.string.empty_library_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (hasFilter) "Try a different keyword or clear the active filter chip."
            else stringResource(R.string.empty_library_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (!hasFilter) {
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.Transparent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.horizontalGradient(listOf(CrimsonPrimary, CoralAccent)))
                        .clickable(onClick = onImportPdf),
                ) {
                    Text(
                        text = "Import PDF",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    )
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ToolViolet.copy(alpha = 0.12f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onScanDoc),
                ) {
                    Text(
                        text = "Scan Paper",
                        style = MaterialTheme.typography.labelLarge,
                        color = ToolViolet,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    )
                }
            }
        }
    }
}

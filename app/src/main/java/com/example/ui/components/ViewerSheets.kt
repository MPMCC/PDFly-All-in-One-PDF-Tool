package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.DynamicForm
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.BookmarkEntity
import com.example.data.local.SignatureEntity
import com.example.data.model.FormFieldType
import com.example.data.model.PdfFormField
import com.example.data.model.ReaderTheme
import com.example.ui.theme.NightBackground
import com.example.ui.theme.NightInk
import com.example.ui.theme.SepiaBackground
import com.example.ui.theme.SepiaInk
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderAppearanceSheet(
    currentTheme: ReaderTheme,
    reflowFontSizeSp: Float,
    isReflowMode: Boolean,
    onSelectTheme: (ReaderTheme) -> Unit,
    onFontSizeChange: (Float) -> Unit,
    onToggleReflow: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Reading Appearance", style = MaterialTheme.typography.headlineSmall)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ReaderTheme.entries.forEach { theme ->
                    val (bg, fg) = when (theme) {
                        ReaderTheme.LIGHT -> Color.White to Color(0xFF1F1617)
                        ReaderTheme.SEPIA -> SepiaBackground to SepiaInk
                        ReaderTheme.DARK -> Color(0xFF1E1A1B) to Color(0xFFF3ECEB)
                        ReaderTheme.NIGHT -> NightBackground to NightInk
                    }
                    val selected = theme == currentTheme
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(14.dp),
                            )
                            .background(bg)
                            .clickable { onSelectTheme(theme) }
                            .padding(vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("Aa", style = MaterialTheme.typography.titleLarge, color = fg)
                        Spacer(Modifier.height(2.dp))
                        Text(theme.label, style = MaterialTheme.typography.labelSmall, color = fg.copy(alpha = 0.85f))
                    }
                }
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Liquid Text Reflow", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text("Single-column serif view for small screens", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.width(12.dp))
                    Button(onClick = onToggleReflow) {
                        Text(if (isReflowMode) "PDF View" else "Reflow")
                    }
                }
            }

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Reflow Font Size", style = MaterialTheme.typography.titleSmall)
                    Text("${reflowFontSizeSp.toInt()} sp", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
                Slider(
                    value = reflowFontSizeSp,
                    onValueChange = onFontSizeChange,
                    valueRange = 13f..26f,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormFillerSheet(
    fields: List<PdfFormField>,
    onDismiss: () -> Unit,
    onSave: (Map<String, String>) -> Unit,
) {
    val values = remember(fields) {
        mutableStateMapOf<String, String>().apply {
            fields.forEach { put(it.name, it.value) }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Outlined.DynamicForm, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Interactive Form Fields", style = MaterialTheme.typography.headlineSmall)
            }

            if (fields.isEmpty()) {
                Text(
                    "No fillable AcroForm fields were detected inside this PDF. You can still use Markup & Signature tools to write directly on any page.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                    Text("Got it")
                }
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(fields, key = { it.name }) { field ->
                        val current = values[field.name] ?: field.value
                        when (field.type) {
                            FormFieldType.TEXT, FormFieldType.DROPDOWN -> {
                                OutlinedTextField(
                                    value = current,
                                    onValueChange = { values[field.name] = it },
                                    label = { Text(field.label) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            FormFieldType.CHECKBOX -> {
                                val checked = current == "true"
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(MaterialTheme.shapes.small)
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                                        .clickable { values[field.name] = if (checked) "false" else "true" }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { values[field.name] = if (it) "true" else "false" },
                                    )
                                    Text(field.label, style = MaterialTheme.typography.bodyLarge)
                                }
                            }
                            FormFieldType.RADIO -> {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(field.label, style = MaterialTheme.typography.titleSmall)
                                    field.options.forEach { opt ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { values[field.name] = opt },
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            RadioButton(selected = current == opt, onClick = { values[field.name] = opt })
                                            Text(opt, style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    Button(
                        onClick = { onSave(values.toMap()); onDismiss() },
                        modifier = Modifier.weight(1f),
                    ) { Text("Save to PDF") }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SignaturePickerSheet(
    signatures: List<SignatureEntity>,
    onPick: (SignatureEntity) -> Unit,
    onCreateNew: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Place Signature", style = MaterialTheme.typography.headlineSmall)
                OutlinedButton(onClick = onCreateNew) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New")
                }
            }
            if (signatures.isEmpty()) {
                Text(
                    "Your Signature Vault is empty. Create a reusable signature or initials to stamp onto this page.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(onClick = onCreateNew, modifier = Modifier.fillMaxWidth()) {
                    Text("Draw or Type Signature")
                }
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 300.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(signatures, key = { it.id }) { sig ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = Color.White,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
                                .clickable { onPick(sig); onDismiss() },
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                AsyncImage(
                                    model = File(sig.imagePath),
                                    contentDescription = sig.label,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .weight(1f),
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(sig.label, style = MaterialTheme.typography.titleSmall, color = Color(0xFF1F1617))
                                    Text(
                                        if (sig.isInitials) "Initials" else "Signature",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF66585A),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookmarksSheet(
    bookmarks: List<BookmarkEntity>,
    onJumpToPage: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Bookmarks", style = MaterialTheme.typography.headlineSmall)
            if (bookmarks.isEmpty()) {
                Text("Tap the bookmark icon in the toolbar to save key pages.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                bookmarks.forEach { bm ->
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onJumpToPage(bm.pageIndex); onDismiss() },
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Filled.Bookmark, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Page ${bm.pageIndex + 1}", style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            }
        }
    }
}

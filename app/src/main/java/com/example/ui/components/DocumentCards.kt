package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DynamicForm
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.DocumentEntity
import com.example.data.pdf.FileShareHelper
import java.io.File

data class DocumentCardActions(
    val onOpen: (DocumentEntity) -> Unit,
    val onFavorite: (DocumentEntity) -> Unit,
    val onRename: (DocumentEntity) -> Unit,
    val onManagePages: (DocumentEntity) -> Unit,
    val onSplit: (DocumentEntity) -> Unit,
    val onCompress: (DocumentEntity) -> Unit,
    val onExport: (DocumentEntity) -> Unit,
    val onProtectToggle: (DocumentEntity) -> Unit,
    val onShare: (DocumentEntity) -> Unit,
    val onDelete: (DocumentEntity) -> Unit,
)

@Composable
fun DocumentGridCard(
    doc: DocumentEntity,
    actions: DocumentCardActions,
    modifier: Modifier = Modifier,
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable { actions.onOpen(doc) }
            .testTag("doc_card_${doc.id}"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = 2.dp,
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.82f)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                val thumbFile = doc.thumbnailPath?.let(::File)?.takeIf { it.exists() }
                if (thumbFile != null && !doc.isLocked) {
                    AsyncImage(
                        model = thumbFile,
                        contentDescription = "Preview of ${doc.title}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                if (doc.isLocked) Color(0xFF28191D)
                                else MaterialTheme.colorScheme.surfaceVariant
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = if (doc.isLocked) Icons.Filled.Lock else Icons.Outlined.Description,
                                contentDescription = if (doc.isLocked) "Encrypted PDF" else "PDF document",
                                tint = if (doc.isLocked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(34.dp),
                            )
                            if (doc.isLocked) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "LOCKED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.85f),
                                )
                            }
                        }
                    }
                }

                // Corner badges
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (doc.hasForms) MiniBadge("FORM", MaterialTheme.colorScheme.tertiary)
                    if (doc.hasAnnotations) MiniBadge("EDITED", MaterialTheme.colorScheme.secondary)
                }

                // Page count pill
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Black.copy(alpha = 0.68f),
                ) {
                    Text(
                        text = "${doc.pageCount}p",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.padding(start = 12.dp, top = 10.dp, end = 4.dp, bottom = 10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = doc.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = "More options for ${doc.title}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        DocumentOverflowMenu(
                            expanded = menuExpanded,
                            doc = doc,
                            onDismiss = { menuExpanded = false },
                            actions = actions,
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "${FileShareHelper.formatBytes(doc.fileSizeBytes)} · ${FileShareHelper.formatRelativeDate(doc.lastOpenedAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (doc.isFavorite) {
                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = "Favorite",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DocumentListRow(
    doc: DocumentEntity,
    actions: DocumentCardActions,
    modifier: Modifier = Modifier,
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable { actions.onOpen(doc) }
            .testTag("doc_row_${doc.id}"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(width = 50.dp, height = 64.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                    .background(if (doc.isLocked) Color(0xFF28191D) else MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                val thumbFile = doc.thumbnailPath?.let(::File)?.takeIf { it.exists() }
                if (thumbFile != null && !doc.isLocked) {
                    AsyncImage(
                        model = thumbFile,
                        contentDescription = "Thumbnail of ${doc.title}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = if (doc.isLocked) Icons.Filled.Lock else Icons.Outlined.Description,
                        contentDescription = null,
                        tint = if (doc.isLocked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = doc.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "${doc.pageCount} pages · ${FileShareHelper.formatBytes(doc.fileSizeBytes)} · ${FileShareHelper.formatRelativeDate(doc.lastOpenedAt)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                if (doc.hasForms || doc.hasAnnotations || doc.isLocked) {
                    Spacer(Modifier.height(5.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (doc.isLocked) MiniTag(Icons.Filled.Lock, "Locked", MaterialTheme.colorScheme.error)
                        if (doc.hasForms) MiniTag(Icons.Outlined.DynamicForm, "Form", MaterialTheme.colorScheme.tertiary)
                        if (doc.hasAnnotations) MiniTag(Icons.Filled.EditNote, "Marked", MaterialTheme.colorScheme.secondary)
                    }
                }
            }
            IconButton(onClick = { actions.onFavorite(doc) }) {
                Icon(
                    imageVector = if (doc.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = "Toggle favorite",
                    tint = if (doc.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = "More options",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
                DocumentOverflowMenu(
                    expanded = menuExpanded,
                    doc = doc,
                    onDismiss = { menuExpanded = false },
                    actions = actions,
                )
            }
        }
    }
}

@Composable
private fun MiniBadge(label: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = color,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun MiniTag(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, color: Color) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(11.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = color)
    }
}

@Composable
private fun DocumentOverflowMenu(
    expanded: Boolean,
    doc: DocumentEntity,
    onDismiss: () -> Unit,
    actions: DocumentCardActions,
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        DropdownMenuItem(text = { Text("Open") }, onClick = { onDismiss(); actions.onOpen(doc) })
        if (!doc.isLocked) {
            DropdownMenuItem(text = { Text("Organize Pages") }, onClick = { onDismiss(); actions.onManagePages(doc) })
            DropdownMenuItem(text = { Text("Split Range") }, onClick = { onDismiss(); actions.onSplit(doc) })
            DropdownMenuItem(text = { Text("Compress Size") }, onClick = { onDismiss(); actions.onCompress(doc) })
            DropdownMenuItem(text = { Text("Convert / Export") }, onClick = { onDismiss(); actions.onExport(doc) })
        }
        DropdownMenuItem(
            text = { Text(if (doc.isLocked) "Unlock PDF" else "Protect with Password") },
            onClick = { onDismiss(); actions.onProtectToggle(doc) },
        )
        DropdownMenuItem(text = { Text("Rename") }, onClick = { onDismiss(); actions.onRename(doc) })
        DropdownMenuItem(text = { Text("Share") }, onClick = { onDismiss(); actions.onShare(doc) })
        DropdownMenuItem(
            text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
            onClick = { onDismiss(); actions.onDelete(doc) },
        )
    }
}

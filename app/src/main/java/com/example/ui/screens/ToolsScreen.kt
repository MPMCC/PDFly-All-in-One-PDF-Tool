package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.CallMerge
import androidx.compose.material.icons.automirrored.outlined.CallSplit
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Compress
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Slideshow
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.ViewQuilt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.ToolAmber
import com.example.ui.theme.ToolBlue
import com.example.ui.theme.ToolEmerald
import com.example.ui.theme.ToolTeal
import com.example.ui.theme.ToolViolet

private data class ToolSpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val onClick: () -> Unit,
)

@Composable
fun ToolsScreen(
    onMerge: () -> Unit,
    onSplit: () -> Unit,
    onOrganizePages: () -> Unit,
    onCreateBlank: () -> Unit,
    onCompress: () -> Unit,
    onImagesToPdf: () -> Unit,
    onPdfToImages: () -> Unit,
    onPdfToWord: () -> Unit,
    onPdfToExcel: () -> Unit,
    onPdfToSlides: () -> Unit,
    onPdfToText: () -> Unit,
    onOpenScanner: () -> Unit,
    onLockPdf: () -> Unit,
    onUnlockPdf: () -> Unit,
    onOpenSignatures: () -> Unit,
    onImportCloud: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_tools_banner)
    } else null

    val organizeTools = listOf(
        ToolSpec("merge", "Merge PDFs", "Combine multiple files", Icons.AutoMirrored.Outlined.CallMerge, CrimsonPrimary, onMerge),
        ToolSpec("split", "Split Range", "Extract page subsets", Icons.AutoMirrored.Outlined.CallSplit, CoralAccent, onSplit),
        ToolSpec("organize", "Reorder Pages", "Rotate, move & delete", Icons.Outlined.ViewQuilt, ToolBlue, onOrganizePages),
        ToolSpec("blank", "Blank PDF", "Start a fresh notebook", Icons.Outlined.NoteAdd, ToolTeal, onCreateBlank),
    )

    val convertTools = listOf(
        ToolSpec("word", "PDF → Word", "Editable .docx export", Icons.Outlined.Description, ToolBlue, onPdfToWord),
        ToolSpec("excel", "PDF → Excel", "Structured .xlsx sheet", Icons.Outlined.TableChart, ToolEmerald, onPdfToExcel),
        ToolSpec("slides", "PDF → Slides", "Page-by-slide .pptx", Icons.Outlined.Slideshow, CoralAccent, onPdfToSlides),
        ToolSpec("pdf_img", "PDF → Images", "Export crisp PNG / JPG", Icons.Outlined.PictureAsPdf, ToolViolet, onPdfToImages),
        ToolSpec("img_pdf", "Images → PDF", "Bundle photos into PDF", Icons.Outlined.Image, ToolAmber, onImagesToPdf),
        ToolSpec("text", "PDF → Text", "Clean reflowable .txt", Icons.Outlined.TextFields, ToolTeal, onPdfToText),
    )

    val optimizeTools = listOf(
        ToolSpec("compress", "Compress PDF", "Low, Medium, High tiers", Icons.Outlined.Compress, ToolEmerald, onCompress),
        ToolSpec("scanner", "Offline OCR", "Scan & extract text locally", Icons.Outlined.DocumentScanner, CrimsonPrimary, onOpenScanner),
    )

    val securityTools = listOf(
        ToolSpec("lock", "Lock PDF", "128-bit password encrypt", Icons.Outlined.Lock, CrimsonPrimary, onLockPdf),
        ToolSpec("unlock", "Unlock PDF", "Remove known password", Icons.Outlined.LockOpen, ToolEmerald, onUnlockPdf),
        ToolSpec("signs", "Signature Vault", "Reusable signs & initials", Icons.Outlined.Draw, ToolViolet, onOpenSignatures),
        ToolSpec("cloud", "Cloud Providers", "Drive, Dropbox & Device", Icons.Outlined.CloudUpload, ToolBlue, onImportCloud),
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            Column {
                Text(
                    text = "Tools Hub",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 7.5f)
                        .clip(RoundedCornerShape(22.dp)),
                ) {
                    AsyncImage(
                        model = R.drawable.img_tools_banner,
                        contentDescription = "PDFly origami tools banner",
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xFF9F122B).copy(alpha = 0.84f),
                                        Color(0xFF9F122B).copy(alpha = 0.25f),
                                        Color.Transparent,
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(20.dp)
                            .fillMaxWidth(0.68f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.White.copy(alpha = 0.2f),
                        ) {
                            Text(
                                text = "100% ON-DEVICE",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                        Text(
                            text = "Every tool, zero waiting.",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                        )
                        Text(
                            text = "Organize, convert, optimize with offline OCR, and encrypt privately.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.92f),
                        )
                    }
                }
            }
        }

        item { ToolGroupSection("Organize", "Merge, split, and reorder pages", organizeTools) }
        item { ToolGroupSection("Convert", "PDF to Office, images, or text", convertTools) }
        item { ToolGroupSection("Optimize", "Compress size & run offline OCR", optimizeTools) }
        item { ToolGroupSection("Security & Sign", "Lock, unlock, sign & cloud access", securityTools) }

        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.GridOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "Cloud Sync uses Android's built-in Storage Access Framework, connecting securely to Google Drive, Dropbox, OneDrive, and local folders without storing third-party credentials.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun ToolGroupSection(
    title: String,
    subtitle: String,
    tools: List<ToolSpec>,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(title = title, subtitle = subtitle)
        tools.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                pair.forEach { tool ->
                    ToolTile(tool = tool, modifier = Modifier.weight(1f))
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ToolTile(tool: ToolSpec, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = tool.onClick)
            .testTag("tool_tile_${tool.id}"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tool.accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = tool.icon,
                    contentDescription = null,
                    tint = tool.accent,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = tool.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = tool.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

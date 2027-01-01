package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.UserPreferences
import com.example.data.model.AppThemeMode
import com.example.data.model.CompressionLevel
import com.example.data.model.ReaderTheme
import com.example.data.model.StorageStats
import com.example.data.pdf.FileShareHelper
import com.example.ui.components.PdflyBrandMark
import com.example.ui.components.SectionHeader

@Composable
fun SettingsScreen(
    prefs: UserPreferences,
    storage: StorageStats,
    onAppThemeChange: (AppThemeMode) -> Unit,
    onReaderThemeChange: (ReaderTheme) -> Unit,
    onFontSizeChange: (Float) -> Unit,
    onCompressionChange: (CompressionLevel) -> Unit,
    onClearCache: () -> Unit,
    onImportCloud: () -> Unit,
    onOpenPaywall: () -> Unit = {},
    onSwitchToFree: () -> Unit = {},
    onResetQuota: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Settings", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Appearance, reader ergonomics, compression & private storage.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Theme & Reader
        item {
            SettingsCard {
                SectionHeader("Appearance", "Workspace color theme")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = prefs.appThemeMode == mode,
                            onClick = { onAppThemeChange(mode) },
                            label = { Text(mode.label) },
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                SectionHeader("Default Reader Theme")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ReaderTheme.entries.forEach { theme ->
                        FilterChip(
                            selected = prefs.readerTheme == theme,
                            onClick = { onReaderThemeChange(theme) },
                            label = { Text(theme.label) },
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Liquid Reflow Font Size", style = MaterialTheme.typography.titleSmall)
                    Text("${prefs.reflowFontSizeSp.toInt()} sp", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
                Slider(
                    value = prefs.reflowFontSizeSp,
                    onValueChange = onFontSizeChange,
                    valueRange = 13f..26f,
                )
            }
        }

        // Compression preset
        item {
            SettingsCard {
                SectionHeader("Default Compression", "Used when optimizing PDFs quickly")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CompressionLevel.entries.forEach { level ->
                        FilterChip(
                            selected = prefs.defaultCompression == level,
                            onClick = { onCompressionChange(level) },
                            label = { Text(level.label) },
                        )
                    }
                }
            }
        }

        // Storage usage
        item {
            SettingsCard {
                SectionHeader(
                    title = "Local Storage",
                    subtitle = "${storage.documentCount} documents · ${FileShareHelper.formatBytes(storage.totalBytes)} total",
                )
                val total = storage.totalBytes.coerceAtLeast(1L).toFloat()
                LinearProgressIndicator(
                    progress = { (storage.pdfBytes / total).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                )
                StorageRow("PDFs & Scans", storage.pdfBytes)
                StorageRow("Signatures", storage.signatureBytes)
                StorageRow("Thumbnails & Exports", storage.thumbnailBytes + storage.exportBytes)
                OutlinedButton(
                    onClick = onClearCache,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text("Clear Thumbnail & Export Cache")
                }
            }
        }

        // Cloud & Privacy
        item {
            SettingsCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onImportCloud),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.tertiaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Outlined.CloudSync, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Open from Cloud Drive", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text(
                            "Browse Google Drive, Dropbox, OneDrive & local files via Android's document picker.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Outlined.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Privacy-First Processing", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text(
                            "PDF rendering, markup, OCR, compression, and 128-bit encryption run 100% locally on your device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Free vs. Pro Plan & Quota Manager
        item {
            SettingsCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (prefs.isPro) "PDFly Pro (${prefs.proPlan.label})" else "Free Tier · Ad-Supported",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                        Text(
                            text = if (prefs.isPro) "100% ad-free · Unlimited utilities & OCR"
                            else "${prefs.remainingDailyUtilities()} of 2 daily utility tasks remaining today",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (prefs.isPro) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = if (prefs.isPro) "PRO" else "FREE",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (prefs.isPro) androidx.compose.ui.graphics.Color.White else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                PlanComparisonHeader()
                PlanFeatureRow("PDF reading, Dark/Sepia & Reflow", freeIncluded = true, proIncluded = true)
                PlanFeatureRow("Highlight, underline & form filling", freeIncluded = true, proIncluded = true)
                PlanFeatureRow("Saved signatures (Free: 1 / Pro: ∞)", freeIncluded = true, proIncluded = true)
                PlanFeatureRow("Utility tasks (Free: 2/day / Pro: ∞)", freeIncluded = true, proIncluded = true)
                PlanFeatureRow("100% Ad-free experience", freeIncluded = false, proIncluded = true)
                PlanFeatureRow("Unlimited Office conversions", freeIncluded = false, proIncluded = true)
                PlanFeatureRow("Unlimited Offline OCR & batch scan", freeIncluded = false, proIncluded = true)
                PlanFeatureRow("128-bit password encryption", freeIncluded = false, proIncluded = true)
                PlanFeatureRow("Advanced markup (Pen, shapes, notes)", freeIncluded = false, proIncluded = true)
                PlanFeatureRow("Multi-cloud auto-sync", freeIncluded = false, proIncluded = true)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    androidx.compose.material3.Button(
                        onClick = onOpenPaywall,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(if (prefs.isPro) "Manage Pro Preview" else "View Pro Plans")
                    }
                    if (!prefs.isPro && prefs.remainingDailyUtilities() < 2) {
                        OutlinedButton(onClick = onResetQuota) {
                            Text("Reset Demo")
                        }
                    } else if (prefs.isPro) {
                        OutlinedButton(onClick = onSwitchToFree) {
                            Text("Use Free")
                        }
                    }
                }
                Text(
                    text = "Plans: Monthly ($4.99/mo), Yearly ($29.99/yr), Lifetime ($59.99). Local billing preview lets you test both tiers without Google Play Billing.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Brand footer
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    PdflyBrandMark(size = 44.dp)
                    Column {
                        Text("PDFly", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Text(
                            "All-in-One PDF Reader, Editor & Scanner · v1.0",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlanComparisonHeader() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "Capability",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            "FREE",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 10.dp),
        )
        Text(
            "PRO",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 10.dp),
        )
    }
}

@Composable
private fun PlanFeatureRow(label: String, freeIncluded: Boolean, proIncluded: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Text(
            if (freeIncluded) "✓" else "—",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = if (freeIncluded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        Text(
            if (proIncluded) "✓" else "—",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = if (proIncluded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
            modifier = Modifier.padding(horizontal = 14.dp),
        )
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            content()
        }
    }
}

@Composable
private fun StorageRow(label: String, bytes: Long) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(FileShareHelper.formatBytes(bytes), style = MaterialTheme.typography.labelMedium)
    }
}

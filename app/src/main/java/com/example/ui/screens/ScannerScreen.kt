package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.StrokeCap
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.outlined.Crop
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.TextSnippet
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.data.model.ScanFilter
import com.example.data.model.ScannedPage
import com.example.data.pdf.PdflyPaths
import com.example.ui.state.PdflyViewModel
import java.io.File

@Composable
fun ScannerScreen(
    viewModel: PdflyViewModel,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val clipboard = LocalClipboardManager.current
    val scannedPages by viewModel.scannedPages.collectAsState()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var cameraActive by remember { mutableStateOf(false) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var activeIndex by remember { mutableIntStateOf(0) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var saveTitle by remember { mutableStateOf("Scanned Document") }
    var showOcrDialog by remember { mutableStateOf<ScannedPage?>(null) }
    var ocrDraftText by remember { mutableStateOf("") }
    var showCropDialog by remember { mutableStateOf<ScannedPage?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (granted) cameraActive = true
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(10)
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.addScansFromUris(uris)
            activeIndex = scannedPages.size
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Smart Scanner & OCR", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Edge framing, enhancement filters, and 100% offline text recognition.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Camera viewfinder OR ready launch card
        item {
            if (cameraActive && hasCameraPermission) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(3f / 4f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color.Black),
                ) {
                    val previewView = remember { PreviewView(context) }
                    DisposableEffect(lifecycleOwner) {
                        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                        val executor = ContextCompat.getMainExecutor(context)
                        cameraProviderFuture.addListener({
                            runCatching {
                                val provider = cameraProviderFuture.get()
                                val preview = Preview.Builder().build().also {
                                    it.surfaceProvider = previewView.surfaceProvider
                                }
                                val capture = ImageCapture.Builder()
                                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                                    .build()
                                imageCapture = capture
                                provider.unbindAll()
                                provider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                    preview,
                                    capture,
                                )
                            }.onFailure {
                                cameraActive = false
                                Toast.makeText(context, "Camera unavailable — use From Gallery instead.", Toast.LENGTH_SHORT).show()
                            }
                        }, executor)
                        onDispose {
                            runCatching {
                                ProcessCameraProvider.getInstance(context).get().unbindAll()
                            }
                        }
                    }

                    AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())

                    // Auto-border detection corner reticle + animated scan line
                    val infiniteTransition = rememberInfiniteTransition(label = "scan_line")
                    val scanProgress by infiniteTransition.animateFloat(
                        initialValue = 0.08f,
                        targetValue = 0.92f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(2200, easing = LinearEasing),
                            repeatMode = RepeatMode.Reverse,
                        ),
                        label = "scan_progress",
                    )
                    val cornerColor = MaterialTheme.colorScheme.secondary
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(28.dp),
                    ) {
                        val len = 34.dp.toPx()
                        val sw = 4.dp.toPx()
                        val w = size.width
                        val h = size.height
                        // Subtle detected edge frame
                        drawRect(color = cornerColor.copy(alpha = 0.35f), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx()))
                        // 4 bright corner L-brackets
                        drawLine(cornerColor, Offset(0f, 0f), Offset(len, 0f), sw, StrokeCap.Round)
                        drawLine(cornerColor, Offset(0f, 0f), Offset(0f, len), sw, StrokeCap.Round)
                        drawLine(cornerColor, Offset(w, 0f), Offset(w - len, 0f), sw, StrokeCap.Round)
                        drawLine(cornerColor, Offset(w, 0f), Offset(w, len), sw, StrokeCap.Round)
                        drawLine(cornerColor, Offset(0f, h), Offset(len, h), sw, StrokeCap.Round)
                        drawLine(cornerColor, Offset(0f, h), Offset(0f, h - len), sw, StrokeCap.Round)
                        drawLine(cornerColor, Offset(w, h), Offset(w - len, h), sw, StrokeCap.Round)
                        drawLine(cornerColor, Offset(w, h), Offset(w, h - len), sw, StrokeCap.Round)
                        // Animated horizontal detection sweep line
                        val sy = h * scanProgress
                        drawLine(cornerColor.copy(alpha = 0.85f), Offset(8f, sy), Offset(w - 8f, sy), 2.5.dp.toPx(), StrokeCap.Round)
                    }

                    // Top live status + batch-scan counter overlay
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.62f),
                        ) {
                            Text(
                                text = "Auto-Edge Ready",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.92f),
                            modifier = Modifier.testTag("scanner_batch_counter"),
                        ) {
                            Text(
                                text = "Batch: ${scannedPages.size}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = { cameraActive = false },
                            modifier = Modifier.background(Color.Black.copy(alpha = 0.55f), CircleShape),
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Close camera", tint = Color.White)
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(68.dp)
                                .border(4.dp, Color.White, CircleShape)
                                .clickable {
                                    val capture = imageCapture ?: return@clickable
                                    val outFile = File(PdflyPaths.scansDir(context), "cam_${System.currentTimeMillis()}.jpg")
                                    val opts = ImageCapture.OutputFileOptions.Builder(outFile).build()
                                    capture.takePicture(
                                        opts,
                                        ContextCompat.getMainExecutor(context),
                                        object : ImageCapture.OnImageSavedCallback {
                                            override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                                                viewModel.addScanFromUri(Uri.fromFile(outFile))
                                                activeIndex = scannedPages.size
                                            }
                                            override fun onError(exc: ImageCaptureException) {
                                                Toast.makeText(context, "Capture failed: ${exc.message}", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                    )
                                }
                                .testTag("scanner_shutter_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.CameraAlt, contentDescription = "Capture page", tint = Color.White, modifier = Modifier.size(28.dp))
                            }
                        }
                        IconButton(
                            onClick = {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier.background(Color.Black.copy(alpha = 0.55f), CircleShape),
                        ) {
                            Icon(Icons.Outlined.PhotoLibrary, contentDescription = "Pick from gallery", tint = Color.White)
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Filled.CameraAlt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                        Text(
                            "Scan receipts, contracts & notes",
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            "Capture with your camera or pick existing photos to apply scan filters, crop edges, and extract searchable text offline.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = {
                                    if (hasCameraPermission) cameraActive = true
                                    else permissionLauncher.launch(Manifest.permission.CAMERA)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("scanner_open_camera_button"),
                            ) {
                                Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Camera")
                            }
                            OutlinedButton(
                                onClick = {
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("scanner_pick_gallery_button"),
                            ) {
                                Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Gallery")
                            }
                        }
                    }
                }
            }
        }

        // Active scanned queue & editor
        if (scannedPages.isNotEmpty()) {
            val safeIdx = activeIndex.coerceIn(0, scannedPages.lastIndex)
            val selectedPage = scannedPages[safeIdx]

            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Scanned Queue (${scannedPages.size})",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                        TextButton(onClick = { viewModel.clearScans() }) {
                            Text("Clear All", color = MaterialTheme.colorScheme.error)
                        }
                    }

                    // Thumbnail selector strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        scannedPages.forEachIndexed { idx, sp ->
                            Box(
                                modifier = Modifier
                                    .size(width = 64.dp, height = 84.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(
                                        width = if (idx == safeIdx) 2.5.dp else 1.dp,
                                        color = if (idx == safeIdx) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                        shape = RoundedCornerShape(10.dp),
                                    )
                                    .clickable { activeIndex = idx },
                            ) {
                                AsyncImage(
                                    model = File(sp.processedPath),
                                    contentDescription = "Scan page ${idx + 1}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }

                    // Active preview card
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            AsyncImage(
                                model = File(selectedPage.processedPath),
                                contentDescription = "Active scanned page",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(280.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFFECE6E2)),
                            )

                            // Visual filter preview thumbnails
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                ScanFilter.entries.forEach { filter ->
                                    val selected = selectedPage.filter == filter
                                    val previewFilter = when (filter) {
                                        ScanFilter.ORIGINAL -> null
                                        ScanFilter.MAGIC_COLOR -> ColorFilter.colorMatrix(
                                            ColorMatrix().apply { setToSaturation(1.2f) }
                                        )
                                        ScanFilter.GRAYSCALE -> ColorFilter.colorMatrix(
                                            ColorMatrix().apply { setToSaturation(0f) }
                                        )
                                        ScanFilter.BLACK_WHITE -> ColorFilter.colorMatrix(
                                            ColorMatrix(
                                                floatArrayOf(
                                                    1.6f, 0f, 0f, 0f, -120f,
                                                    0f, 1.6f, 0f, 0f, -120f,
                                                    0f, 0f, 1.6f, 0f, -120f,
                                                    0f, 0f, 0f, 1f, 0f,
                                                )
                                            )
                                        )
                                    }
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { viewModel.updateScanFilter(selectedPage.id, filter) }
                                            .padding(2.dp),
                                    ) {
                                        AsyncImage(
                                            model = File(selectedPage.sourcePath),
                                            contentDescription = filter.label,
                                            colorFilter = previewFilter,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(width = 58.dp, height = 66.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .border(
                                                    width = if (selected) 2.5.dp else 1.dp,
                                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                                    shape = RoundedCornerShape(10.dp),
                                                ),
                                        )
                                        Text(
                                            text = filter.label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                            ),
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }

                            // Action controls
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                            ) {
                                TextButton(onClick = { viewModel.rotateScanPage(selectedPage.id) }) {
                                    Icon(Icons.AutoMirrored.Filled.RotateRight, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Rotate")
                                }
                                TextButton(onClick = { showCropDialog = selectedPage }) {
                                    Icon(Icons.Outlined.Crop, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Crop")
                                }
                                TextButton(onClick = {
                                    ocrDraftText = selectedPage.extractedText
                                    showOcrDialog = selectedPage
                                }) {
                                    Icon(Icons.Outlined.TextSnippet, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("OCR")
                                }
                                IconButton(onClick = {
                                    viewModel.removeScanPage(selectedPage.id)
                                    activeIndex = (activeIndex - 1).coerceAtLeast(0)
                                }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Remove page", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }

                    // One-tap Save as Searchable PDF + optional rename button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = {
                                val autoName = "Scan_" + SimpleDateFormat("MMM_d_HHmm", Locale.getDefault()).format(Date())
                                viewModel.saveScansAsSearchablePdf(autoName)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("save_scanned_pdf_button"),
                        ) {
                            Icon(Icons.Filled.Check, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Save as Searchable PDF (${scannedPages.size}p)")
                        }
                        OutlinedButton(
                            onClick = { showSaveDialog = true },
                            modifier = Modifier.height(52.dp),
                        ) {
                            Text("Rename")
                        }
                    }
                }
            }
        }
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save Searchable PDF") },
            text = {
                OutlinedTextField(
                    value = saveTitle,
                    onValueChange = { saveTitle = it },
                    label = { Text("Document title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveScansAsSearchablePdf(saveTitle)
                    showSaveDialog = false
                }) { Text("Create PDF") }
            },
            dismissButton = { TextButton(onClick = { showSaveDialog = false }) { Text("Cancel") } },
        )
    }

    showOcrDialog?.let { page ->
        AlertDialog(
            onDismissRequest = { showOcrDialog = null },
            title = { Text("Offline OCR Text") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Edit recognized text before embedding it as a searchable PDF layer.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = ocrDraftText,
                        onValueChange = { ocrDraftText = it },
                        minLines = 5,
                        maxLines = 10,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateScanOcrText(page.id, ocrDraftText)
                    showOcrDialog = null
                }) { Text("Save Text") }
            },
            dismissButton = {
                TextButton(onClick = {
                    clipboard.setText(AnnotatedString(ocrDraftText))
                    Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
                }) {
                    Icon(Icons.Filled.ContentCopy, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Copy")
                }
            },
        )
    }

    showCropDialog?.let { page ->
        var left by remember { mutableFloatStateOf(page.cropLeft) }
        var right by remember { mutableFloatStateOf(page.cropRight) }
        var top by remember { mutableFloatStateOf(page.cropTop) }
        var bottom by remember { mutableFloatStateOf(page.cropBottom) }

        AlertDialog(
            onDismissRequest = { showCropDialog = null },
            title = { Text("Trim & Crop Margins") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Left edge: ${(left * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                    Slider(value = left, onValueChange = { left = it.coerceAtMost(right - 0.2f) }, valueRange = 0f..0.4f)
                    Text("Right edge: ${(right * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                    Slider(value = right, onValueChange = { right = it.coerceAtLeast(left + 0.2f) }, valueRange = 0.6f..1f)
                    Text("Top edge: ${(top * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                    Slider(value = top, onValueChange = { top = it.coerceAtMost(bottom - 0.2f) }, valueRange = 0f..0.4f)
                    Text("Bottom edge: ${(bottom * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                    Slider(value = bottom, onValueChange = { bottom = it.coerceAtLeast(top + 0.2f) }, valueRange = 0.6f..1f)
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateScanCrop(page.id, left, top, right, bottom)
                    showCropDialog = null
                }) { Text("Apply Crop") }
            },
            dismissButton = { TextButton(onClick = { showCropDialog = null }) { Text("Cancel") } },
        )
    }
}

package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.NewsreaderFont

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SignaturePadSheet(
    onDismiss: () -> Unit,
    onSave: (label: String, isInitials: Boolean, colorHex: Long, bitmap: Bitmap) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var mode by remember { mutableIntStateOf(0) } // 0 = Draw, 1 = Type
    var label by remember { mutableStateOf("") }
    var isInitials by remember { mutableStateOf(false) }
    var typedText by remember { mutableStateOf("") }
    val inkColors = remember {
        listOf(Color(0xFF1F1617), Color(0xFF1D4ED8), Color(0xFFD91E41))
    }
    var selectedColor by remember { mutableStateOf(inkColors.first()) }

    val strokes = remember { mutableStateListOf<List<Offset>>() }
    var currentStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var padSize by remember { mutableStateOf(IntSize(600, 260)) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "Create Digital Signature",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = mode == 0,
                    onClick = { mode = 0 },
                    label = { Text("Draw") },
                )
                FilterChip(
                    selected = mode == 1,
                    onClick = { mode = 1 },
                    label = { Text("Type") },
                )
                Spacer(Modifier.weight(1f))
                FilterChip(
                    selected = isInitials,
                    onClick = { isInitials = !isInitials },
                    label = { Text("Initials") },
                )
            }

            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text(if (isInitials) "Label (e.g., My Initials)" else "Label (e.g., Full Signature)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            if (mode == 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White)
                        .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                        .onSizeChanged { padSize = it }
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { offset -> currentStroke = listOf(offset) },
                                onDrag = { change, _ ->
                                    change.consume()
                                    currentStroke = currentStroke + change.position
                                },
                                onDragEnd = {
                                    if (currentStroke.size > 1) strokes.add(currentStroke)
                                    currentStroke = emptyList()
                                },
                                onDragCancel = { currentStroke = emptyList() },
                            )
                        }
                        .testTag("signature_draw_pad"),
                ) {
                    ComposeCanvas(modifier = Modifier.fillMaxSize()) {
                        // Baseline guide
                        drawLine(
                            color = Color(0xFFE5DDD8),
                            start = Offset(32f, size.height * 0.74f),
                            end = Offset(size.width - 32f, size.height * 0.74f),
                            strokeWidth = 2f,
                        )
                        val all = strokes + listOfNotNull(currentStroke.takeIf { it.isNotEmpty() })
                        all.forEach { pts ->
                            if (pts.size > 1) {
                                val path = Path().apply {
                                    moveTo(pts.first().x, pts.first().y)
                                    pts.drop(1).forEach { lineTo(it.x, it.y) }
                                }
                                drawPath(
                                    path = path,
                                    color = selectedColor,
                                    style = Stroke(width = 7f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                                )
                            }
                        }
                    }
                    if (strokes.isEmpty() && currentStroke.isEmpty()) {
                        Text(
                            text = "Sign here with your finger or stylus",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF9C9092),
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }
                }
            } else {
                OutlinedTextField(
                    value = typedText,
                    onValueChange = { typedText = it },
                    label = { Text(if (isInitials) "Type initials" else "Type your full name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White)
                        .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = typedText.ifBlank { "Preview Signature" },
                        fontFamily = NewsreaderFont,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.Medium,
                        fontSize = 36.sp,
                        color = if (typedText.isBlank()) Color(0xFFB7AAAC) else selectedColor,
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Ink", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                inkColors.forEach { color ->
                    val selected = color == selectedColor
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(
                                width = if (selected) 3.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else Color.LightGray,
                                shape = CircleShape,
                            )
                            .clickable { selectedColor = color },
                    )
                }
                Spacer(Modifier.weight(1f))
                if (mode == 0 && strokes.isNotEmpty()) {
                    OutlinedButton(onClick = { strokes.clear() }) { Text("Clear") }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val bmp = if (mode == 0) {
                            renderStrokesToBitmap(strokes, padSize.width.coerceAtLeast(300), padSize.height.coerceAtLeast(150), selectedColor.toArgb())
                        } else {
                            renderTypedSignatureToBitmap(typedText.trim(), selectedColor.toArgb())
                        }
                        if (bmp != null) {
                            onSave(label.trim(), isInitials, selectedColor.toArgb().toLong(), bmp)
                            onDismiss()
                        }
                    },
                    enabled = (mode == 0 && strokes.isNotEmpty()) || (mode == 1 && typedText.isNotBlank()),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_signature_button"),
                ) {
                    Text("Save Signature")
                }
            }
        }
    }
}

private fun renderStrokesToBitmap(strokes: List<List<Offset>>, width: Int, height: Int, colorArgb: Int): Bitmap? {
    if (strokes.isEmpty()) return null
    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colorArgb
        style = Paint.Style.STROKE
        strokeWidth = 9f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    strokes.forEach { pts ->
        if (pts.size > 1) {
            val path = AndroidPath()
            path.moveTo(pts.first().x, pts.first().y)
            pts.drop(1).forEach { path.lineTo(it.x, it.y) }
            canvas.drawPath(path, paint)
        }
    }
    return bmp
}

private fun renderTypedSignatureToBitmap(text: String, colorArgb: Int): Bitmap? {
    if (text.isBlank()) return null
    val bmp = Bitmap.createBitmap(640, 220, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colorArgb
        textSize = 96f
        typeface = android.graphics.Typeface.create(android.graphics.Typeface.SERIF, android.graphics.Typeface.ITALIC)
        textAlign = Paint.Align.CENTER
    }
    val y = (bmp.height / 2f) - ((paint.descent() + paint.ascent()) / 2f)
    canvas.drawText(text, bmp.width / 2f, y, paint)
    return bmp
}

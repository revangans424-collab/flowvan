package com.example.overlay

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwipeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.FloatingNoteEntity
import com.example.data.repository.VanFlowRepository
import com.example.scanner.DocumentPdfHelper
import com.example.system.ClickTargetPoint
import com.example.system.DeviceControlHelper
import com.example.system.PermissionHelper
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.IndigoElectric
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LiquidGlassButton
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.RoseCoral
import com.example.ui.theme.SlateTextPrimary
import com.example.ui.theme.SlateTextSecondary
import com.example.ui.theme.liquidGlassSurface
import com.example.ui.theme.liquidGlassTextFieldColors
import kotlinx.coroutines.launch
import java.util.Locale

fun evaluateCalculatorExpression(expr: String): String {
    if (expr.isBlank()) return "0"
    return try {
        val cleaned = expr.replace("×", "*").replace("÷", "/").replace("−", "-")
        val tokens = mutableListOf<String>()
        var current = StringBuilder()
        cleaned.forEachIndexed { idx, ch ->
            if (ch.isDigit() || ch == '.') {
                current.append(ch)
            } else if (ch == '-' && (idx == 0 || cleaned[idx - 1] in listOf('+', '-', '*', '/'))) {
                current.append(ch)
            } else if (ch in listOf('+', '-', '*', '/', '%')) {
                if (current.isNotEmpty()) {
                    tokens += current.toString()
                    current = StringBuilder()
                }
                tokens += ch.toString()
            }
        }
        if (current.isNotEmpty()) tokens += current.toString()
        if (tokens.isEmpty()) return "0"

        // First pass: *, /, %
        val pass1 = mutableListOf<String>()
        var i = 0
        while (i < tokens.size) {
            val tok = tokens[i]
            if (tok in listOf("*", "/", "%") && pass1.isNotEmpty() && i + 1 < tokens.size) {
                val left = pass1.removeAt(pass1.lastIndex).toDouble()
                val right = tokens[i + 1].toDouble()
                val res = when (tok) {
                    "*" -> left * right
                    "/" -> if (right == 0.0) Double.NaN else left / right
                    "%" -> left * (right / 100.0)
                    else -> 0.0
                }
                pass1 += res.toString()
                i += 2
            } else {
                pass1 += tok
                i++
            }
        }

        // Second pass: +, -
        var acc = pass1.first().toDouble()
        var j = 1
        while (j + 1 < pass1.size) {
            val op = pass1[j]
            val rhs = pass1[j + 1].toDouble()
            acc = when (op) {
                "+" -> acc + rhs
                "-" -> acc - rhs
                else -> acc
            }
            j += 2
        }

        if (acc.isNaN() || acc.isInfinite()) "Error"
        else if (acc % 1.0 == 0.0) acc.toLong().toString()
        else String.format(Locale.US, "%.6f", acc).trimEnd('0').trimEnd('.')
    } catch (_: Exception) {
        "Error"
    }
}

@Composable
fun FloatingCalculatorWindow(
    onDrag: (Float, Float) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    var expression by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("0") }

    val buttons = listOf(
        listOf("C", "⌫", "%", "÷"),
        listOf("7", "8", "9", "×"),
        listOf("4", "5", "6", "−"),
        listOf("1", "2", "3", "+"),
        listOf("0", ".", "=", "Copy")
    )

    Column(
        modifier = Modifier
            .width(308.dp)
            .liquidGlassSurface(
                shape = RoundedCornerShape(26.dp),
                isOverlay = true,
                accentGlow = IndigoElectric
            )
    ) {
        FloatingWindowHeader(
            title = "Floating Calculator",
            accentColor = IndigoElectric,
            onDrag = onDrag,
            onClose = onClose
        )
        Column(modifier = Modifier.padding(12.dp)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(
                        shape = RoundedCornerShape(18.dp),
                        tintColor = Color(0x66040711)
                    )
                    .padding(14.dp),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = expression.ifEmpty { "0" },
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 14.sp,
                    color = SlateTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = result,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = CyanElectric,
                    maxLines = 1
                )
            }
            Spacer(Modifier.height(10.dp))
            buttons.forEach { row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    row.forEach { key ->
                        val isOp = key in listOf("÷", "×", "−", "+", "%")
                        val isEquals = key == "="
                        val bg = when {
                            isEquals -> CyanElectric
                            isOp -> IndigoElectric.copy(alpha = 0.28f)
                            key == "C" -> RoseCoral.copy(alpha = 0.24f)
                            else -> Color(0x16FFFFFF)
                        }
                        val borderColor = when {
                            isEquals -> Color.White.copy(alpha = 0.55f)
                            isOp -> IndigoElectric.copy(alpha = 0.45f)
                            key == "C" -> RoseCoral.copy(alpha = 0.45f)
                            else -> Color.White.copy(alpha = 0.18f)
                        }
                        val fg = if (isEquals) ObsidianBackground else SlateTextPrimary
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(bg)
                                .border(
                                    width = 1.dp,
                                    brush = Brush.linearGradient(
                                        listOf(borderColor, Color.White.copy(alpha = 0.06f))
                                    ),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    when (key) {
                                        "C" -> {
                                            expression = ""
                                            result = "0"
                                        }
                                        "⌫" -> {
                                            if (expression.isNotEmpty()) {
                                                expression = expression.dropLast(1)
                                                result = evaluateCalculatorExpression(expression)
                                            }
                                        }
                                        "=" -> {
                                            result = evaluateCalculatorExpression(expression)
                                            if (result != "Error") expression = result
                                        }
                                        "Copy" -> {
                                            DeviceControlHelper.copyToClipboard(context, "Result", result)
                                        }
                                        else -> {
                                            expression += key
                                            val preview = evaluateCalculatorExpression(expression)
                                            if (preview != "Error") result = preview
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = key,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = if (key == "Copy") 11.sp else 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = fg
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FloatingNotesWindow(
    repository: VanFlowRepository,
    notes: List<FloatingNoteEntity>,
    onDrag: (Float, Float) -> Unit,
    onClose: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var titleInput by remember { mutableStateOf("") }
    var bodyInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .width(336.dp)
            .height(420.dp)
            .liquidGlassSurface(
                shape = RoundedCornerShape(26.dp),
                isOverlay = true,
                accentGlow = AmberGold
            )
    ) {
        FloatingWindowHeader(
            title = "Floating Notes",
            accentColor = AmberGold,
            onDrag = onDrag,
            onClose = onClose
        )
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = titleInput,
                onValueChange = { titleInput = it },
                placeholder = { Text("Note title...", style = MaterialTheme.typography.bodySmall) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = liquidGlassTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = bodyInput,
                    onValueChange = { bodyInput = it },
                    placeholder = { Text("Quick note or reminder...", style = MaterialTheme.typography.bodySmall) },
                    maxLines = 2,
                    shape = RoundedCornerShape(16.dp),
                    colors = liquidGlassTextFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        if (titleInput.isBlank() && bodyInput.isBlank()) return@IconButton
                        val t = titleInput.trim().ifEmpty { "Quick Note" }
                        val b = bodyInput.trim()
                        titleInput = ""
                        bodyInput = ""
                        scope.launch {
                            repository.saveNote(FloatingNoteEntity(title = t, content = b))
                        }
                    },
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(AmberGold)
                        .border(1.dp, Color.White.copy(alpha = 0.55f), CircleShape)
                ) {
                    Icon(Icons.Rounded.Add, "Save Note", tint = ObsidianBackground)
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(notes, key = { it.id }) { note ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassSurface(
                            shape = RoundedCornerShape(16.dp),
                            tintColor = Color(0x16FFFFFF),
                            accentGlow = if (note.isPinned) AmberGold else null
                        )
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = note.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (note.isPinned) AmberGold else SlateTextPrimary
                        )
                        if (note.content.isNotBlank()) {
                            Text(
                                text = note.content,
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateTextSecondary,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            scope.launch {
                                repository.saveNote(note.copy(isPinned = !note.isPinned))
                            }
                        },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            Icons.Rounded.PushPin,
                            "Pin",
                            tint = if (note.isPinned) AmberGold else SlateTextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            scope.launch { repository.deleteNote(note.id) }
                        },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Delete,
                            "Delete",
                            tint = RoseCoral,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
fun ColorPickerLoupeOverlay(
    capturedBitmap: Bitmap,
    repository: VanFlowRepository,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var viewSize by remember { mutableStateOf(IntSize.Zero) }
    var touchOffset by remember { mutableStateOf(Offset(400f, 600f)) }
    var pickedPixel by remember { mutableIntStateOf(AndroidColor.rgb(56, 189, 248)) }

    fun sampleAt(pos: Offset) {
        if (viewSize.width <= 0 || viewSize.height <= 0) return
        val px = ((pos.x / viewSize.width) * capturedBitmap.width)
            .toInt()
            .coerceIn(0, capturedBitmap.width - 1)
        val py = ((pos.y / viewSize.height) * capturedBitmap.height)
            .toInt()
            .coerceIn(0, capturedBitmap.height - 1)
        pickedPixel = capturedBitmap.getPixel(px, py)
    }

    val r = AndroidColor.red(pickedPixel)
    val g = AndroidColor.green(pickedPixel)
    val b = AndroidColor.blue(pickedPixel)
    val hex = String.format("#%02X%02X%02X", r, g, b)
    val rgbStr = "rgb($r, $g, $b)"

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { viewSize = it }
    ) {
        Image(
            bitmap = capturedBitmap.asImageBitmap(),
            contentDescription = "Screen for color picking",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.FillBounds
        )
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        touchOffset = offset
                        sampleAt(offset)
                    }
                }
                .pointerInput(Unit) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        touchOffset = change.position
                        sampleAt(change.position)
                    }
                }
        ) {
            drawCircle(
                color = Color(pickedPixel),
                radius = 28f,
                center = touchOffset
            )
            drawCircle(
                color = Color.White,
                radius = 30f,
                center = touchOffset,
                style = Stroke(width = 5f)
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 36.dp, start = 16.dp, end = 16.dp)
                .liquidGlassSurface(
                    shape = RoundedCornerShape(24.dp),
                    isOverlay = true,
                    accentGlow = Color(pickedPixel)
                )
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(pickedPixel))
                    .border(2.dp, Color.White, CircleShape)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = hex,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = SlateTextPrimary
                )
                Text(
                    text = rgbStr,
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateTextSecondary
                )
            }
            IconButton(onClick = { DeviceControlHelper.copyToClipboard(context, "HEX Color", hex) }) {
                Icon(Icons.Rounded.ContentCopy, "Copy HEX", tint = CyanElectric)
            }
            IconButton(onClick = {
                scope.launch {
                    repository.saveSwatch(hex, rgbStr, "Picked Screen Color")
                    Toast.makeText(context, "Saved $hex to Color Vault", Toast.LENGTH_SHORT).show()
                }
            }) {
                Icon(Icons.Rounded.Bookmark, "Save Swatch", tint = EmeraldMint)
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, "Close Color Picker", tint = RoseCoral)
            }
        }
    }
}

private data class DrawStroke(
    val points: List<Offset>,
    val color: Color,
    val widthPx: Float,
    val alpha: Float
)

@Composable
fun DrawOnScreenOverlay(onClose: () -> Unit) {
    val context = LocalContext.current
    val strokes = remember { mutableStateListOf<DrawStroke>() }
    val currentPoints = remember { mutableStateListOf<Offset>() }
    var selectedColor by remember { mutableStateOf(CyanElectric) }
    var strokeWidth by remember { mutableFloatStateOf(10f) }
    var highlighter by remember { mutableStateOf(false) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    val palette = listOf(CyanElectric, RoseCoral, AmberGold, EmeraldMint, IndigoElectric, Color.White)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { canvasSize = it }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(selectedColor, strokeWidth, highlighter) {
                    detectDragGestures(
                        onDragStart = { start ->
                            currentPoints.clear()
                            currentPoints.add(start)
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            currentPoints.add(change.position)
                        },
                        onDragEnd = {
                            if (currentPoints.isNotEmpty()) {
                                strokes.add(
                                    DrawStroke(
                                        points = currentPoints.toList(),
                                        color = selectedColor,
                                        widthPx = if (highlighter) 28f else strokeWidth,
                                        alpha = if (highlighter) 0.42f else 1f
                                    )
                                )
                                currentPoints.clear()
                            }
                        }
                    )
                }
        ) {
            fun drawStroke(pts: List<Offset>, col: Color, w: Float, a: Float) {
                if (pts.size < 2) return
                val path = Path().apply {
                    moveTo(pts.first().x, pts.first().y)
                    pts.drop(1).forEach { lineTo(it.x, it.y) }
                }
                drawPath(
                    path = path,
                    color = col.copy(alpha = a),
                    style = Stroke(width = w, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
            strokes.forEach { s -> drawStroke(s.points, s.color, s.widthPx, s.alpha) }
            if (currentPoints.isNotEmpty()) {
                drawStroke(
                    currentPoints,
                    selectedColor,
                    if (highlighter) 28f else strokeWidth,
                    if (highlighter) 0.42f else 1f
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 32.dp, start = 14.dp, end = 14.dp)
                .liquidGlassSurface(
                    shape = RoundedCornerShape(26.dp),
                    isOverlay = true,
                    accentGlow = selectedColor
                )
                .padding(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                palette.forEach { col ->
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(col)
                            .border(
                                width = if (selectedColor == col) 2.5.dp else 1.dp,
                                color = if (selectedColor == col) Color.White else Color.White.copy(alpha = 0.28f),
                                shape = CircleShape
                            )
                            .clickable { selectedColor = col }
                    )
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = if (highlighter) "Highlighter" else "Pen",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = CyanElectric,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(CyanElectric.copy(alpha = 0.16f))
                        .border(1.dp, CyanElectric.copy(alpha = 0.45f), RoundedCornerShape(50))
                        .clickable { highlighter = !highlighter }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) }) {
                    Icon(Icons.AutoMirrored.Rounded.Undo, "Undo", tint = SlateTextPrimary)
                }
                IconButton(onClick = { strokes.clear() }) {
                    Icon(Icons.Rounded.Delete, "Clear", tint = RoseCoral)
                }
                IconButton(onClick = {
                    if (canvasSize.width > 0 && canvasSize.height > 0) {
                        val bmp = Bitmap.createBitmap(canvasSize.width, canvasSize.height, Bitmap.Config.ARGB_8888)
                        val canvas = android.graphics.Canvas(bmp)
                        canvas.drawColor(ObsidianBackground.toArgb())
                        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                            style = android.graphics.Paint.Style.STROKE
                            strokeCap = android.graphics.Paint.Cap.ROUND
                            strokeJoin = android.graphics.Paint.Join.ROUND
                        }
                        strokes.forEach { s ->
                            if (s.points.size >= 2) {
                                paint.color = s.color.copy(alpha = s.alpha).toArgb()
                                paint.strokeWidth = s.widthPx
                                val p = android.graphics.Path().apply {
                                    moveTo(s.points.first().x, s.points.first().y)
                                    s.points.drop(1).forEach { lineTo(it.x, it.y) }
                                }
                                canvas.drawPath(p, paint)
                            }
                        }
                        val file = DocumentPdfHelper.saveAsJpg(context, bmp, "rspace_sketch")
                        DocumentPdfHelper.shareFile(context, file, "image/jpeg")
                    }
                }) {
                    Icon(Icons.Rounded.Share, "Save & Share Sketch", tint = EmeraldMint)
                }
                Spacer(Modifier.weight(1f))
                LiquidGlassButton(
                    onClick = onClose,
                    accent = RoseCoral,
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp)
                ) {
                    Text("Done", fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}

@Composable
fun AutoClickerControlBar(
    isRunning: Boolean,
    intervalMs: Long,
    targetCount: Int,
    onToggleRun: () -> Unit,
    onAddTap: () -> Unit,
    onAddSwipe: () -> Unit,
    onClear: () -> Unit,
    onChangeInterval: (Long) -> Unit,
    onDrag: (Float, Float) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .liquidGlassSurface(
                shape = RoundedCornerShape(22.dp),
                isOverlay = true,
                accentGlow = if (isRunning) RoseCoral else EmeraldMint
            )
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(if (isRunning) RoseCoral else EmeraldMint)
                    .border(1.dp, Color.White.copy(alpha = 0.55f), CircleShape)
                    .clickable {
                        if (!PermissionHelper.isAccessibilityServiceEnabled(context)) {
                            Toast.makeText(
                                context,
                                "Enable R Space Accessibility Service for Auto Clicker",
                                Toast.LENGTH_SHORT
                            ).show()
                            context.startActivity(PermissionHelper.buildAccessibilitySettingsIntent())
                        } else {
                            onToggleRun()
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = "Start or Pause Auto Clicker",
                    tint = ObsidianBackground
                )
            }
            IconButton(onClick = onAddTap, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Rounded.Add, "Add Tap Target", tint = CyanElectric)
            }
            IconButton(onClick = onAddSwipe, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Rounded.SwipeUp, "Add Swipe Target", tint = IndigoElectric)
            }
            IconButton(onClick = onClear, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Rounded.Delete, "Clear Targets", tint = AmberGold)
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .size(36.dp)
                    .pointerInput(Unit) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            onDrag(drag.x, drag.y)
                        }
                    }
            ) {
                Icon(Icons.Rounded.Close, "Close Auto Clicker", tint = RoseCoral)
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "$targetCount pts • ${intervalMs}ms",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                color = SlateTextSecondary,
                modifier = Modifier.pointerInput(Unit) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        onDrag(drag.x, drag.y)
                    }
                }
            )
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf(100L, 350L, 1000L).forEach { ms ->
                    Text(
                        text = "${ms}ms",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (intervalMs == ms) ObsidianBackground else SlateTextPrimary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (intervalMs == ms) CyanElectric else Color(0x16FFFFFF))
                            .border(
                                width = 1.dp,
                                color = if (intervalMs == ms) Color.White.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(50)
                            )
                            .clickable { onChangeInterval(ms) }
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun AutoClickerTargetBadge(
    target: ClickTargetPoint,
    onDrag: (Float, Float) -> Unit
) {
    val base = if (target.isSwipe) IndigoElectric else CyanElectric
    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(base.copy(alpha = 0.90f), base.copy(alpha = 0.72f))
                )
            )
            .border(
                width = 2.dp,
                brush = Brush.linearGradient(
                    colors = listOf(Color.White, Color.White.copy(alpha = 0.35f))
                ),
                shape = CircleShape
            )
            .pointerInput(target.id) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    onDrag(dragAmount.x, dragAmount.y)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (target.isSwipe) "S${target.id}" else "${target.id}",
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = ObsidianBackground,
            textAlign = TextAlign.Center
        )
    }
}

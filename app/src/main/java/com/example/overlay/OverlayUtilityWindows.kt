package com.example.overlay

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.view.ViewGroup
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwipeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.local.FloatingNoteEntity
import com.example.data.repository.VanFlowRepository
import com.example.scanner.DocumentPdfHelper
import com.example.service.VanFlowAccessibilityService
import com.example.system.ClickTargetPoint
import com.example.system.DeviceControlHelper
import com.example.system.OverlayBridge
import com.example.system.PermissionHelper
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.IndigoElectric
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianCardElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.RoseCoral
import com.example.ui.theme.SlateTextPrimary
import com.example.ui.theme.SlateTextSecondary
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

    Surface(
        modifier = Modifier
            .width(300.dp)
            .border(1.dp, ObsidianOutline, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        color = ObsidianSurface.copy(alpha = 0.96f)
    ) {
        Column {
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
                        .clip(RoundedCornerShape(14.dp))
                        .background(ObsidianBackground)
                        .padding(12.dp),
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
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        row.forEach { key ->
                            val isOp = key in listOf("÷", "×", "−", "+", "%")
                            val isEquals = key == "="
                            val bg = when {
                                isEquals -> CyanElectric
                                isOp -> IndigoElectric.copy(alpha = 0.28f)
                                key == "C" -> RoseCoral.copy(alpha = 0.25f)
                                else -> ObsidianCardElevated
                            }
                            val fg = if (isEquals) ObsidianBackground else SlateTextPrimary
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(bg)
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

    Surface(
        modifier = Modifier
            .width(332.dp)
            .height(410.dp)
            .border(1.dp, ObsidianOutline, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        color = ObsidianSurface.copy(alpha = 0.96f)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            FloatingWindowHeader(
                title = "Floating Notes",
                accentColor = AmberGold,
                onDrag = onDrag,
                onClose = onClose
            )
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { titleInput = it },
                    placeholder = { Text("Note title...", style = MaterialTheme.typography.bodySmall) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = bodyInput,
                        onValueChange = { bodyInput = it },
                        placeholder = { Text("Quick note or reminder...", style = MaterialTheme.typography.bodySmall) },
                        maxLines = 2,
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
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(AmberGold)
                    ) {
                        Icon(Icons.Rounded.Add, "Save Note", tint = ObsidianBackground)
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(notes, key = { it.id }) { note ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ObsidianCardElevated)
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = note.title,
                                style = MaterialTheme.typography.titleSmall,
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
            Spacer(Modifier.height(8.dp))
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun FloatingBrowserWindow(
    initialQuery: String?,
    onDrag: (Float, Float) -> Unit,
    onClose: () -> Unit
) {
    val startUrl = remember(initialQuery) {
        if (initialQuery.isNullOrBlank()) "https://www.google.com"
        else if (initialQuery.startsWith("http")) initialQuery
        else "https://www.google.com/search?q=${android.net.Uri.encode(initialQuery)}"
    }
    var urlInput by remember(startUrl) { mutableStateOf(startUrl) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    Surface(
        modifier = Modifier
            .width(340.dp)
            .height(450.dp)
            .border(1.dp, ObsidianOutline, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        color = ObsidianSurface.copy(alpha = 0.98f)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            FloatingWindowHeader(
                title = "Floating Browser",
                accentColor = CyanElectric,
                onDrag = onDrag,
                onClose = onClose
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(onClick = { webViewRef?.goBack() }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = SlateTextPrimary, modifier = Modifier.size(16.dp))
                }
                IconButton(onClick = { webViewRef?.goForward() }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, "Forward", tint = SlateTextPrimary, modifier = Modifier.size(16.dp))
                }
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        val dest = urlInput.trim().let {
                            when {
                                it.startsWith("http://") || it.startsWith("https://") -> it
                                it.contains(".") && !it.contains(" ") -> "https://$it"
                                else -> "https://www.google.com/search?q=${android.net.Uri.encode(it)}"
                            }
                        }
                        urlInput = dest
                        webViewRef?.loadUrl(dest)
                    },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, "Go", tint = CyanElectric, modifier = Modifier.size(18.dp))
                }
            }

            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView?, url: String?) {
                                if (!url.isNullOrBlank()) urlInput = url
                            }
                        }
                        loadUrl(startUrl)
                        webViewRef = this
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp))
            )
        }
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

        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 36.dp, start = 16.dp, end = 16.dp),
            shape = RoundedCornerShape(22.dp),
            color = ObsidianSurface.copy(alpha = 0.96f)
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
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

        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 32.dp, start = 14.dp, end = 14.dp),
            shape = RoundedCornerShape(22.dp),
            color = ObsidianSurface.copy(alpha = 0.94f)
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    palette.forEach { col ->
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(col)
                                .border(
                                    width = if (selectedColor == col) 2.5.dp else 1.dp,
                                    color = if (selectedColor == col) Color.White else ObsidianOutline,
                                    shape = CircleShape
                                )
                                .clickable { selectedColor = col }
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = if (highlighter) "Highlighter" else "Pen",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanElectric,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(ObsidianCardElevated)
                            .clickable { highlighter = !highlighter }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Spacer(Modifier.height(6.dp))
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
                            val file = DocumentPdfHelper.saveAsJpg(context, bmp, "vanflow_sketch")
                            DocumentPdfHelper.shareFile(context, file, "image/jpeg")
                        }
                    }) {
                        Icon(Icons.Rounded.Share, "Save & Share Sketch", tint = EmeraldMint)
                    }
                    Spacer(Modifier.weight(1f))
                    Button(
                        onClick = onClose,
                        colors = ButtonDefaults.buttonColors(containerColor = RoseCoral, contentColor = Color.White)
                    ) {
                        Text("Done")
                    }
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
    Surface(
        modifier = Modifier
            .border(1.dp, ObsidianOutline, RoundedCornerShape(18.dp)),
        shape = RoundedCornerShape(18.dp),
        color = ObsidianSurface.copy(alpha = 0.96f)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(if (isRunning) RoseCoral else EmeraldMint)
                        .clickable {
                            if (!PermissionHelper.isAccessibilityServiceEnabled(context)) {
                                Toast.makeText(
                                    context,
                                    "Enable VanFlow Accessibility Service for Auto Clicker",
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
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(100L, 350L, 1000L).forEach { ms ->
                        Text(
                            text = "${ms}ms",
                            fontSize = 10.sp,
                            color = if (intervalMs == ms) ObsidianBackground else SlateTextPrimary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (intervalMs == ms) CyanElectric else ObsidianCardElevated)
                                .clickable { onChangeInterval(ms) }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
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
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(
                if (target.isSwipe) IndigoElectric.copy(alpha = 0.85f)
                else CyanElectric.copy(alpha = 0.85f)
            )
            .border(2.dp, Color.White, CircleShape)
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

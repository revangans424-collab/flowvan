package com.example.overlay

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * Custom full-screen Crop View rendered over the captured screen bitmap.
 * Supports drag-to-create, corner drag-to-resize, and inside drag-to-move.
 * Maintains uniform screen transparency across the entire viewport with a Liquid Glass selection frame.
 */
class InteractiveCropView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private enum class DragMode {
        NONE,
        CREATE_NEW,
        MOVE_BOX,
        RESIZE_TOP_LEFT,
        RESIZE_TOP_RIGHT,
        RESIZE_BOTTOM_LEFT,
        RESIZE_BOTTOM_RIGHT
    }

    private var sourceBitmap: Bitmap? = null
    private val bitmapDestRect = RectF()

    private val selectionRect = RectF()
    private val innerRimRect = RectF()
    private var hasInitializedRect = false
    private var dragMode = DragMode.NONE
    private var dragStartX = 0f
    private var dragStartY = 0f
    private val initialBox = RectF()

    var onSelectionChanged: ((rect: RectF, isDragging: Boolean) -> Unit)? = null

    private val density = resources.displayMetrics.density
    private val handleHitRadiusPx = 28f * density
    private val minBoxSizePx = 56f * density

    private val selectionTintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(18, 56, 189, 248)
        style = Paint.Style.FILL
    }

    private val outerGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(68, 56, 189, 248)
        style = Paint.Style.STROKE
        strokeWidth = 6f * density
    }

    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#38BDF8")
        style = Paint.Style.STROKE
        strokeWidth = 2.2f * density
    }

    private val innerRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(95, 255, 255, 255)
        style = Paint.Style.STROKE
        strokeWidth = 1f * density
    }

    private val handlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }

    private val handleAccentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#38BDF8")
        style = Paint.Style.STROKE
        strokeWidth = 3.5f * density
        strokeCap = Paint.Cap.ROUND
    }

    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(80, 255, 255, 255)
        style = Paint.Style.STROKE
        strokeWidth = 1f * density
    }

    fun setCapturedBitmap(bitmap: Bitmap) {
        sourceBitmap = bitmap
        invalidate()
    }

    fun getSelectionRect(): RectF = RectF(selectionRect)

    fun extractCroppedBitmap(): Bitmap? {
        val bmp = sourceBitmap ?: return null
        if (width <= 0 || height <= 0 || selectionRect.width() < 4f || selectionRect.height() < 4f) {
            return null
        }
        val scaleX = bmp.width.toFloat() / width.toFloat()
        val scaleY = bmp.height.toFloat() / height.toFloat()

        val left = (selectionRect.left * scaleX).toInt().coerceIn(0, bmp.width - 2)
        val top = (selectionRect.top * scaleY).toInt().coerceIn(0, bmp.height - 2)
        val cropW = (selectionRect.width() * scaleX).toInt().coerceIn(8, bmp.width - left)
        val cropH = (selectionRect.height() * scaleY).toInt().coerceIn(8, bmp.height - top)

        return Bitmap.createBitmap(bmp, left, top, cropW, cropH)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        bitmapDestRect.set(0f, 0f, w.toFloat(), h.toFloat())
        if (!hasInitializedRect && w > 0 && h > 0) {
            hasInitializedRect = true
            selectionRect.set(
                w * 0.14f,
                h * 0.28f,
                w * 0.86f,
                h * 0.56f
            )
            post { onSelectionChanged?.invoke(RectF(selectionRect), false) }
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val bmp = sourceBitmap
        if (bmp != null) {
            canvas.drawBitmap(bmp, null, bitmapDestRect, null)
        }

        val cornerRadius = 12f * density

        // Subtle translucent glass tint inside selection while keeping whole screen evenly transparent
        canvas.drawRoundRect(selectionRect, cornerRadius, cornerRadius, selectionTintPaint)

        // Subtle rule-of-thirds guide lines inside selection
        val thirdW = selectionRect.width() / 3f
        val thirdH = selectionRect.height() / 3f
        for (i in 1..2) {
            canvas.drawLine(
                selectionRect.left + thirdW * i,
                selectionRect.top,
                selectionRect.left + thirdW * i,
                selectionRect.bottom,
                gridPaint
            )
            canvas.drawLine(
                selectionRect.left,
                selectionRect.top + thirdH * i,
                selectionRect.right,
                selectionRect.top + thirdH * i,
                gridPaint
            )
        }

        // Liquid Glass border: soft cyan halo, crisp border, and inner specular white edge
        canvas.drawRoundRect(selectionRect, cornerRadius, cornerRadius, outerGlowPaint)
        canvas.drawRoundRect(selectionRect, cornerRadius, cornerRadius, borderPaint)

        val inset = 1.5f * density
        if (selectionRect.width() > inset * 4 && selectionRect.height() > inset * 4) {
            innerRimRect.set(
                selectionRect.left + inset,
                selectionRect.top + inset,
                selectionRect.right - inset,
                selectionRect.bottom - inset
            )
            canvas.drawRoundRect(innerRimRect, (cornerRadius - inset).coerceAtLeast(4f), (cornerRadius - inset).coerceAtLeast(4f), innerRimPaint)
        }

        // Corner L-brackets and grab dots
        val arm = 16f * density
        val l = selectionRect.left
        val t = selectionRect.top
        val r = selectionRect.right
        val b = selectionRect.bottom

        // Top-Left
        canvas.drawLine(l, t + arm, l, t, handleAccentPaint)
        canvas.drawLine(l, t, l + arm, t, handleAccentPaint)
        // Top-Right
        canvas.drawLine(r - arm, t, r, t, handleAccentPaint)
        canvas.drawLine(r, t, r, t + arm, handleAccentPaint)
        // Bottom-Left
        canvas.drawLine(l, b - arm, l, b, handleAccentPaint)
        canvas.drawLine(l, b, l + arm, b, handleAccentPaint)
        // Bottom-Right
        canvas.drawLine(r - arm, b, r, b, handleAccentPaint)
        canvas.drawLine(r, b - arm, r, b, handleAccentPaint)

        val dotRadius = 5f * density
        canvas.drawCircle(l, t, dotRadius, handlePaint)
        canvas.drawCircle(r, t, dotRadius, handlePaint)
        canvas.drawCircle(l, b, dotRadius, handlePaint)
        canvas.drawCircle(r, b, dotRadius, handlePaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val x = event.x.coerceIn(0f, width.toFloat())
        val y = event.y.coerceIn(0f, height.toFloat())

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                dragStartX = x
                dragStartY = y
                initialBox.set(selectionRect)
                dragMode = detectDragMode(x, y)
                if (dragMode == DragMode.CREATE_NEW) {
                    selectionRect.set(x, y, x + 4f, y + 4f)
                }
                onSelectionChanged?.invoke(RectF(selectionRect), true)
                invalidate()
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                when (dragMode) {
                    DragMode.CREATE_NEW -> {
                        selectionRect.set(
                            min(dragStartX, x),
                            min(dragStartY, y),
                            max(dragStartX, x),
                            max(dragStartY, y)
                        )
                    }

                    DragMode.MOVE_BOX -> {
                        val dx = x - dragStartX
                        val dy = y - dragStartY
                        val boxW = initialBox.width()
                        val boxH = initialBox.height()
                        val newLeft = (initialBox.left + dx).coerceIn(0f, (width - boxW).coerceAtLeast(0f))
                        val newTop = (initialBox.top + dy).coerceIn(0f, (height - boxH).coerceAtLeast(0f))
                        selectionRect.set(newLeft, newTop, newLeft + boxW, newTop + boxH)
                    }

                    DragMode.RESIZE_TOP_LEFT -> {
                        selectionRect.left = x.coerceIn(0f, initialBox.right - minBoxSizePx)
                        selectionRect.top = y.coerceIn(0f, initialBox.bottom - minBoxSizePx)
                    }

                    DragMode.RESIZE_TOP_RIGHT -> {
                        selectionRect.right = x.coerceIn(initialBox.left + minBoxSizePx, width.toFloat())
                        selectionRect.top = y.coerceIn(0f, initialBox.bottom - minBoxSizePx)
                    }

                    DragMode.RESIZE_BOTTOM_LEFT -> {
                        selectionRect.left = x.coerceIn(0f, initialBox.right - minBoxSizePx)
                        selectionRect.bottom = y.coerceIn(initialBox.top + minBoxSizePx, height.toFloat())
                    }

                    DragMode.RESIZE_BOTTOM_RIGHT -> {
                        selectionRect.right = x.coerceIn(initialBox.left + minBoxSizePx, width.toFloat())
                        selectionRect.bottom = y.coerceIn(initialBox.top + minBoxSizePx, height.toFloat())
                    }

                    DragMode.NONE -> Unit
                }
                onSelectionChanged?.invoke(RectF(selectionRect), true)
                invalidate()
                return true
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (selectionRect.width() < minBoxSizePx) {
                    val centerX = selectionRect.centerX()
                    val half = minBoxSizePx / 2f
                    selectionRect.left = (centerX - half).coerceIn(0f, (width - minBoxSizePx).coerceAtLeast(0f))
                    selectionRect.right = (selectionRect.left + minBoxSizePx).coerceAtMost(width.toFloat())
                }
                if (selectionRect.height() < minBoxSizePx) {
                    val centerY = selectionRect.centerY()
                    val half = minBoxSizePx / 2f
                    selectionRect.top = (centerY - half).coerceIn(0f, (height - minBoxSizePx).coerceAtLeast(0f))
                    selectionRect.bottom = (selectionRect.top + minBoxSizePx).coerceAtMost(height.toFloat())
                }
                dragMode = DragMode.NONE
                onSelectionChanged?.invoke(RectF(selectionRect), false)
                invalidate()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun detectDragMode(x: Float, y: Float): DragMode {
        if (hypot(x - selectionRect.left, y - selectionRect.top) <= handleHitRadiusPx) {
            return DragMode.RESIZE_TOP_LEFT
        }
        if (hypot(x - selectionRect.right, y - selectionRect.top) <= handleHitRadiusPx) {
            return DragMode.RESIZE_TOP_RIGHT
        }
        if (hypot(x - selectionRect.left, y - selectionRect.bottom) <= handleHitRadiusPx) {
            return DragMode.RESIZE_BOTTOM_LEFT
        }
        if (hypot(x - selectionRect.right, y - selectionRect.bottom) <= handleHitRadiusPx) {
            return DragMode.RESIZE_BOTTOM_RIGHT
        }
        if (selectionRect.contains(x, y)) {
            return DragMode.MOVE_BOX
        }
        return DragMode.CREATE_NEW
    }
}

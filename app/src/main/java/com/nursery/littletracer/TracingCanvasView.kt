package com.nursery.littletracer

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.min

class TracingCanvasView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private var targetChar: String = "A"
    private var guideAlpha: Int = 255
    private var fadeAnimator: ValueAnimator? = null

    private val strokes = mutableListOf<Pair<Path, Int>>()
    private var currentPath: Path? = null
    private var currentColor: Int = Color.parseColor("#FF4757")

    private val drawPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 38f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val guidePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FF6B6B")
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }

    fun setCharacter(ch: String) {
        targetChar = ch
        clearDrawing()
        highlightAndFade()
    }

    fun setBrushColor(color: Int) {
        currentColor = color
    }

    fun clearDrawing() {
        strokes.clear()
        currentPath = null
        invalidate()
    }

    fun hasDrawing(): Boolean = strokes.isNotEmpty()

    /**
     * Highlights the character at full brightness (~70% canvas size),
     * holds briefly, then smoothly fades it to a faint tracing guide.
     */
    fun highlightAndFade() {
        fadeAnimator?.cancel()
        guideAlpha = 255
        invalidate()

        fadeAnimator = ValueAnimator.ofInt(255, 50).apply {
            startDelay = 1100L
            duration = 900L
            addUpdateListener { anim ->
                guideAlpha = anim.animatedValue as Int
                invalidate()
            }
            start()
        }
    }

    private fun getGuideTextSize(): Float {
        // Scales the character to ~70% of the canvas's limiting dimension
        return min(width.toFloat(), height.toFloat()) * 0.72f
    }

    private fun getGuideBaselineY(paint: Paint): Float {
        val fm = paint.fontMetrics
        return height / 2f - (fm.ascent + fm.descent) / 2f
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        if (width == 0 || height == 0) return

        // 1. Draw the target character guide
        guidePaint.textSize = getGuideTextSize()
        guidePaint.alpha = guideAlpha
        val baselineY = getGuideBaselineY(guidePaint)
        canvas.drawText(targetChar, width / 2f, baselineY, guidePaint)

        // 2. Draw all child strokes
        for ((path, color) in strokes) {
            drawPaint.color = color
            canvas.drawPath(path, drawPaint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val x = event.x
        val y = event.y

        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                val p = Path().apply { moveTo(x, y) }
                currentPath = p
                strokes.add(Pair(p, currentColor))
                invalidate()
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                currentPath?.lineTo(x, y)
                invalidate()
                return true
            }
            MotionEvent.ACTION_UP -> {
                currentPath?.lineTo(x, y)
                invalidate()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    /**
     * Evaluates how well the child traced the character (0..100).
     * Uses downsampled offscreen bitmaps for fast, kid-friendly accuracy scoring.
     */
    fun evaluateAccuracy(): Int {
        if (strokes.isEmpty() || width == 0 || height == 0) return 0

        val scale = 0.25f
        val bmpW = (width * scale).toInt().coerceAtLeast(1)
        val bmpH = (height * scale).toInt().coerceAtLeast(1)

        // Bitmap 1: Target character with generous kid-friendly tolerance
        val targetBmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ALPHA_8)
        val targetCanvas = Canvas(targetBmp)
        targetCanvas.scale(scale, scale)

        val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = getGuideTextSize()
            style = Paint.Style.FILL_AND_STROKE
            strokeWidth = 36f // forgiving margin for little fingers
        }
        val baselineY = getGuideBaselineY(maskPaint)
        targetCanvas.drawText(targetChar, width / 2f, baselineY, maskPaint)

        // Bitmap 2: Child's drawing
        val userBmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ALPHA_8)
        val userCanvas = Canvas(userBmp)
        userCanvas.scale(scale, scale)

        val userPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 44f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        for ((path, _) in strokes) {
            userCanvas.drawPath(path, userPaint)
        }

        val totalPixels = bmpW * bmpH
        val targetPixels = ByteArray(totalPixels)
        val userPixels = ByteArray(totalPixels)
        targetBmp.copyPixelsToBuffer(java.nio.ByteBuffer.wrap(targetPixels))
        userBmp.copyPixelsToBuffer(java.nio.ByteBuffer.wrap(userPixels))

        var targetCount = 0
        var userCount = 0
        var overlapCount = 0

        for (i in 0 until totalPixels) {
            val t = (targetPixels[i].toInt() and 0xFF) > 40
            val u = (userPixels[i].toInt() and 0xFF) > 40
            if (t) targetCount++
            if (u) userCount++
            if (t && u) overlapCount++
        }

        targetBmp.recycle()
        userBmp.recycle()

        if (targetCount == 0 || userCount == 0) return 0

        val coverage = overlapCount.toFloat() / targetCount.toFloat()
        val precision = overlapCount.toFloat() / userCount.toFloat()

        // Weighted score: slightly favors staying on the letter & covering most of it
        val combined = (coverage * 0.55f + precision * 0.45f) * 100f
        return combined.toInt().coerceIn(0, 100)
    }
}

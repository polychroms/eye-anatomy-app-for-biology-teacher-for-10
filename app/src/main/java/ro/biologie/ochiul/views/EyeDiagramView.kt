package ro.biologie.ochiul.views

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.view.ViewConfiguration
import android.view.animation.LinearInterpolator
import ro.biologie.ochiul.R
import ro.biologie.ochiul.data.EyeCategory
import ro.biologie.ochiul.data.EyeData
import ro.biologie.ochiul.data.EyePartId
import ro.biologie.ochiul.data.OpticsLogic
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

/**
 * Interactive medical-textbook sagittal cross-section of the human eye.
 * Supports pinch-to-zoom & pan, continuous pulsing selection halos, multi-part
 * annex callouts, animated light rays, and quiz pinpoint feedback.
 */
class EyeDiagramView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var selectedPart: EyePartId? = null
        set(value) {
            field = value
            updateAnimatorState()
            invalidate()
        }

    var highlightCategory: EyeCategory? = null
        set(value) {
            field = value
            invalidate()
        }

    var showLabels: Boolean = true
        set(value) {
            field = value
            invalidate()
        }

    var showLightRays: Boolean = false
        set(value) {
            field = value
            updateAnimatorState()
            invalidate()
        }

    var quizHighlightPart: EyePartId? = null
        set(value) {
            field = value
            updateAnimatorState()
            invalidate()
        }

    var quizHighlightCorrect: Boolean = true

    var onPartTapped: ((EyePartId) -> Unit)? = null
    var onTapCoordinates: ((nx: Float, ny: Float, directHit: EyePartId?) -> Unit)? = null
    var onZoomChanged: ((Float) -> Unit)? = null

    private val eyeBitmap: Bitmap? by lazy {
        BitmapFactory.decodeResource(resources, R.drawable.eye_anatomy_diagram)
    }

    private var ox = 0f
    private var oy = 0f
    private var drawW = 1f
    private var drawH = 1f
    private var animPhase = 0f

    // Zoom & pan state
    var zoomScale = 1f
        private set
    private var panX = 0f
    private var panY = 0f
    private var lastTouchX = 0f
    private var lastTouchY = 0f
    private var downX = 0f
    private var downY = 0f
    private var wasMultiTouch = false
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()

    private val scaleDetector = ScaleGestureDetector(
        context,
        object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(detector: ScaleGestureDetector): Boolean {
                val prev = zoomScale
                zoomScale = (zoomScale * detector.scaleFactor).coerceIn(1f, 2.8f)
                val ratio = zoomScale / prev
                val cx = width * 0.5f
                val cy = height * 0.5f
                panX = (panX - (detector.focusX - cx)) * ratio + (detector.focusX - cx)
                panY = (panY - (detector.focusY - cy)) * ratio + (detector.focusY - cy)
                clampPan()
                onZoomChanged?.invoke(zoomScale)
                invalidate()
                return true
            }
        }
    )

    private val gestureDetector = GestureDetector(
        context,
        object : GestureDetector.SimpleOnGestureListener() {
            override fun onDoubleTap(e: MotionEvent): Boolean {
                if (zoomScale > 1.05f) {
                    resetZoom()
                } else {
                    zoomScale = 2.0f
                    panX = (width * 0.5f - e.x) * 0.8f
                    panY = (height * 0.5f - e.y) * 0.8f
                    clampPan()
                    onZoomChanged?.invoke(zoomScale)
                    invalidate()
                }
                return true
            }
        }
    )

    private val pulseAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 2200L
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            animPhase = it.animatedValue as Float
            invalidate()
        }
    }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val dstRect = RectF()
    private val rectF = RectF()
    private val path = Path()

    fun resetZoom() {
        zoomScale = 1f
        panX = 0f
        panY = 0f
        onZoomChanged?.invoke(1f)
        invalidate()
    }

    private fun clampPan() {
        if (zoomScale <= 1.01f) {
            panX = 0f
            panY = 0f
            return
        }
        val maxX = width * (zoomScale - 1f) * 0.5f
        val maxY = height * (zoomScale - 1f) * 0.5f
        panX = panX.coerceIn(-maxX, maxX)
        panY = panY.coerceIn(-maxY, maxY)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        updateAnimatorState()
    }

    override fun onDetachedFromWindow() {
        pulseAnimator.cancel()
        super.onDetachedFromWindow()
    }

    override fun onVisibilityChanged(changedView: View, visibility: Int) {
        super.onVisibilityChanged(changedView, visibility)
        updateAnimatorState()
    }

    private fun updateAnimatorState() {
        val needsAnim = isAttachedToWindow && isShown &&
            (showLightRays || selectedPart != null || quizHighlightPart != null)
        if (needsAnim) {
            if (!pulseAnimator.isRunning) pulseAnimator.start()
        } else {
            pulseAnimator.cancel()
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val desiredH = OpticsLogic.cappedCanvasHeight(
            (w / OpticsLogic.DIAGRAM_ASPECT).toInt(),
            resources.displayMetrics.heightPixels,
            minHeight = 320
        )
        val h = resolveSize(desiredH, heightMeasureSpec)
        setMeasuredDimension(w, h)
    }

    private fun x(nx: Float) = ox + nx * drawW
    private fun y(ny: Float) = oy + ny * drawH
    private fun r(nr: Float) = nr * min(drawW, drawH)

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(Color.WHITE)

        val aspect = OpticsLogic.DIAGRAM_ASPECT
        if (width.toFloat() / height.coerceAtLeast(1) > aspect) {
            drawH = height.toFloat()
            drawW = drawH * aspect
        } else {
            drawW = width.toFloat()
            drawH = drawW / aspect
        }
        ox = (width - drawW) * 0.5f
        oy = (height - drawH) * 0.5f

        canvas.save()
        canvas.translate(panX, panY)
        canvas.scale(zoomScale, zoomScale, width * 0.5f, height * 0.5f)

        eyeBitmap?.let { bmp ->
            dstRect.set(ox, oy, ox + drawW, oy + drawH)
            canvas.drawBitmap(bmp, null, dstRect, bitmapPaint)
        }

        if (showLightRays) {
            drawLightRaysOverlay(canvas)
        }

        val activeId = quizHighlightPart ?: selectedPart
        if (activeId != null) {
            val isQuiz = quizHighlightPart != null
            val ringColor = when {
                isQuiz && quizHighlightCorrect -> 0xFF16A34A.toInt()
                isQuiz && !quizHighlightCorrect -> 0xFFDC2626.toInt()
                else -> 0xFF0284C7.toInt()
            }
            drawHighlightAnchor(canvas, activeId, ringColor)
        }

        if (showLabels) {
            drawLandmarksAndLabels(canvas)
        }

        canvas.restore()
    }

    private fun drawLightRaysOverlay(canvas: Canvas) {
        strokePaint.color = 0xFF16A34A.toInt()
        strokePaint.strokeWidth = r(0.011f)
        canvas.drawLine(x(0.045f), y(0.585f), x(0.045f), y(0.415f), strokePaint)
        canvas.drawLine(x(0.045f), y(0.415f), x(0.033f), y(0.445f), strokePaint)
        canvas.drawLine(x(0.045f), y(0.415f), x(0.057f), y(0.445f), strokePaint)

        strokePaint.color = 0xFFD97706.toInt()
        strokePaint.strokeWidth = r(0.007f)

        path.reset()
        path.moveTo(x(0.045f), y(0.415f))
        path.lineTo(x(0.163f), y(0.455f))
        path.lineTo(x(0.315f), y(0.460f))
        path.lineTo(x(0.753f), y(0.542f))
        canvas.drawPath(path, strokePaint)

        path.reset()
        path.moveTo(x(0.045f), y(0.585f))
        path.lineTo(x(0.163f), y(0.545f))
        path.lineTo(x(0.315f), y(0.540f))
        path.lineTo(x(0.753f), y(0.458f))
        canvas.drawPath(path, strokePaint)

        val t = animPhase
        paint.style = Paint.Style.FILL
        paint.color = 0xFFF59E0B.toInt()
        val px = 0.045f + t * (0.753f - 0.045f)
        val pyTop = if (px < 0.315f) {
            0.415f + ((px - 0.045f) / 0.270f) * 0.045f
        } else {
            0.460f + ((px - 0.315f) / 0.438f) * 0.082f
        }
        val pyBot = if (px < 0.315f) {
            0.585f - ((px - 0.045f) / 0.270f) * 0.045f
        } else {
            0.540f - ((px - 0.315f) / 0.438f) * 0.082f
        }
        canvas.drawCircle(x(px), y(pyTop), r(0.012f), paint)
        canvas.drawCircle(x(px), y(pyBot), r(0.012f), paint)

        strokePaint.color = 0xFF16A34A.toInt()
        strokePaint.strokeWidth = r(0.009f)
        canvas.drawLine(x(0.753f), y(0.458f), x(0.753f), y(0.542f), strokePaint)
        canvas.drawLine(x(0.753f), y(0.542f), x(0.742f), y(0.518f), strokePaint)
        canvas.drawLine(x(0.753f), y(0.542f), x(0.764f), y(0.518f), strokePaint)

        paint.color = 0xFF9333EA.toInt()
        val nx = 0.740f + t * 0.165f
        val ny = 0.598f + t * 0.078f
        canvas.drawCircle(x(nx), y(ny), r(0.014f), paint)
    }

    private fun drawLandmarksAndLabels(canvas: Canvas) {
        val cat = highlightCategory
        for (part in EyeData.parts) {
            val matches = cat == null || part.layerTags.contains(cat)
            if (!matches) continue

            val (ax, ay) = OpticsLogic.partAnchor(part.id)
            val isSelected = part.id == selectedPart
            val pinRadius = r(if (isSelected) 0.017f else if (cat != null) 0.015f else 0.011f)

            paint.style = Paint.Style.FILL
            paint.color = if (isSelected) 0xFF0284C7.toInt() else 0xFFFFFFFF.toInt()
            canvas.drawCircle(x(ax), y(ay), pinRadius, paint)

            strokePaint.color = if (isSelected) 0xFFFFFFFF.toInt() else 0xFF0F172A.toInt()
            strokePaint.strokeWidth = r(0.005f)
            canvas.drawCircle(x(ax), y(ay), pinRadius, strokePaint)

            if (cat != null && !isSelected) {
                strokePaint.color = 0xFF0284C7.toInt()
                strokePaint.strokeWidth = r(0.005f)
                canvas.drawCircle(x(ax), y(ay), pinRadius * 1.55f, strokePaint)
            }
        }

        if (selectedPart == EyePartId.ANEXE) {
            for ((sx, sy, subLabel) in OpticsLogic.annexSubAnchors) {
                paint.style = Paint.Style.FILL
                paint.color = 0xFFF43F5E.toInt()
                canvas.drawCircle(x(sx), y(sy), r(0.013f), paint)
                strokePaint.color = Color.WHITE
                strokePaint.strokeWidth = r(0.004f)
                canvas.drawCircle(x(sx), y(sy), r(0.013f), strokePaint)
                drawSmallTag(canvas, subLabel, sx, sy)
            }
        }

        selectedPart?.let { partId ->
            val part = EyeData.partById(partId)
            val title = if (partId == EyePartId.ANEXE) "Mușchi superior (Anexe)" else part.name
            val (ax, ay) = OpticsLogic.partAnchor(partId)
            drawLabelPill(canvas, title, ax, ay)
        }
    }

    private fun drawHighlightAnchor(canvas: Canvas, id: EyePartId, color: Int) {
        val (ax, ay) = OpticsLogic.partAnchor(id)
        val pulse = 1f + 0.16f * sin(animPhase * Math.PI * 2.0).toFloat()
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(42, Color.red(color), Color.green(color), Color.blue(color))
        canvas.drawCircle(x(ax), y(ay), r(0.044f * pulse), paint)

        strokePaint.color = color
        strokePaint.strokeWidth = r(0.009f)
        canvas.drawCircle(x(ax), y(ay), r(0.038f * pulse), strokePaint)
    }

    private fun drawSmallTag(canvas: Canvas, label: String, ax: Float, ay: Float) {
        textPaint.textSize = (r(0.027f) / zoomScale.coerceAtMost(1.5f)).coerceIn(18f, 28f)
        val tw = textPaint.measureText(label)
        val pad = r(0.018f)
        val bw = tw + pad * 2f
        val bh = textPaint.textSize * 1.55f
        val cx = x(ax).coerceIn(bw * 0.5f + 8f, width - bw * 0.5f - 8f)
        val cy = if (ay > 0.5f) y(ay) - r(0.048f) else y(ay) + r(0.052f)

        rectF.set(cx - bw * 0.5f, cy - bh * 0.5f, cx + bw * 0.5f, cy + bh * 0.5f)
        paint.style = Paint.Style.FILL
        paint.color = 0xDD881337.toInt()
        canvas.drawRoundRect(rectF, bh * 0.5f, bh * 0.5f, paint)
        textPaint.color = Color.WHITE
        val baseline = cy - (textPaint.descent() + textPaint.ascent()) * 0.5f
        canvas.drawText(label, cx, baseline, textPaint)
    }

    private fun drawLabelPill(canvas: Canvas, title: String, ax: Float, ay: Float) {
        textPaint.textSize = (r(0.036f) / zoomScale.coerceAtMost(1.45f)).coerceIn(24f, 38f)
        val padX = r(0.028f)
        val textW = textPaint.measureText(title)
        val boxW = textW + padX * 2f
        val boxH = textPaint.textSize * 1.70f

        var cx = x(ax)
        var cy = y(ay) - r(0.082f)
        if (cy - boxH * 0.5f < 8f) cy = y(ay) + r(0.085f)
        cx = cx.coerceIn(boxW * 0.5f + 10f, width - boxW * 0.5f - 10f)

        // Leader line from pin to pill
        strokePaint.color = 0xFF0284C7.toInt()
        strokePaint.strokeWidth = r(0.005f)
        canvas.drawLine(x(ax), y(ay), cx, cy, strokePaint)

        rectF.set(cx - boxW * 0.5f, cy - boxH * 0.5f, cx + boxW * 0.5f, cy + boxH * 0.5f)
        paint.style = Paint.Style.FILL
        paint.color = 0xF00F172A.toInt()
        canvas.drawRoundRect(rectF, boxH * 0.5f, boxH * 0.5f, paint)
        strokePaint.color = 0xFF38BDF8.toInt()
        strokePaint.strokeWidth = r(0.006f)
        canvas.drawRoundRect(rectF, boxH * 0.5f, boxH * 0.5f, strokePaint)

        textPaint.color = Color.WHITE
        val baseline = cy - (textPaint.descent() + textPaint.ascent()) * 0.5f
        canvas.drawText(title, cx, baseline, textPaint)
    }

    private fun screenToNormalized(sx: Float, sy: Float): Pair<Float, Float> {
        val cx = width * 0.5f
        val cy = height * 0.5f
        val contentX = (sx - panX - cx) / zoomScale + cx
        val contentY = (sy - panY - cy) / zoomScale + cy
        return ((contentX - ox) / drawW) to ((contentY - oy) / drawH)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.pointerCount > 1 || zoomScale > 1.03f) {
            parent?.requestDisallowInterceptTouchEvent(true)
        }
        scaleDetector.onTouchEvent(event)
        gestureDetector.onTouchEvent(event)

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
                lastTouchX = event.x
                lastTouchY = event.y
                wasMultiTouch = false
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                wasMultiTouch = true
            }
            MotionEvent.ACTION_MOVE -> {
                if (!scaleDetector.isInProgress && event.pointerCount == 1 && zoomScale > 1.03f) {
                    panX += event.x - lastTouchX
                    panY += event.y - lastTouchY
                    clampPan()
                    invalidate()
                }
                lastTouchX = event.x
                lastTouchY = event.y
            }
            MotionEvent.ACTION_UP -> {
                val moved = hypot(event.x - downX, event.y - downY)
                if (!wasMultiTouch && moved <= touchSlop * 1.4f) {
                    val (nx, ny) = screenToNormalized(event.x, event.y)
                    val tapped = OpticsLogic.hitTestNormalized(nx, ny)
                    if (onTapCoordinates != null) {
                        performClick()
                        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        onTapCoordinates?.invoke(nx, ny, tapped)
                        return true
                    }
                    if (tapped != null) {
                        performClick()
                        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        onPartTapped?.invoke(tapped)
                        return true
                    }
                }
            }
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }
}

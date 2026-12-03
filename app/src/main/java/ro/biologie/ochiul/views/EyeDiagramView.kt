package ro.biologie.ochiul.views

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.graphics.drawable.BitmapDrawable
import android.util.AttributeSet
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.animation.LinearInterpolator
import androidx.core.content.ContextCompat
import ro.biologie.ochiul.R
import ro.biologie.ochiul.data.EyeCategory
import ro.biologie.ochiul.data.EyeData
import ro.biologie.ochiul.data.EyePartId
import ro.biologie.ochiul.data.OpticsLogic
import kotlin.math.min
import kotlin.math.sin

/**
 * Interactive medical-textbook sagittal cross-section of the human eye.
 * Renders the detailed illustration with crisp native Canvas overlays for pins,
 * layer filtering, animated light rays, and quiz feedback.
 */
class EyeDiagramView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var selectedPart: EyePartId? = null
        set(value) {
            field = value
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
    var quizHighlightCorrect: Boolean = true

    var onPartTapped: ((EyePartId) -> Unit)? = null
    var onTapCoordinates: ((nx: Float, ny: Float, directHit: EyePartId?) -> Unit)? = null

    private val eyeBitmap: Bitmap? by lazy {
        (ContextCompat.getDrawable(context, R.drawable.eye_anatomy_diagram) as? BitmapDrawable)?.bitmap
    }

    private var ox = 0f
    private var oy = 0f
    private var drawW = 1f
    private var drawH = 1f
    private var animPhase = 0f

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

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        updateAnimatorState()
    }

    override fun onDetachedFromWindow() {
        pulseAnimator.cancel()
        super.onDetachedFromWindow()
    }

    private fun updateAnimatorState() {
        if (isAttachedToWindow && showLightRays) {
            if (!pulseAnimator.isRunning) pulseAnimator.start()
        } else {
            pulseAnimator.cancel()
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val desiredH = (w / OpticsLogic.DIAGRAM_ASPECT).toInt().coerceAtLeast(360)
        val h = resolveSize(desiredH, heightMeasureSpec)
        setMeasuredDimension(w, h)
    }

    private fun x(nx: Float) = ox + nx * drawW
    private fun y(ny: Float) = oy + ny * drawH
    private fun r(nr: Float) = nr * min(drawW, drawH)

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(Color.WHITE)

        // Aspect-fit 1200x896 illustration inside view bounds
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

        eyeBitmap?.let { bmp ->
            dstRect.set(ox, oy, ox + drawW, oy + drawH)
            canvas.drawBitmap(bmp, null, dstRect, bitmapPaint)
        }

        if (showLightRays) {
            drawLightRaysOverlay(canvas)
        }

        if (showLabels) {
            drawLandmarksAndLabels(canvas)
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
    }

    private fun drawLightRaysOverlay(canvas: Canvas) {
        // Upright green object arrow at far left
        strokePaint.color = 0xFF16A34A.toInt()
        strokePaint.strokeWidth = r(0.011f)
        canvas.drawLine(x(0.045f), y(0.585f), x(0.045f), y(0.415f), strokePaint)
        canvas.drawLine(x(0.045f), y(0.415f), x(0.033f), y(0.445f), strokePaint)
        canvas.drawLine(x(0.045f), y(0.415f), x(0.057f), y(0.445f), strokePaint)

        // Refracting light rays: object -> cornea -> pupil -> lens -> crossing -> macula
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

        // Animated glowing photons moving along rays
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

        // Inverted image arrow on retina/macula
        strokePaint.color = 0xFF16A34A.toInt()
        strokePaint.strokeWidth = r(0.009f)
        canvas.drawLine(x(0.753f), y(0.458f), x(0.753f), y(0.542f), strokePaint)
        canvas.drawLine(x(0.753f), y(0.542f), x(0.742f), y(0.518f), strokePaint)
        canvas.drawLine(x(0.753f), y(0.542f), x(0.764f), y(0.518f), strokePaint)

        // Animated nerve impulse along optic nerve toward brain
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

        selectedPart?.let { partId ->
            val part = EyeData.partById(partId)
            val (ax, ay) = OpticsLogic.partAnchor(partId)
            drawLabelPill(canvas, part.name, ax, ay)
        }
    }

    private fun drawHighlightAnchor(canvas: Canvas, id: EyePartId, color: Int) {
        val (ax, ay) = OpticsLogic.partAnchor(id)
        val pulse = 1f + 0.15f * sin(animPhase * Math.PI * 2.0).toFloat()
        strokePaint.color = color
        strokePaint.strokeWidth = r(0.010f)
        canvas.drawCircle(x(ax), y(ay), r(0.040f * pulse), strokePaint)
    }

    private fun drawLabelPill(canvas: Canvas, title: String, ax: Float, ay: Float) {
        textPaint.textSize = r(0.038f).coerceIn(26f, 40f)
        val padX = r(0.030f)
        val textW = textPaint.measureText(title)
        val boxW = textW + padX * 2f
        val boxH = textPaint.textSize * 1.72f

        var cx = x(ax)
        var cy = y(ay) - r(0.078f)
        if (cy - boxH * 0.5f < 8f) cy = y(ay) + r(0.082f)
        cx = cx.coerceIn(boxW * 0.5f + 12f, width - boxW * 0.5f - 12f)

        rectF.set(cx - boxW * 0.5f, cy - boxH * 0.5f, cx + boxW * 0.5f, cy + boxH * 0.5f)
        paint.style = Paint.Style.FILL
        paint.color = 0xEB0F172A.toInt()
        canvas.drawRoundRect(rectF, boxH * 0.5f, boxH * 0.5f, paint)
        strokePaint.color = 0xFF38BDF8.toInt()
        strokePaint.strokeWidth = r(0.006f)
        canvas.drawRoundRect(rectF, boxH * 0.5f, boxH * 0.5f, strokePaint)

        textPaint.color = Color.WHITE
        val baseline = cy - (textPaint.descent() + textPaint.ascent()) * 0.5f
        canvas.drawText(title, cx, baseline, textPaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_UP) {
            val nx = (event.x - ox) / drawW
            val ny = (event.y - oy) / drawH
            val tapped = OpticsLogic.hitTestNormalized(nx, ny)
            if (onTapCoordinates != null) {
                performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                onTapCoordinates?.invoke(nx, ny, tapped)
                return true
            }
            if (tapped != null) {
                performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                onPartTapped?.invoke(tapped)
                return true
            }
        }
        return true
    }
}

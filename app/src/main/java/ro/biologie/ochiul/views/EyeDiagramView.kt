package ro.biologie.ochiul.views

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.animation.LinearInterpolator
import ro.biologie.ochiul.data.EyeCategory
import ro.biologie.ochiul.data.EyeData
import ro.biologie.ochiul.data.EyePartId
import ro.biologie.ochiul.data.OpticsLogic
import kotlin.math.min
import kotlin.math.sin

/**
 * Interactive sagittal cross-section of the human eye drawn natively with Canvas.
 * Supports exploration mode (labels, layer filters, animated light rays) and quiz pinpoint mode.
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

    private var ox = 0f
    private var oy = 0f
    private var size = 1f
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
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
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
        val desiredH = (w * 0.84f).toInt().coerceAtLeast(420)
        val h = resolveSize(desiredH, heightMeasureSpec)
        setMeasuredDimension(w, h)
    }

    private fun x(nx: Float) = ox + nx * size
    private fun y(ny: Float) = oy + ny * size
    private fun r(nr: Float) = nr * size

    private fun partAlpha(id: EyePartId): Int {
        val cat = highlightCategory ?: return 255
        val matches = EyeData.partById(id).layerTags.contains(cat)
        return if (matches) 255 else 75
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        size = min(width * 0.96f, height * 0.98f)
        ox = (width - size) * 0.5f
        oy = (height - size) * 0.5f

        // Deep lab background with subtle radial spotlight
        canvas.drawColor(0xFF0F172A.toInt())
        paint.style = Paint.Style.FILL
        paint.shader = RadialGradient(
            x(0.45f), y(0.50f), r(0.58f),
            0xFF1E293B.toInt(), 0xFF0F172A.toInt(), Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        paint.shader = null

        drawAnnexes(canvas)
        drawOpticNerve(canvas)
        drawVitreous(canvas)
        drawAqueous(canvas)
        drawThreeTunics(canvas)
        drawMaculaAndBlindSpot(canvas)
        drawCiliaryAndZonules(canvas)
        drawLens(canvas)
        drawIrisAndPupil(canvas)
        drawCornea(canvas)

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
                isQuiz && quizHighlightCorrect -> 0xFF22C55E.toInt()
                isQuiz && !quizHighlightCorrect -> 0xFFEF4444.toInt()
                else -> 0xFF38BDF8.toInt()
            }
            drawHighlightAnchor(canvas, activeId, ringColor)
        }
    }

    private fun drawAnnexes(canvas: Canvas) {
        val alpha = partAlpha(EyePartId.ANEXE)
        // Superior and inferior extrinsic muscles
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(alpha, 244, 63, 94)

        path.reset()
        path.moveTo(x(0.43f), y(0.165f))
        path.quadTo(x(0.60f), y(0.115f), x(0.79f), y(0.105f))
        path.lineTo(x(0.79f), y(0.162f))
        path.quadTo(x(0.60f), y(0.172f), x(0.46f), y(0.195f))
        path.close()
        canvas.drawPath(path, paint)

        path.reset()
        path.moveTo(x(0.43f), y(0.835f))
        path.quadTo(x(0.60f), y(0.885f), x(0.79f), y(0.895f))
        path.lineTo(x(0.79f), y(0.838f))
        path.quadTo(x(0.60f), y(0.828f), x(0.46f), y(0.805f))
        path.close()
        canvas.drawPath(path, paint)

        // Striations on muscles
        strokePaint.color = Color.argb((alpha * 0.55f).toInt(), 255, 228, 230)
        strokePaint.strokeWidth = r(0.004f)
        for (i in 0..4) {
            val sx = 0.52f + i * 0.055f
            canvas.drawLine(x(sx), y(0.125f), x(sx + 0.02f), y(0.170f), strokePaint)
            canvas.drawLine(x(sx), y(0.875f), x(sx + 0.02f), y(0.830f), strokePaint)
        }

        // Upper & lower eyelids + eyelashes + small tear gland droplet at front
        strokePaint.color = Color.argb(alpha, 253, 164, 175)
        strokePaint.strokeWidth = r(0.014f)
        path.reset()
        path.moveTo(x(0.205f), y(0.265f))
        path.quadTo(x(0.11f), y(0.24f), x(0.085f), y(0.32f))
        canvas.drawPath(path, strokePaint)

        path.reset()
        path.moveTo(x(0.205f), y(0.735f))
        path.quadTo(x(0.11f), y(0.76f), x(0.085f), y(0.68f))
        canvas.drawPath(path, strokePaint)

        // Eyelashes
        strokePaint.strokeWidth = r(0.006f)
        strokePaint.color = Color.argb(alpha, 226, 232, 240)
        canvas.drawLine(x(0.085f), y(0.32f), x(0.048f), y(0.28f), strokePaint)
        canvas.drawLine(x(0.095f), y(0.29f), x(0.058f), y(0.25f), strokePaint)
        canvas.drawLine(x(0.085f), y(0.68f), x(0.048f), y(0.72f), strokePaint)

        // Lacrimal gland droplet hint
        paint.color = Color.argb(alpha, 56, 189, 248)
        canvas.drawCircle(x(0.135f), y(0.205f), r(0.017f), paint)
    }

    private fun drawOpticNerve(canvas: Canvas) {
        val alpha = partAlpha(EyePartId.NERV_OPTIC)
        // Outer dural/scleral sheath
        strokePaint.color = Color.argb(alpha, 203, 213, 225)
        strokePaint.strokeWidth = r(0.086f)
        canvas.drawLine(x(0.72f), y(0.618f), x(0.95f), y(0.690f), strokePaint)

        // Inner nerve bundle
        strokePaint.color = Color.argb(alpha, 168, 85, 247)
        strokePaint.strokeWidth = r(0.056f)
        canvas.drawLine(x(0.715f), y(0.618f), x(0.95f), y(0.690f), strokePaint)

        // Fiber lines
        strokePaint.color = Color.argb((alpha * 0.85f).toInt(), 250, 204, 21)
        strokePaint.strokeWidth = r(0.005f)
        canvas.drawLine(x(0.72f), y(0.604f), x(0.95f), y(0.676f), strokePaint)
        canvas.drawLine(x(0.72f), y(0.618f), x(0.95f), y(0.690f), strokePaint)
        canvas.drawLine(x(0.72f), y(0.632f), x(0.95f), y(0.704f), strokePaint)
    }

    private fun drawVitreous(canvas: Canvas) {
        val alpha = partAlpha(EyePartId.UMOARE_VITROASA)
        paint.style = Paint.Style.FILL
        paint.shader = RadialGradient(
            x(0.49f), y(0.50f), r(0.27f),
            Color.argb((alpha * 0.36f).toInt(), 56, 189, 248),
            Color.argb((alpha * 0.16f).toInt(), 30, 58, 138),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(x(OpticsLogic.EYE_CX), y(OpticsLogic.EYE_CY), r(0.252f), paint)
        paint.shader = null
    }

    private fun drawAqueous(canvas: Canvas) {
        val alpha = partAlpha(EyePartId.UMOARE_APOASA)
        paint.style = Paint.Style.FILL
        paint.color = Color.argb((alpha * 0.34f).toInt(), 103, 232, 249)
        path.reset()
        rectF.set(
            x(0.33f - 0.215f), y(0.50f - 0.215f),
            x(0.33f + 0.215f), y(0.50f + 0.215f)
        )
        path.arcTo(rectF, 122f, 116f, true)
        path.lineTo(x(0.235f), y(0.31f))
        path.lineTo(x(0.235f), y(0.69f))
        path.close()
        canvas.drawPath(path, paint)
    }

    private fun drawThreeTunics(canvas: Canvas) {
        // 1. Sclerotica (outer fibrous coat)
        strokePaint.color = Color.argb(partAlpha(EyePartId.SCLEROTICA), 226, 232, 240)
        strokePaint.strokeWidth = r(0.036f)
        drawTunicArc(canvas, 0.328f, -144f, 288f)

        // 2. Coroida (middle vascular coat)
        val choroidAlpha = partAlpha(EyePartId.COROIDA)
        strokePaint.color = Color.argb(choroidAlpha, 225, 29, 72)
        strokePaint.strokeWidth = r(0.030f)
        drawTunicArc(canvas, 0.294f, -144f, 288f)

        // Tiny blood vessels along choroid to signify vascular layer
        strokePaint.color = Color.argb((choroidAlpha * 0.65f).toInt(), 254, 205, 211)
        strokePaint.strokeWidth = r(0.004f)
        drawTunicArc(canvas, 0.294f, -120f, 95f)
        drawTunicArc(canvas, 0.294f, 45f, 80f)

        // 3. Retina (inner nervous coat) — leaves subtle gap at blind spot (~25 deg below axis)
        val retinaAlpha = partAlpha(EyePartId.RETINA)
        strokePaint.color = Color.argb(retinaAlpha, 245, 158, 11)
        strokePaint.strokeWidth = r(0.024f)
        drawTunicArc(canvas, 0.264f, -135f, 152f)
        drawTunicArc(canvas, 0.264f, 34f, 101f)
    }

    private fun drawTunicArc(canvas: Canvas, radiusNorm: Float, startDeg: Float, sweepDeg: Float) {
        val rad = r(radiusNorm)
        rectF.set(
            x(OpticsLogic.EYE_CX) - rad,
            y(OpticsLogic.EYE_CY) - rad,
            x(OpticsLogic.EYE_CX) + rad,
            y(OpticsLogic.EYE_CY) + rad
        )
        canvas.drawArc(rectF, startDeg, sweepDeg, false, strokePaint)
    }

    private fun drawMaculaAndBlindSpot(canvas: Canvas) {
        // Pata galbena (Macula) at optical axis
        val maculaAlpha = partAlpha(EyePartId.PATA_GALBENA)
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(maculaAlpha, 254, 240, 138)
        canvas.drawOval(
            x(0.715f), y(0.466f),
            x(0.752f), y(0.534f),
            paint
        )
        strokePaint.color = Color.argb(maculaAlpha, 234, 179, 8)
        strokePaint.strokeWidth = r(0.006f)
        canvas.drawOval(
            x(0.715f), y(0.466f),
            x(0.752f), y(0.534f),
            strokePaint
        )

        // Pata oarba where optic nerve exits
        val blindAlpha = partAlpha(EyePartId.PATA_OARBA)
        paint.color = Color.argb(blindAlpha, 168, 85, 247)
        canvas.drawCircle(x(0.708f), y(0.618f), r(0.022f), paint)
        strokePaint.color = Color.argb(blindAlpha, 243, 232, 255)
        strokePaint.strokeWidth = r(0.005f)
        canvas.drawCircle(x(0.708f), y(0.618f), r(0.026f), strokePaint)
    }

    private fun drawCiliaryAndZonules(canvas: Canvas) {
        val ciliaryAlpha = partAlpha(EyePartId.CORP_CILIAR)
        // Suspensory ligaments (zonula)
        strokePaint.color = Color.argb((ciliaryAlpha * 0.7f).toInt(), 203, 213, 225)
        strokePaint.strokeWidth = r(0.004f)
        for (i in -1..1) {
            canvas.drawLine(x(0.242f), y(0.320f + i * 0.012f), x(0.282f), y(0.395f), strokePaint)
            canvas.drawLine(x(0.242f), y(0.680f + i * 0.012f), x(0.282f), y(0.605f), strokePaint)
        }

        // Ciliary body muscular wedges
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(ciliaryAlpha, 251, 113, 133)
        canvas.drawOval(x(0.205f), y(0.275f), x(0.268f), y(0.340f), paint)
        canvas.drawOval(x(0.205f), y(0.660f), x(0.268f), y(0.725f), paint)
    }

    private fun drawLens(canvas: Canvas) {
        val alpha = partAlpha(EyePartId.CRISTALIN)
        path.reset()
        path.moveTo(x(0.282f), y(0.390f))
        path.cubicTo(x(0.342f), y(0.425f), x(0.342f), y(0.575f), x(0.282f), y(0.610f))
        path.cubicTo(x(0.222f), y(0.575f), x(0.222f), y(0.425f), x(0.282f), y(0.390f))
        path.close()

        paint.style = Paint.Style.FILL
        paint.shader = LinearGradient(
            x(0.235f), y(0.40f), x(0.325f), y(0.60f),
            Color.argb((alpha * 0.85f).toInt(), 186, 230, 253),
            Color.argb((alpha * 0.65f).toInt(), 56, 189, 248),
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(path, paint)
        paint.shader = null

        strokePaint.color = Color.argb(alpha, 224, 242, 254)
        strokePaint.strokeWidth = r(0.008f)
        canvas.drawPath(path, strokePaint)
    }

    private fun drawIrisAndPupil(canvas: Canvas) {
        val irisAlpha = partAlpha(EyePartId.IRIS)
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(irisAlpha, 14, 165, 233)
        canvas.drawRoundRect(
            x(0.188f), y(0.320f), x(0.220f), y(0.440f),
            r(0.015f), r(0.015f), paint
        )
        canvas.drawRoundRect(
            x(0.188f), y(0.560f), x(0.220f), y(0.680f),
            r(0.015f), r(0.015f), paint
        )

        // Iris muscle highlights
        strokePaint.color = Color.argb(irisAlpha, 125, 211, 252)
        strokePaint.strokeWidth = r(0.005f)
        canvas.drawLine(x(0.204f), y(0.335f), x(0.204f), y(0.425f), strokePaint)
        canvas.drawLine(x(0.204f), y(0.575f), x(0.204f), y(0.665f), strokePaint)

        // Pupil aperture
        val pupilAlpha = partAlpha(EyePartId.PUPILA)
        paint.color = Color.argb((pupilAlpha * 0.85f).toInt(), 2, 6, 23)
        canvas.drawRoundRect(
            x(0.192f), y(0.445f), x(0.216f), y(0.555f),
            r(0.01f), r(0.01f), paint
        )
        strokePaint.color = Color.argb((pupilAlpha * 0.8f).toInt(), 148, 163, 184)
        strokePaint.strokeWidth = r(0.004f)
        strokePaint.pathEffect = DashPathEffect(floatArrayOf(r(0.012f), r(0.010f)), 0f)
        canvas.drawRect(x(0.188f), y(0.445f), x(0.220f), y(0.555f), strokePaint)
        strokePaint.pathEffect = null
    }

    private fun drawCornea(canvas: Canvas) {
        val alpha = partAlpha(EyePartId.CORNEEA)
        val rad = r(0.225f)
        rectF.set(
            x(0.33f) - rad, y(0.50f) - rad,
            x(0.33f) + rad, y(0.50f) + rad
        )
        strokePaint.color = Color.argb(alpha, 56, 189, 248)
        strokePaint.strokeWidth = r(0.024f)
        canvas.drawArc(rectF, 122.3f, 115.4f, false, strokePaint)

        // Specular highlight
        strokePaint.color = Color.argb((alpha * 0.8f).toInt(), 224, 242, 254)
        strokePaint.strokeWidth = r(0.007f)
        canvas.drawArc(rectF, 150f, 55f, false, strokePaint)
    }

    private fun drawLightRaysOverlay(canvas: Canvas) {
        // Upright object arrow on left
        strokePaint.color = 0xFF4ADE80.toInt()
        strokePaint.strokeWidth = r(0.010f)
        canvas.drawLine(x(0.032f), y(0.56f), x(0.032f), y(0.42f), strokePaint)
        canvas.drawLine(x(0.032f), y(0.42f), x(0.020f), y(0.445f), strokePaint)
        canvas.drawLine(x(0.032f), y(0.42f), x(0.044f), y(0.445f), strokePaint)

        // Converging & crossing rays onto macula
        strokePaint.color = 0xCCFACC15.toInt()
        strokePaint.strokeWidth = r(0.006f)
        // Top ray -> refracts through lens -> hits bottom of inverted image
        path.reset()
        path.moveTo(x(0.032f), y(0.42f))
        path.lineTo(x(0.12f), y(0.445f))
        path.lineTo(x(0.282f), y(0.455f))
        path.lineTo(x(0.730f), y(0.540f))
        canvas.drawPath(path, strokePaint)

        // Bottom ray -> refracts through lens -> hits top of inverted image
        path.reset()
        path.moveTo(x(0.032f), y(0.56f))
        path.lineTo(x(0.12f), y(0.545f))
        path.lineTo(x(0.282f), y(0.540f))
        path.lineTo(x(0.730f), y(0.460f))
        canvas.drawPath(path, strokePaint)

        // Animated photon pulses moving along rays
        val t = animPhase
        paint.style = Paint.Style.FILL
        paint.color = 0xFFFEF08A.toInt()
        val px = 0.032f + t * (0.730f - 0.032f)
        val pyTop = if (px < 0.282f) {
            0.42f + ((px - 0.032f) / 0.25f) * 0.035f
        } else {
            0.455f + ((px - 0.282f) / 0.448f) * 0.085f
        }
        val pyBot = if (px < 0.282f) {
            0.56f - ((px - 0.032f) / 0.25f) * 0.020f
        } else {
            0.540f - ((px - 0.282f) / 0.448f) * 0.080f
        }
        canvas.drawCircle(x(px), y(pyTop), r(0.011f), paint)
        canvas.drawCircle(x(px), y(pyBot), r(0.011f), paint)

        // Inverted image arrow on retina
        strokePaint.color = 0xFF4ADE80.toInt()
        strokePaint.strokeWidth = r(0.008f)
        canvas.drawLine(x(0.730f), y(0.460f), x(0.730f), y(0.540f), strokePaint)
        canvas.drawLine(x(0.730f), y(0.540f), x(0.719f), y(0.520f), strokePaint)
        canvas.drawLine(x(0.730f), y(0.540f), x(0.741f), y(0.520f), strokePaint)

        // Animated nerve impulse along optic nerve
        paint.color = 0xFFE879F9.toInt()
        val nx = 0.72f + t * 0.23f
        val ny = 0.618f + t * 0.072f
        canvas.drawCircle(x(nx), y(ny), r(0.012f), paint)
    }

    private fun drawLandmarksAndLabels(canvas: Canvas) {
        // Subtle clickable landmark dots so 7th graders know every layer is interactive
        for (part in EyeData.parts) {
            if (highlightCategory != null && !part.layerTags.contains(highlightCategory)) continue
            val (ax, ay) = OpticsLogic.partAnchor(part.id)
            val isSelected = part.id == selectedPart
            paint.style = Paint.Style.FILL
            paint.color = if (isSelected) 0xFFFFFFFF.toInt() else part.accentColor
            canvas.drawCircle(x(ax), y(ay), r(if (isSelected) 0.014f else 0.009f), paint)
            strokePaint.color = 0xCC0F172A.toInt()
            strokePaint.strokeWidth = r(0.004f)
            canvas.drawCircle(x(ax), y(ay), r(if (isSelected) 0.014f else 0.009f), strokePaint)
        }

        // Draw crisp label pill for currently selected part
        selectedPart?.let { partId ->
            val part = EyeData.partById(partId)
            val (ax, ay) = OpticsLogic.partAnchor(partId)
            drawLabelPill(canvas, part.name, ax, ay)
        }
    }

    private fun drawHighlightAnchor(canvas: Canvas, id: EyePartId, color: Int) {
        val (ax, ay) = OpticsLogic.partAnchor(id)
        val pulse = 1f + 0.16f * sin(animPhase * Math.PI * 2.0).toFloat()
        strokePaint.color = color
        strokePaint.strokeWidth = r(0.009f)
        canvas.drawCircle(x(ax), y(ay), r(0.038f * pulse), strokePaint)
    }

    private fun drawLabelPill(canvas: Canvas, title: String, ax: Float, ay: Float) {
        textPaint.textSize = r(0.036f).coerceAtLeast(24f)
        val padX = r(0.028f)
        val textW = textPaint.measureText(title)
        val boxW = textW + padX * 2f
        val boxH = textPaint.textSize * 1.75f

        var cx = x(ax)
        var cy = y(ay) - r(0.068f)
        if (cy - boxH * 0.5f < 8f) cy = y(ay) + r(0.075f)
        cx = cx.coerceIn(boxW * 0.5f + 12f, width - boxW * 0.5f - 12f)

        rectF.set(cx - boxW * 0.5f, cy - boxH * 0.5f, cx + boxW * 0.5f, cy + boxH * 0.5f)
        paint.style = Paint.Style.FILL
        paint.color = 0xEE020617.toInt()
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
            val nx = (event.x - ox) / size
            val ny = (event.y - oy) / size
            val tapped = OpticsLogic.hitTestNormalized(nx, ny)
            if (tapped != null) {
                performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                onPartTapped?.invoke(tapped)
                return true
            }
        }
        return true
    }
}

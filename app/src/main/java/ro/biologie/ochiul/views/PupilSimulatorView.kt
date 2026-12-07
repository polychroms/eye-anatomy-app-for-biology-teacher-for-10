package ro.biologie.ochiul.views

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.animation.DecelerateInterpolator
import ro.biologie.ochiul.data.OpticsLogic
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Interactive front-view eye demonstrating the pupillary light reflex, iris muscles,
 * and tap-to-flash camera reflex exam.
 */
class PupilSimulatorView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var brightness01: Float = 0.5f
        set(value) {
            field = value.coerceIn(0f, 1f)
            invalidate()
        }

    var irisColor: Int = 0xFF0EA5E9.toInt()
        set(value) {
            field = value
            irisShader = null
            invalidate()
        }

    var onFlashTriggered: (() -> Unit)? = null

    private var flashBoost: Float = 0f
    private var flashAnimator: ValueAnimator? = null
    private var scleraShader: RadialGradient? = null
    private var irisShader: RadialGradient? = null

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val path = Path()

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        scleraShader = null
        irisShader = null
    }

    fun triggerFlash() {
        flashAnimator?.cancel()
        flashAnimator = ValueAnimator.ofFloat(1f, 0f).apply {
            duration = 1650L
            interpolator = DecelerateInterpolator(1.8f)
            addUpdateListener {
                flashBoost = it.animatedValue as Float
                invalidate()
            }
            start()
        }
        onFlashTriggered?.invoke()
    }

    override fun onDetachedFromWindow() {
        flashAnimator?.cancel()
        super.onDetachedFromWindow()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val desiredH = OpticsLogic.cappedCanvasHeight(
            (w * 0.64f).toInt(),
            resources.displayMetrics.heightPixels,
            minHeight = 280
        )
        val h = resolveSize(desiredH, heightMeasureSpec)
        setMeasuredDimension(w, h)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val effectiveLight = max(brightness01, (brightness01 + flashBoost * 0.9f).coerceAtMost(1f))

        val bgR = (12 + effectiveLight * 58).toInt()
        val bgG = (20 + effectiveLight * 98).toInt()
        val bgB = (40 + effectiveLight * 150).toInt()
        canvas.drawColor(Color.rgb(bgR, bgG, bgB))

        val w = width.toFloat()
        val h = height.toFloat()

        if (effectiveLight < 0.35f) {
            val starAlpha = ((0.35f - effectiveLight) / 0.35f * 200f).toInt()
            paint.style = Paint.Style.FILL
            paint.color = Color.argb(starAlpha, 254, 249, 195)
            var i = 0
            while (i < STAR_COORDS.size) {
                canvas.drawCircle(w * STAR_COORDS[i], h * STAR_COORDS[i + 1], 4.5f, paint)
                i += 2
            }
        } else if (effectiveLight > 0.68f) {
            val sunAlpha = ((effectiveLight - 0.68f) / 0.32f * 95f).toInt()
            paint.style = Paint.Style.FILL
            paint.color = Color.argb(sunAlpha, 253, 224, 71)
            canvas.drawCircle(w * 0.88f, h * 0.16f, h * 0.13f, paint)
        }

        val cx = w * 0.5f
        val cy = h * 0.49f
        val eyeW = min(w * 0.80f, h * 1.32f)
        val eyeH = eyeW * 0.47f
        val irisR = eyeH * 0.72f
        val pupilR = irisR * OpticsLogic.pupilRadiusRatio(effectiveLight)

        if (scleraShader == null && eyeW > 1f) {
            scleraShader = RadialGradient(
                cx, cy, eyeW * 0.55f,
                0xFFFFFFFF.toInt(), 0xFFCBD5E1.toInt(), Shader.TileMode.CLAMP
            )
        }
        if (irisShader == null && irisR > 1f) {
            val darkIris = scaleRgb(irisColor, 0.45f)
            val midIris = scaleRgb(irisColor, 1.15f)
            irisShader = RadialGradient(
                cx, cy, irisR,
                intArrayOf(midIris, irisColor, darkIris),
                IRIS_STOPS,
                Shader.TileMode.CLAMP
            )
        }

        path.reset()
        path.moveTo(cx - eyeW * 0.5f, cy)
        path.quadTo(cx, cy - eyeH, cx + eyeW * 0.5f, cy)
        path.quadTo(cx, cy + eyeH, cx - eyeW * 0.5f, cy)
        path.close()

        canvas.save()
        canvas.clipPath(path)

        paint.style = Paint.Style.FILL
        paint.shader = scleraShader
        canvas.drawPath(path, paint)
        paint.shader = null

        paint.color = 0xFFFDA4AF.toInt()
        canvas.drawCircle(cx - eyeW * 0.46f, cy, eyeH * 0.18f, paint)

        paint.shader = irisShader
        canvas.drawCircle(cx, cy, irisR, paint)
        paint.shader = null

        for (deg in 0 until 360 step 8) {
            val rad = Math.toRadians(deg.toDouble())
            val innerPad = if (deg % 16 == 0) 3f else 10f
            strokePaint.color = if (deg % 16 == 0) {
                Color.argb(115, 255, 255, 255)
            } else {
                Color.argb(70, 15, 23, 42)
            }
            strokePaint.strokeWidth = if (deg % 16 == 0) 2.4f else 1.6f
            val x1 = cx + cos(rad).toFloat() * (pupilR + innerPad)
            val y1 = cy + sin(rad).toFloat() * (pupilR + innerPad)
            val x2 = cx + cos(rad).toFloat() * (irisR - 5f)
            val y2 = cy + sin(rad).toFloat() * (irisR - 5f)
            canvas.drawLine(x1, y1, x2, y2, strokePaint)
        }

        strokePaint.color = Color.argb(165, 254, 240, 138)
        strokePaint.strokeWidth = 3.2f
        canvas.drawCircle(cx, cy, pupilR + 5f, strokePaint)

        paint.color = 0xFF020617.toInt()
        canvas.drawCircle(cx, cy, pupilR, paint)

        paint.color = Color.argb(235, 255, 255, 255)
        canvas.drawCircle(cx - irisR * 0.25f, cy - irisR * 0.25f, irisR * 0.14f, paint)
        paint.color = Color.argb(150, 224, 242, 254)
        canvas.drawCircle(cx + irisR * 0.22f, cy + irisR * 0.20f, irisR * 0.07f, paint)

        canvas.restore()

        strokePaint.color = 0xFF0F172A.toInt()
        strokePaint.strokeWidth = 5.5f
        canvas.drawPath(path, strokePaint)

        strokePaint.strokeWidth = 3.2f
        for (i in -3..3) {
            val t = i / 4.2f
            val lx = cx + t * eyeW * 0.42f
            val ly = cy - eyeH * (0.48f - t * t * 0.38f)
            canvas.drawLine(lx, ly, lx + t * 18f, ly - 16f, strokePaint)
        }

        if (flashBoost > 0.55f) {
            val flashAlpha = ((flashBoost - 0.55f) / 0.45f * 180f).toInt()
            canvas.drawColor(Color.argb(flashAlpha, 255, 255, 255))
        }

        textPaint.color = 0xFFE2E8F0.toInt()
        textPaint.textSize = (h * 0.064f).coerceIn(20f, 30f)
        canvas.drawText("📸 Atinge ochiul pentru un test cu BLIȚ!", cx, h * 0.93f, textPaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_UP) {
            performClick()
            performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            triggerFlash()
            return true
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    private fun scaleRgb(color: Int, factor: Float): Int = Color.rgb(
        (Color.red(color) * factor).toInt().coerceIn(0, 255),
        (Color.green(color) * factor).toInt().coerceIn(0, 255),
        (Color.blue(color) * factor).toInt().coerceIn(0, 255)
    )

    companion object {
        private val STAR_COORDS = floatArrayOf(
            0.12f, 0.18f, 0.24f, 0.12f, 0.82f, 0.16f,
            0.89f, 0.28f, 0.15f, 0.78f, 0.86f, 0.80f
        )
        private val IRIS_STOPS = floatArrayOf(0.28f, 0.76f, 1f)
    }
}

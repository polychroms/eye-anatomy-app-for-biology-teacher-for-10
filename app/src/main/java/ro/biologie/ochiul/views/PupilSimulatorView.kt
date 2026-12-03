package ro.biologie.ochiul.views

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import ro.biologie.ochiul.data.OpticsLogic
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Interactive front-view eye demonstrating the pupillary light reflex and iris muscles.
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
            invalidate()
        }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val path = Path()
    private val clipPath = Path()

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val h = resolveSize((w * 0.62f).toInt().coerceAtLeast(320), heightMeasureSpec)
        setMeasuredDimension(w, h)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        // Ambient background shifts from starry dark night to warm bright daylight
        val bgR = (15 + brightness01 * 45).toInt()
        val bgG = (23 + brightness01 * 80).toInt()
        val bgB = (42 + brightness01 * 130).toInt()
        canvas.drawColor(Color.rgb(bgR, bgG, bgB))

        val cx = width * 0.5f
        val cy = height * 0.52f
        val eyeW = min(width * 0.80f, height * 1.35f)
        val eyeH = eyeW * 0.48f

        // Almond sclera outline
        path.reset()
        path.moveTo(cx - eyeW * 0.5f, cy)
        path.quadTo(cx, cy - eyeH, cx + eyeW * 0.5f, cy)
        path.quadTo(cx, cy + eyeH, cx - eyeW * 0.5f, cy)
        path.close()

        canvas.save()
        canvas.clipPath(path)

        paint.style = Paint.Style.FILL
        paint.shader = RadialGradient(
            cx, cy, eyeW * 0.55f,
            0xFFFFFFFF.toInt(), 0xFFCBD5E1.toInt(), Shader.TileMode.CLAMP
        )
        canvas.drawPath(path, paint)
        paint.shader = null

        val irisR = eyeH * 0.72f
        val pupilR = irisR * OpticsLogic.pupilRadiusRatio(brightness01)

        // Iris gradient
        val darkIris = darken(irisColor, 0.55f)
        paint.shader = RadialGradient(
            cx, cy, irisR,
            intArrayOf(irisColor, irisColor, darkIris),
            floatArrayOf(0.25f, 0.78f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, irisR, paint)
        paint.shader = null

        // Radial iris fibers (mușchi radiari)
        strokePaint.color = Color.argb(95, 255, 255, 255)
        strokePaint.strokeWidth = 2.2f
        for (deg in 0 until 360 step 10) {
            val rad = Math.toRadians(deg.toDouble())
            val x1 = cx + cos(rad).toFloat() * (pupilR + 4f)
            val y1 = cy + sin(rad).toFloat() * (pupilR + 4f)
            val x2 = cx + cos(rad).toFloat() * (irisR - 4f)
            val y2 = cy + sin(rad).toFloat() * (irisR - 4f)
            canvas.drawLine(x1, y1, x2, y2, strokePaint)
        }

        // Circular sphincter ring highlight near pupil edge
        strokePaint.color = Color.argb(140, 254, 240, 138)
        strokePaint.strokeWidth = 3f
        canvas.drawCircle(cx, cy, pupilR + 5f, strokePaint)

        // Pupil aperture
        paint.color = 0xFF020617.toInt()
        canvas.drawCircle(cx, cy, pupilR, paint)

        // Specular catchlights
        paint.color = Color.argb(230, 255, 255, 255)
        canvas.drawCircle(cx - irisR * 0.25f, cy - irisR * 0.25f, irisR * 0.14f, paint)
        paint.color = Color.argb(140, 224, 242, 254)
        canvas.drawCircle(cx + irisR * 0.22f, cy + irisR * 0.20f, irisR * 0.07f, paint)

        canvas.restore()

        // Eyelid rim + subtle lashes
        strokePaint.color = 0xFF0F172A.toInt()
        strokePaint.strokeWidth = 5f
        canvas.drawPath(path, strokePaint)
    }

    private fun darken(color: Int, factor: Float): Int {
        return Color.rgb(
            (Color.red(color) * factor).toInt(),
            (Color.green(color) * factor).toInt(),
            (Color.blue(color) * factor).toInt()
        )
    }
}

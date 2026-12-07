package ro.biologie.ochiul.views

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import ro.biologie.ochiul.data.OpticsLogic
import kotlin.math.cos
import kotlin.math.sin

/**
 * Interactive real-world Blind Spot experiment performed directly on the phone screen.
 * Includes a "Linie întreruptă" mode where the brain fills in the missing line segment!
 */
class BlindSpotView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    enum class TargetStyle {
        SUN,
        BROKEN_LINE
    }

    var dotProgress01: Float = 0.25f
        set(value) {
            field = value.coerceIn(0f, 1f)
            invalidate()
        }

    var targetStyle: TargetStyle = TargetStyle.SUN
        set(value) {
            field = value
            invalidate()
        }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val desiredH = OpticsLogic.cappedCanvasHeight(
            (w * 0.48f).toInt(),
            resources.displayMetrics.heightPixels,
            minHeight = 240
        )
        val h = resolveSize(desiredH, heightMeasureSpec)
        setMeasuredDimension(w, h)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(0xFF0F172A.toInt())

        val w = width.toFloat()
        val h = height.toFloat()
        val cy = h * 0.46f

        // Left fixation cross (+)
        val crossX = w * 0.15f
        val arm = w * 0.032f
        strokePaint.color = 0xFF38BDF8.toInt()
        strokePaint.strokeWidth = 8f
        canvas.drawLine(crossX - arm, cy, crossX + arm, cy, strokePaint)
        canvas.drawLine(crossX, cy - arm, crossX, cy + arm, strokePaint)

        // Movable target on right half
        val dotX = w * (0.42f + dotProgress01 * 0.48f)

        when (targetStyle) {
            TargetStyle.SUN -> {
                val sunR = w * 0.030f
                paint.style = Paint.Style.FILL
                paint.color = 0xFFFACC15.toInt()
                canvas.drawCircle(dotX, cy, sunR, paint)
                strokePaint.color = 0xFFFDE047.toInt()
                strokePaint.strokeWidth = 4f
                for (deg in 0 until 360 step 45) {
                    val rad = Math.toRadians(deg.toDouble())
                    canvas.drawLine(
                        dotX + cos(rad).toFloat() * (sunR * 1.25f),
                        cy + sin(rad).toFloat() * (sunR * 1.25f),
                        dotX + cos(rad).toFloat() * (sunR * 1.65f),
                        cy + sin(rad).toFloat() * (sunR * 1.65f),
                        strokePaint
                    )
                }
            }
            TargetStyle.BROKEN_LINE -> {
                // Vertical cyan bar with a clear central gap — brain completes it into one solid line!
                val gapHalf = h * 0.11f
                val barHalf = h * 0.33f
                strokePaint.color = 0xFF22D3EE.toInt()
                strokePaint.strokeWidth = w * 0.024f
                canvas.drawLine(dotX, cy - barHalf, dotX, cy - gapHalf, strokePaint)
                canvas.drawLine(dotX, cy + gapHalf, dotX, cy + barHalf, strokePaint)
            }
        }

        val hint = if (targetStyle == TargetStyle.SUN) {
            "Acoperă ochiul STÂNG și privește fix (+): soarele va dispărea!"
        } else {
            "Iluzie: când golul cade pe Pata Oarbă, creierul unește linia!"
        }
        var ts = (h * 0.078f).coerceIn(20f, 32f)
        textPaint.textSize = ts
        val mw = textPaint.measureText(hint)
        if (mw > w * 0.92f && mw > 0f) {
            ts *= (w * 0.92f / mw)
            textPaint.textSize = ts
        }
        textPaint.color = 0xFF94A3B8.toInt()
        canvas.drawText(hint, w * 0.5f, h * 0.89f, textPaint)
    }
}

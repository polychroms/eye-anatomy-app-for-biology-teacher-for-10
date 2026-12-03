package ro.biologie.ochiul.views

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View

/**
 * Interactive real-world Blind Spot experiment performed directly on the phone screen.
 */
class BlindSpotView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var dotProgress01: Float = 0.25f
        set(value) {
            field = value.coerceIn(0f, 1f)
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
        val h = resolveSize((w * 0.46f).toInt().coerceAtLeast(250), heightMeasureSpec)
        setMeasuredDimension(w, h)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(0xFF0F172A.toInt())

        val w = width.toFloat()
        val h = height.toFloat()
        val cy = h * 0.48f

        // Left fixation cross (+)
        val crossX = w * 0.16f
        val arm = w * 0.032f
        strokePaint.color = 0xFF38BDF8.toInt()
        strokePaint.strokeWidth = 8f
        canvas.drawLine(crossX - arm, cy, crossX + arm, cy, strokePaint)
        canvas.drawLine(crossX, cy - arm, crossX, cy + arm, strokePaint)

        // Movable target dot (●) on right half
        val dotX = w * (0.42f + dotProgress01 * 0.48f)
        paint.style = Paint.Style.FILL
        paint.color = 0xFFFACC15.toInt()
        canvas.drawCircle(dotX, cy, w * 0.034f, paint)

        // Subtle helper text
        textPaint.color = 0xFF94A3B8.toInt()
        textPaint.textSize = (h * 0.085f).coerceIn(22f, 34f)
        canvas.drawText(
            "Acoperă ochiul STÂNG și privește fix crucea albastră (+)!",
            w * 0.5f, h * 0.86f, textPaint
        )
    }
}

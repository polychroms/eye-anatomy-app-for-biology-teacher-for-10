package ro.biologie.ochiul.views

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View

/**
 * Demonstrates Cones (daylight RGB color vision), Rods (dim-light monochrome),
 * and Red-Green color deficiency (Daltonism) with an Ishihara-style number plate.
 */
class PhotoreceptorView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    enum class Mode {
        DAY_CONES,
        NIGHT_RODS,
        DALTONISM
    }

    var mode: Mode = Mode.DAY_CONES
        set(value) {
            field = value
            invalidate()
        }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    // Deterministic Ishihara-like dots inside unit circle (-1..1, -1..1)
    private data class Dot(val x: Float, val y: Float, val r: Float, val isNumber: Boolean)

    private val plateDots: List<Dot> by lazy { buildIshiharaDots() }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val h = resolveSize((w * 0.58f).toInt().coerceAtLeast(310), heightMeasureSpec)
        setMeasuredDimension(w, h)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val bg = when (mode) {
            Mode.DAY_CONES -> 0xFF0F172A.toInt()
            Mode.NIGHT_RODS -> 0xFF020617.toInt()
            Mode.DALTONISM -> 0xFF1E293B.toInt()
        }
        canvas.drawColor(bg)

        val w = width.toFloat()
        val h = height.toFloat()

        // Left side: Ishihara-style dot plate with hidden "74"
        val plateCx = w * 0.28f
        val plateCy = h * 0.48f
        val plateR = minOf(w * 0.21f, h * 0.36f)

        paint.style = Paint.Style.FILL
        for (dot in plateDots) {
            paint.color = dotColor(dot.isNumber, (dot.x * 13 + dot.y * 7).toInt())
            canvas.drawCircle(
                plateCx + dot.x * plateR,
                plateCy + dot.y * plateR,
                dot.r * plateR,
                paint
            )
        }

        // Right side: Color swatches (Red apple, Green leaf, Blue star) + receptor activity bars
        val rightX = w * 0.72f
        val barTop = h * 0.16f
        val barW = w * 0.38f
        val barLeft = rightX - barW * 0.5f

        drawActivityRow(canvas, barLeft, barTop, barW, "Conuri (Culori / Zi)",
            when (mode) {
                Mode.DAY_CONES -> 0.95f
                Mode.NIGHT_RODS -> 0.10f
                Mode.DALTONISM -> 0.58f
            },
            0xFF38BDF8.toInt()
        )
        drawActivityRow(canvas, barLeft, barTop + h * 0.24f, barW, "Bastonașe (Întuneric)",
            when (mode) {
                Mode.DAY_CONES -> 0.20f
                Mode.NIGHT_RODS -> 0.95f
                Mode.DALTONISM -> 0.25f
            },
            0xFFCBD5E1.toInt()
        )

        // Sample colored circles to demonstrate perception
        val sampleY = h * 0.78f
        val colors = when (mode) {
            Mode.DAY_CONES -> intArrayOf(0xFFEF4444.toInt(), 0xFF22C55E.toInt(), 0xFF3B82F6.toInt())
            Mode.NIGHT_RODS -> intArrayOf(0xFF64748B.toInt(), 0xFF94A3B8.toInt(), 0xFFCBD5E1.toInt())
            Mode.DALTONISM -> intArrayOf(0xFFA1883B.toInt(), 0xFFA89042.toInt(), 0xFF3B82F6.toInt())
        }
        val labels = arrayOf("Roșu", "Verde", "Albastru")
        for (i in 0..2) {
            val sx = barLeft + (i + 0.5f) * (barW / 3f)
            paint.color = colors[i]
            canvas.drawCircle(sx, sampleY, h * 0.08f, paint)
            textPaint.color = 0xFFE2E8F0.toInt()
            textPaint.textSize = (h * 0.065f).coerceIn(20f, 30f)
            canvas.drawText(labels[i], sx, sampleY + h * 0.15f, textPaint)
        }
    }

    private fun drawActivityRow(
        canvas: Canvas,
        left: Float,
        top: Float,
        width: Float,
        label: String,
        level: Float,
        color: Int
    ) {
        textPaint.color = 0xFFE2E8F0.toInt()
        textPaint.textSize = 26f
        textPaint.textAlign = Paint.Align.LEFT
        canvas.drawText(label, left, top, textPaint)
        textPaint.textAlign = Paint.Align.CENTER

        val barY = top + 14f
        val barH = 18f
        paint.color = 0xFF334155.toInt()
        canvas.drawRoundRect(left, barY, left + width, barY + barH, 9f, 9f, paint)
        paint.color = color
        canvas.drawRoundRect(left, barY, left + width * level, barY + barH, 9f, 9f, paint)
    }

    private fun dotColor(isNumber: Boolean, variant: Int): Int {
        val v = (variant and 1) == 0
        return when (mode) {
            Mode.DAY_CONES -> if (isNumber) {
                if (v) 0xFFEF4444.toInt() else 0xFFF97316.toInt()
            } else {
                if (v) 0xFF22C55E.toInt() else 0xFF84CC16.toInt()
            }
            Mode.NIGHT_RODS -> if (isNumber) {
                if (v) 0xFF94A3B8.toInt() else 0xFFCBD5E1.toInt()
            } else {
                if (v) 0xFF64748B.toInt() else 0xFF475569.toInt()
            }
            // In red-green daltonism, red and green collapse into similar olive-yellow shades
            Mode.DALTONISM -> if (isNumber) {
                if (v) 0xFF9E8D38.toInt() else 0xFFA89640.toInt()
            } else {
                if (v) 0xFF9B8C3B.toInt() else 0xFFA2913E.toInt()
            }
        }
    }

    private fun buildIshiharaDots(): List<Dot> {
        val dots = mutableListOf<Dot>()
        // Dense grid-jittered dots inside unit circle for a crisp, legible "74"
        val step = 0.105f
        var iy = -0.90f
        var row = 0
        while (iy <= 0.90f) {
            var ix = -0.90f + (if (row % 2 == 0) 0f else step * 0.45f)
            while (ix <= 0.90f) {
                if (ix * ix + iy * iy <= 0.88f) {
                    dots.add(Dot(ix, iy, 0.043f, isInNumber74(ix, iy)))
                }
                ix += step
            }
            iy += step
            row++
        }
        return dots
    }

    private fun isInNumber74(x: Float, y: Float): Boolean {
        // Digit "7" on left: clean top bar + clean diagonal stem
        val sevenTop = distToSeg(x, y, -0.56f, -0.36f, -0.14f, -0.36f) < 0.095f
        val sevenDiag = distToSeg(x, y, -0.14f, -0.36f, -0.38f, 0.42f) < 0.095f
        // Digit "4" on right: vertical left leg + crossbar + full vertical stem
        val fourLeft = distToSeg(x, y, 0.14f, -0.36f, 0.10f, 0.10f) < 0.088f
        val fourBar = distToSeg(x, y, 0.10f, 0.10f, 0.56f, 0.10f) < 0.088f
        val fourStem = distToSeg(x, y, 0.44f, -0.36f, 0.44f, 0.42f) < 0.092f
        return sevenTop || sevenDiag || fourLeft || fourBar || fourStem
    }

    private fun distToSeg(px: Float, py: Float, x1: Float, y1: Float, x2: Float, y2: Float): Float {
        val dx = x2 - x1
        val dy = y2 - y1
        val lenSq = dx * dx + dy * dy
        if (lenSq == 0f) return kotlin.math.hypot(px - x1, py - y1)
        val t = (((px - x1) * dx + (py - y1) * dy) / lenSq).coerceIn(0f, 1f)
        return kotlin.math.hypot(px - (x1 + t * dx), py - (y1 + t * dy))
    }
}

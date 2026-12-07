package ro.biologie.ochiul.views

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import ro.biologie.ochiul.data.OpticsLogic
import kotlin.math.hypot
import kotlin.math.min

/**
 * Demonstrates Cones (daylight RGB color vision), Rods (dim-light monochrome),
 * and Red-Green color deficiency (Daltonism) with 3 switchable Ishihara plates ("74", "42", "12").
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

    enum class Plate(val digits: String, val isControlPlate: Boolean) {
        PLATE_74("74", false),
        PLATE_42("42", false),
        PLATE_12("12", true)
    }

    var mode: Mode = Mode.DAY_CONES
        set(value) {
            field = value
            invalidate()
        }

    var plate: Plate = Plate.PLATE_74
        set(value) {
            field = value
            invalidate()
        }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    private data class GridDot(val x: Float, val y: Float, val r: Float)

    private val gridDots: List<GridDot> by lazy {
        val list = mutableListOf<GridDot>()
        val step = 0.105f
        var iy = -0.90f
        var row = 0
        while (iy <= 0.90f) {
            var ix = -0.90f + (if (row % 2 == 0) 0f else step * 0.45f)
            while (ix <= 0.90f) {
                if (ix * ix + iy * iy <= 0.88f) {
                    list.add(GridDot(ix, iy, 0.043f))
                }
                ix += step
            }
            iy += step
            row++
        }
        list
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val desiredH = OpticsLogic.cappedCanvasHeight(
            (w * 0.58f).toInt(),
            resources.displayMetrics.heightPixels,
            minHeight = 280
        )
        val h = resolveSize(desiredH, heightMeasureSpec)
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

        // Left side: Ishihara-style dot plate
        val plateCx = w * 0.27f
        val plateCy = h * 0.50f
        val plateR = min(w * 0.22f, h * 0.38f)

        paint.style = Paint.Style.FILL
        for (dot in gridDots) {
            val inNum = isInPlateNumber(dot.x, dot.y, plate)
            paint.color = dotColor(inNum, (dot.x * 13 + dot.y * 7).toInt())
            canvas.drawCircle(
                plateCx + dot.x * plateR,
                plateCy + dot.y * plateR,
                dot.r * plateR,
                paint
            )
        }

        // Right side: Receptor activity bars + RGB sample swatches
        val barW = w * 0.42f
        val barLeft = w * 0.53f
        val barTop = h * 0.17f

        drawActivityRow(
            canvas, barLeft, barTop, barW, h,
            "Conuri (Culori / Zi)",
            when (mode) {
                Mode.DAY_CONES -> 0.95f
                Mode.NIGHT_RODS -> 0.10f
                Mode.DALTONISM -> 0.58f
            },
            0xFF38BDF8.toInt()
        )
        drawActivityRow(
            canvas, barLeft, barTop + h * 0.25f, barW, h,
            "Bastonașe (Noapte)",
            when (mode) {
                Mode.DAY_CONES -> 0.18f
                Mode.NIGHT_RODS -> 0.95f
                Mode.DALTONISM -> 0.22f
            },
            0xFFCBD5E1.toInt()
        )

        val sampleY = h * 0.76f
        val colors = when (mode) {
            Mode.DAY_CONES -> intArrayOf(0xFFEF4444.toInt(), 0xFF22C55E.toInt(), 0xFF3B82F6.toInt())
            Mode.NIGHT_RODS -> intArrayOf(0xFF64748B.toInt(), 0xFF94A3B8.toInt(), 0xFFCBD5E1.toInt())
            Mode.DALTONISM -> intArrayOf(0xFFA1883B.toInt(), 0xFFA89042.toInt(), 0xFF3B82F6.toInt())
        }
        val labels = arrayOf("Roșu", "Verde", "Albastru")
        for (i in 0..2) {
            val sx = barLeft + (i + 0.5f) * (barW / 3f)
            paint.color = colors[i]
            canvas.drawCircle(sx, sampleY, h * 0.075f, paint)
            textPaint.color = 0xFFE2E8F0.toInt()
            textPaint.textSize = min(h * 0.058f, barW * 0.095f).coerceAtLeast(18f)
            canvas.drawText(labels[i], sx, sampleY + h * 0.15f, textPaint)
        }
    }

    private fun drawActivityRow(
        canvas: Canvas,
        left: Float,
        top: Float,
        width: Float,
        viewH: Float,
        label: String,
        level: Float,
        color: Int
    ) {
        textPaint.color = 0xFFE2E8F0.toInt()
        textPaint.textSize = min(viewH * 0.062f, width * 0.095f).coerceAtLeast(18f)
        textPaint.textAlign = Paint.Align.LEFT
        canvas.drawText(label, left, top, textPaint)
        textPaint.textAlign = Paint.Align.CENTER

        val barY = top + viewH * 0.04f
        val barH = (viewH * 0.055f).coerceAtLeast(14f)
        paint.color = 0xFF334155.toInt()
        canvas.drawRoundRect(left, barY, left + width, barY + barH, barH * 0.5f, barH * 0.5f, paint)
        paint.color = color
        canvas.drawRoundRect(left, barY, left + width * level, barY + barH, barH * 0.5f, barH * 0.5f, paint)
    }

    private fun dotColor(isNumber: Boolean, variant: Int): Int {
        val v = (variant and 1) == 0
        if (plate.isControlPlate) {
            // Control plate "12" uses high luminance/blue-orange contrast visible even in daltonism!
            return when (mode) {
                Mode.NIGHT_RODS -> if (isNumber) 0xFFE2E8F0.toInt() else 0xFF475569.toInt()
                else -> if (isNumber) {
                    if (v) 0xFFFB923C.toInt() else 0xFFFBBF24.toInt()
                } else {
                    if (v) 0xFF0284C7.toInt() else 0xFF0369A1.toInt()
                }
            }
        }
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
            Mode.DALTONISM -> if (isNumber) {
                if (v) 0xFF9E8D38.toInt() else 0xFFA89640.toInt()
            } else {
                if (v) 0xFF9B8C3B.toInt() else 0xFFA2913E.toInt()
            }
        }
    }

    private fun isInPlateNumber(x: Float, y: Float, p: Plate): Boolean = when (p) {
        Plate.PLATE_74 -> {
            val sevenTop = distToSeg(x, y, -0.56f, -0.36f, -0.14f, -0.36f) < 0.092f
            val sevenDiag = distToSeg(x, y, -0.14f, -0.36f, -0.38f, 0.42f) < 0.092f
            val fourLeft = distToSeg(x, y, 0.14f, -0.36f, 0.10f, 0.10f) < 0.088f
            val fourBar = distToSeg(x, y, 0.10f, 0.10f, 0.56f, 0.10f) < 0.088f
            val fourStem = distToSeg(x, y, 0.44f, -0.36f, 0.44f, 0.42f) < 0.090f
            sevenTop || sevenDiag || fourLeft || fourBar || fourStem
        }
        Plate.PLATE_42 -> {
            val fourLeft = distToSeg(x, y, -0.54f, -0.36f, -0.56f, 0.10f) < 0.085f
            val fourBar = distToSeg(x, y, -0.56f, 0.10f, -0.12f, 0.10f) < 0.085f
            val fourStem = distToSeg(x, y, -0.24f, -0.36f, -0.24f, 0.42f) < 0.088f
            val twoTop = distToSeg(x, y, 0.12f, -0.34f, 0.50f, -0.34f) < 0.085f
            val twoRight = distToSeg(x, y, 0.50f, -0.34f, 0.50f, 0.02f) < 0.085f
            val twoDiag = distToSeg(x, y, 0.50f, 0.02f, 0.12f, 0.38f) < 0.085f
            val twoBot = distToSeg(x, y, 0.12f, 0.38f, 0.52f, 0.38f) < 0.088f
            fourLeft || fourBar || fourStem || twoTop || twoRight || twoDiag || twoBot
        }
        Plate.PLATE_12 -> {
            val oneStem = distToSeg(x, y, -0.32f, -0.36f, -0.32f, 0.40f) < 0.095f
            val oneTick = distToSeg(x, y, -0.48f, -0.20f, -0.32f, -0.36f) < 0.085f
            val twoTop = distToSeg(x, y, 0.06f, -0.34f, 0.46f, -0.34f) < 0.088f
            val twoRight = distToSeg(x, y, 0.46f, -0.34f, 0.46f, 0.02f) < 0.088f
            val twoDiag = distToSeg(x, y, 0.46f, 0.02f, 0.06f, 0.38f) < 0.088f
            val twoBot = distToSeg(x, y, 0.06f, 0.38f, 0.48f, 0.38f) < 0.090f
            oneStem || oneTick || twoTop || twoRight || twoDiag || twoBot
        }
    }

    private fun distToSeg(px: Float, py: Float, x1: Float, y1: Float, x2: Float, y2: Float): Float {
        val dx = x2 - x1
        val dy = y2 - y1
        val lenSq = dx * dx + dy * dy
        if (lenSq == 0f) return hypot(px - x1, py - y1)
        val t = (((px - x1) * dx + (py - y1) * dy) / lenSq).coerceIn(0f, 1f)
        return hypot(px - (x1 + t * dx), py - (y1 + t * dy))
    }
}

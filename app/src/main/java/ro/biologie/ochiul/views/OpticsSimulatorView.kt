package ro.biologie.ochiul.views

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import ro.biologie.ochiul.data.EyeDefect
import ro.biologie.ochiul.data.OpticsLogic
import kotlin.math.abs
import kotlin.math.min

/**
 * Ray-tracing simulator for lens accommodation, myopia, hyperopia, and corrective lenses.
 * Includes a movable object, ciliary muscles, and a live "Cum vede elevul" sharpness preview.
 */
class OpticsSimulatorView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var defect: EyeDefect = EyeDefect.NORMAL
        set(value) {
            field = value
            invalidate()
        }

    var nearFactor01: Float = 0.5f
        set(value) {
            field = value.coerceIn(0f, 1f)
            invalidate()
        }

    var glassesOn: Boolean = false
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
    private val path = Path()
    private val rectF = RectF()

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val desiredH = OpticsLogic.cappedCanvasHeight(
            (w * 0.70f).toInt(),
            resources.displayMetrics.heightPixels,
            minHeight = 320
        )
        val h = resolveSize(desiredH, heightMeasureSpec)
        setMeasuredDimension(w, h)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(0xFF0F172A.toInt())

        val w = width.toFloat()
        val h = height.toFloat()
        val cy = h * 0.50f
        val eyeRx = when (defect) {
            EyeDefect.MIOPIE -> w * 0.252f
            EyeDefect.HIPERMETROPIE -> w * 0.202f
            EyeDefect.NORMAL -> w * 0.228f
        }
        val eyeRy = min(h * 0.33f, w * 0.225f)
        val eyeCx = w * 0.61f
        val retinaX = eyeCx + eyeRx * 0.87f

        // Eyeball wall (Sclera + Choroid + Retina)
        rectF.set(eyeCx - eyeRx, cy - eyeRy, eyeCx + eyeRx, cy + eyeRy)
        paint.style = Paint.Style.FILL
        paint.color = 0xFF1E293B.toInt()
        canvas.drawOval(rectF, paint)

        strokePaint.color = 0xFFCBD5E1.toInt()
        strokePaint.strokeWidth = 9f
        canvas.drawOval(rectF, strokePaint)

        rectF.inset(6f, 6f)
        strokePaint.color = 0xFFE11D48.toInt()
        strokePaint.strokeWidth = 5f
        canvas.drawArc(rectF, -110f, 220f, false, strokePaint)

        rectF.inset(6f, 6f)
        strokePaint.color = 0xFFF59E0B.toInt()
        strokePaint.strokeWidth = 7f
        canvas.drawArc(rectF, -78f, 156f, false, strokePaint)

        // Cornea dome at front of eye
        val corneaX = eyeCx - eyeRx
        strokePaint.color = 0xFF38BDF8.toInt()
        strokePaint.strokeWidth = 7f
        rectF.set(corneaX - 24f, cy - eyeRy * 0.56f, corneaX + 38f, cy + eyeRy * 0.56f)
        canvas.drawArc(rectF, 105f, 150f, false, strokePaint)

        // Cristalin lens + ciliary muscle pads
        val lensX = corneaX + w * 0.082f
        val bulge = when (defect) {
            EyeDefect.NORMAL -> 14f + nearFactor01 * 20f
            EyeDefect.MIOPIE -> 28f + nearFactor01 * 10f
            EyeDefect.HIPERMETROPIE -> 12f + nearFactor01 * 8f
        }
        val lensH = eyeRy * 0.50f

        paint.style = Paint.Style.FILL
        paint.color = 0xFFFB7185.toInt()
        canvas.drawOval(lensX - 12f, cy - eyeRy * 0.82f, lensX + 12f, cy - lensH - 6f, paint)
        canvas.drawOval(lensX - 12f, cy + lensH + 6f, lensX + 12f, cy + eyeRy * 0.82f, paint)

        path.reset()
        path.moveTo(lensX, cy - lensH)
        path.cubicTo(lensX + bulge, cy - lensH * 0.5f, lensX + bulge, cy + lensH * 0.5f, lensX, cy + lensH)
        path.cubicTo(lensX - bulge, cy + lensH * 0.5f, lensX - bulge, cy - lensH * 0.5f, lensX, cy - lensH)
        path.close()
        paint.color = 0xAA7DD3FC.toInt()
        canvas.drawPath(path, paint)
        strokePaint.color = 0xFFE0F2FE.toInt()
        strokePaint.strokeWidth = 3f
        canvas.drawPath(path, strokePaint)

        // Corrective eyeglass lens in front of eye when enabled
        val glassesX = corneaX - w * 0.090f
        if (glassesOn && defect != EyeDefect.NORMAL) {
            drawCorrectiveLens(canvas, glassesX, cy, eyeRy * 0.56f, defect == EyeDefect.MIOPIE)
        }

        // Compute focus X relative to retinaX
        val focalNorm = OpticsLogic.calculateFocalX(defect, nearFactor01, glassesOn)
        val deltaNorm = focalNorm - OpticsLogic.RETINA_BACK_X
        val focalX = retinaX + deltaNorm * w * 1.05f
        val blurAmount = abs(focalX - retinaX)
        val isSharp = blurAmount < 10f

        // Movable upright object arrow on left
        val sourceX = w * 0.06f + nearFactor01 * (w * 0.11f)
        val rayTopY = cy - eyeRy * 0.34f
        val rayBotY = cy + eyeRy * 0.34f

        strokePaint.color = 0xFF4ADE80.toInt()
        strokePaint.strokeWidth = 6f
        canvas.drawLine(sourceX, rayBotY, sourceX, rayTopY, strokePaint)
        canvas.drawLine(sourceX, rayTopY, sourceX - 9f, rayTopY + 14f, strokePaint)
        canvas.drawLine(sourceX, rayTopY, sourceX + 9f, rayTopY + 14f, strokePaint)

        strokePaint.color = if (isSharp) 0xFF4ADE80.toInt() else 0xFFFACC15.toInt()
        strokePaint.strokeWidth = 3.8f

        val preLensYTop = if (glassesOn && defect == EyeDefect.MIOPIE) rayTopY - 12f
        else if (glassesOn && defect == EyeDefect.HIPERMETROPIE) rayTopY + 12f
        else rayTopY

        val preLensYBot = if (glassesOn && defect == EyeDefect.MIOPIE) rayBotY + 12f
        else if (glassesOn && defect == EyeDefect.HIPERMETROPIE) rayBotY - 12f
        else rayBotY

        canvas.drawLine(sourceX, rayTopY, glassesX, rayTopY, strokePaint)
        canvas.drawLine(sourceX, rayBotY, glassesX, rayBotY, strokePaint)
        canvas.drawLine(glassesX, rayTopY, lensX, preLensYTop, strokePaint)
        canvas.drawLine(glassesX, rayBotY, lensX, preLensYBot, strokePaint)

        val endX = maxOf(focalX, retinaX)
        val endTopY = cy + ((endX - focalX) / (focalX - lensX).coerceAtLeast(1f)) * (cy - preLensYTop)
        val endBotY = cy + ((endX - focalX) / (focalX - lensX).coerceAtLeast(1f)) * (cy - preLensYBot)
        canvas.drawLine(lensX, preLensYTop, endX, endTopY, strokePaint)
        canvas.drawLine(lensX, preLensYBot, endX, endBotY, strokePaint)

        // Focal point marker
        paint.style = Paint.Style.FILL
        paint.color = if (isSharp) 0xFF22C55E.toInt() else 0xFFFB7185.toInt()
        canvas.drawCircle(focalX, cy, 8f, paint)

        // Bottom-left "Cum vede elevul:" mini preview blackboard
        drawVisionPreviewBox(canvas, w, h, isSharp, blurAmount)

        // Auto-shrinking status label at top so long Romanian labels never clip
        val statusText = when {
            isSharp -> "✓ Focar exact pe retină → Vedere CLARĂ!"
            focalX < retinaX -> "Focar ÎNAINTEA retinei → Imagine neclară (Miopie)"
            else -> "Focar ÎN SPATELE retinei → Imagine neclară (Hipermetropie)"
        }
        var targetSize = (h * 0.064f).coerceIn(22f, 36f)
        textPaint.textSize = targetSize
        val maxTextW = w * 0.92f
        val measured = textPaint.measureText(statusText)
        if (measured > maxTextW && measured > 0f) {
            targetSize *= (maxTextW / measured)
            textPaint.textSize = targetSize
        }
        textPaint.color = if (isSharp) 0xFF86EFAC.toInt() else 0xFFFDE047.toInt()
        canvas.drawText(statusText, w * 0.5f, h * 0.095f, textPaint)
    }

    private fun drawVisionPreviewBox(
        canvas: Canvas,
        w: Float,
        h: Float,
        isSharp: Boolean,
        blurAmount: Float
    ) {
        val boxW = w * 0.30f
        val boxH = h * 0.20f
        val left = w * 0.035f
        val top = h * 0.76f
        rectF.set(left, top, left + boxW, top + boxH)

        paint.style = Paint.Style.FILL
        paint.color = 0xFF14532D.toInt()
        canvas.drawRoundRect(rectF, 14f, 14f, paint)
        strokePaint.color = if (isSharp) 0xFF4ADE80.toInt() else 0xFFFACC15.toInt()
        strokePaint.strokeWidth = 3f
        canvas.drawRoundRect(rectF, 14f, 14f, strokePaint)

        textPaint.textSize = (boxH * 0.24f).coerceIn(16f, 24f)
        textPaint.color = 0xFFBBF7D0.toInt()
        canvas.drawText("Cum vede elevul:", left + boxW * 0.5f, top + boxH * 0.33f, textPaint)

        textPaint.textSize = (boxH * 0.40f).coerceIn(22f, 36f)
        val cx = left + boxW * 0.5f
        val cy = top + boxH * 0.80f
        if (isSharp) {
            textPaint.color = Color.WHITE
            canvas.drawText("A B C 10", cx, cy, textPaint)
        } else {
            // Hardware-accelerated multi-offset ghosting to visualize refractive blur
            val shift = (blurAmount * 0.09f).coerceIn(3.5f, 9f)
            textPaint.color = 0x44FFFFFF
            canvas.drawText("A B C 10", cx - shift, cy, textPaint)
            canvas.drawText("A B C 10", cx + shift, cy, textPaint)
            canvas.drawText("A B C 10", cx, cy - shift * 0.6f, textPaint)
            textPaint.color = 0x77FFFFFF
            canvas.drawText("A B C 10", cx, cy, textPaint)
        }
    }

    private fun drawCorrectiveLens(
        canvas: Canvas,
        lx: Float,
        cy: Float,
        halfH: Float,
        divergent: Boolean
    ) {
        path.reset()
        if (divergent) {
            path.moveTo(lx - 14f, cy - halfH)
            path.lineTo(lx + 14f, cy - halfH)
            path.quadTo(lx + 2f, cy, lx + 14f, cy + halfH)
            path.lineTo(lx - 14f, cy + halfH)
            path.quadTo(lx - 2f, cy, lx - 14f, cy - halfH)
        } else {
            path.moveTo(lx, cy - halfH)
            path.quadTo(lx + 18f, cy, lx, cy + halfH)
            path.quadTo(lx - 18f, cy, lx, cy - halfH)
        }
        path.close()
        paint.style = Paint.Style.FILL
        paint.color = 0xAA38BDF8.toInt()
        canvas.drawPath(path, paint)
        strokePaint.color = 0xFFBAE6FD.toInt()
        strokePaint.strokeWidth = 3f
        canvas.drawPath(path, strokePaint)
    }
}

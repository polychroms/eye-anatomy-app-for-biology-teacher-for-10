package ro.biologie.ochiul.views

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import android.view.animation.DecelerateInterpolator
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight celebratory confetti particle burst rendered natively on Canvas.
 */
class ConfettiView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private data class Particle(
        val angle: Double,
        val speed: Float,
        val size: Float,
        val color: Int
    )

    private val palette = intArrayOf(
        0xFF38BDF8.toInt(),
        0xFF22C55E.toInt(),
        0xFFF59E0B.toInt(),
        0xFFF43F5E.toInt(),
        0xFFA855F7.toInt()
    )

    private var particles: List<Particle> = emptyList()
    private var progress = 0f
    private var animator: ValueAnimator? = null
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    fun burst() {
        val rnd = Random.Default
        particles = List(38) { i ->
            Particle(
                angle = rnd.nextDouble(0.0, Math.PI * 2.0),
                speed = 0.25f + rnd.nextFloat() * 0.75f,
                size = 8f + rnd.nextFloat() * 10f,
                color = palette[i % palette.size]
            )
        }
        visibility = VISIBLE
        animator?.cancel()
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 1400L
            interpolator = DecelerateInterpolator(1.6f)
            addUpdateListener {
                progress = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun onDetachedFromWindow() {
        animator?.cancel()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (particles.isEmpty() || progress >= 0.99f) return

        val cx = width * 0.5f
        val cy = height * 0.32f
        val maxRadius = width.coerceAtLeast(height) * 0.55f
        val alpha = ((1f - progress) * 255f).toInt().coerceIn(0, 255)

        for (p in particles) {
            val dist = p.speed * maxRadius * progress
            val px = cx + cos(p.angle).toFloat() * dist
            val py = cy + sin(p.angle).toFloat() * dist + progress * progress * 110f
            paint.color = (p.color and 0x00FFFFFF) or (alpha shl 24)
            canvas.drawCircle(px, py, p.size * (1f - progress * 0.35f), paint)
        }
    }
}

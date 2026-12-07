package ro.biologie.ochiul.views

import android.content.Context
import android.util.AttributeSet
import android.widget.FrameLayout
import ro.biologie.ochiul.data.OpticsLogic
import kotlin.math.roundToInt

/**
 * Scales the entire nested UI smoothly by measuring the single child at (1 / uiScale)
 * of the container size and applying native ViewGroup scale transforms around (0, 0).
 */
class ScaledRootLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    var uiScale: Float = 1.0f
        set(value) {
            val clamped = OpticsLogic.clampUiScale(value)
            if (field != clamped) {
                field = clamped
                applyChildScale()
                requestLayout()
            }
        }

    private fun applyChildScale() {
        val child = getChildAt(0) ?: return
        child.pivotX = 0f
        child.pivotY = 0f
        child.scaleX = uiScale
        child.scaleY = uiScale
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val parentW = MeasureSpec.getSize(widthMeasureSpec)
        val parentH = MeasureSpec.getSize(heightMeasureSpec)
        setMeasuredDimension(parentW, parentH)

        val child = getChildAt(0) ?: return
        val scaledW = (parentW / uiScale).roundToInt().coerceAtLeast(1)
        val scaledH = (parentH / uiScale).roundToInt().coerceAtLeast(1)
        child.measure(
            MeasureSpec.makeMeasureSpec(scaledW, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(scaledH, MeasureSpec.EXACTLY)
        )
        applyChildScale()
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        val child = getChildAt(0) ?: return
        child.layout(0, 0, child.measuredWidth, child.measuredHeight)
        applyChildScale()
    }
}

package ro.biologie.ochiul.ui

import android.content.Context
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import ro.biologie.ochiul.R
import ro.biologie.ochiul.data.EyeData
import ro.biologie.ochiul.data.ProgressStore
import ro.biologie.ochiul.update.AppUpdater

class GuideScreen(
    private val root: View,
    private val store: ProgressStore,
    private val updater: AppUpdater,
    private val onProgressReset: () -> Unit
) {
    private val context: Context = root.context
    private val cardFlashcard: MaterialCardView = root.findViewById(R.id.cardFlashcard)
    private val tvFlashCounter: TextView = root.findViewById(R.id.tvFlashCounter)
    private val tvFlashSideBadge: TextView = root.findViewById(R.id.tvFlashSideBadge)
    private val tvFlashContent: TextView = root.findViewById(R.id.tvFlashContent)
    private val btnFlashPrev: MaterialButton = root.findViewById(R.id.btnFlashPrev)
    private val btnFlashFlip: MaterialButton = root.findViewById(R.id.btnFlashFlip)
    private val btnFlashNext: MaterialButton = root.findViewById(R.id.btnFlashNext)

    private val tvGuideStats: TextView = root.findViewById(R.id.tvGuideStats)
    private val badgesContainer: LinearLayout = root.findViewById(R.id.badgesContainer)
    private val tvUpdateStatus: TextView = root.findViewById(R.id.tvUpdateStatus)
    private val btnCheckUpdate: MaterialButton = root.findViewById(R.id.btnCheckUpdate)
    private val btnResetProgress: MaterialButton = root.findViewById(R.id.btnResetProgress)

    private var flashIndex = 0
    private var showingBack = false

    init {
        cardFlashcard.setOnClickListener { flipFlashcard() }
        btnFlashFlip.setOnClickListener { flipFlashcard() }
        btnFlashPrev.setOnClickListener { stepFlashcard(-1) }
        btnFlashNext.setOnClickListener { stepFlashcard(1) }

        tvUpdateStatus.text = "Versiune curentă: v${updater.currentVersionName()}"
        btnCheckUpdate.setOnClickListener {
            updater.checkForUpdates(manual = true) { msg ->
                tvUpdateStatus.text = msg
            }
        }

        btnResetProgress.setOnClickListener {
            MaterialAlertDialogBuilder(context)
                .setTitle("Resetezi progresul?")
                .setMessage("Progresul și insignele din această sesiune vor fi șterse.")
                .setNegativeButton("Anulează", null)
                .setPositiveButton("Resetează") { _, _ ->
                    store.resetAll()
                    onProgressReset()
                    refresh()
                }
                .show()
        }

        renderFlashcard(animate = false)
        refresh()
    }

    private fun flipFlashcard() {
        showingBack = !showingBack
        cardFlashcard.animate()
            .scaleX(0.92f)
            .alpha(0.75f)
            .setDuration(90L)
            .withEndAction {
                renderFlashcard(animate = false)
                cardFlashcard.animate().scaleX(1f).alpha(1f).setDuration(110L).start()
            }
            .start()
    }

    private fun stepFlashcard(delta: Int) {
        val total = EyeData.flashcards.size
        flashIndex = (flashIndex + delta + total) % total
        showingBack = false
        renderFlashcard(animate = true)
    }

    private fun renderFlashcard(animate: Boolean) {
        val card = EyeData.flashcards[flashIndex]
        tvFlashCounter.text = "${flashIndex + 1} / ${EyeData.flashcards.size}"
        if (showingBack) {
            tvFlashSideBadge.text = "✓ RĂSPUNS / EXPLICAȚIE"
            tvFlashSideBadge.setBackgroundResource(R.drawable.bg_callout_green)
            tvFlashSideBadge.setTextColor(context.getColor(R.color.success))
            tvFlashContent.text = card.definition
            tvFlashContent.textSize = 14.5f
        } else {
            tvFlashSideBadge.text = "ÎNTREBARE / TERMEN"
            tvFlashSideBadge.setBackgroundResource(R.drawable.bg_callout_blue)
            tvFlashSideBadge.setTextColor(context.getColor(R.color.primary_dark))
            tvFlashContent.text = card.term
            tvFlashContent.textSize = 17f
        }
        if (animate) {
            tvFlashContent.alpha = 0.5f
            tvFlashContent.animate().alpha(1f).setDuration(150L).start()
        }
    }

    fun refresh() {
        val examStr = if (store.bestExamScore > 0) "${store.bestExamScore}/10" else "neîncercat"
        val detStr = if (store.bestDetectiveScore > 0) "${store.bestDetectiveScore}/6" else "neîncercat"
        tvGuideStats.text = """
            👁️ Structuri descoperite: ${store.discoveredParts().size} / ${EyeData.parts.size}
            🧪 Experimente în Laborator: ${store.completedLabs().size} / 4
            🧩 Puzzle-uri rezolvate: ${store.solvedPuzzles().size} / ${EyeData.orderPuzzles.size}
            🕵️ Cazuri Detectiv Oftalmolog: $detStr
            🏆 Record Test Final: $examStr
        """.trimIndent()

        badgesContainer.removeAllViews()
        for (badge in EyeData.badges) {
            val unlocked = store.isBadgeUnlocked(badge.id)
            val row = TextView(context).apply {
                text = if (unlocked) {
                    "${badge.icon}  ${badge.title}\n${badge.requirement}"
                } else {
                    "🔒  ${badge.title}\n${badge.requirement}"
                }
                setBackgroundResource(
                    if (unlocked) R.drawable.bg_callout_green else R.drawable.bg_callout_blue
                )
                alpha = if (unlocked) 1.0f else 0.65f
                setTextColor(
                    context.getColor(if (unlocked) R.color.success else R.color.text_secondary)
                )
                textSize = 13f
                setPadding(28, 20, 28, 20)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = 10 }
            }
            badgesContainer.addView(row)
        }
    }
}

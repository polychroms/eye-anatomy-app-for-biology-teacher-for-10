package ro.biologie.ochiul.ui

import android.content.Context
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import ro.biologie.ochiul.R
import ro.biologie.ochiul.data.EyeData
import ro.biologie.ochiul.data.ProgressStore

class GuideScreen(
    private val root: View,
    private val store: ProgressStore,
    private val onProgressReset: () -> Unit
) {
    private val context: Context = root.context
    private val tvGuideStats: TextView = root.findViewById(R.id.tvGuideStats)
    private val badgesContainer: LinearLayout = root.findViewById(R.id.badgesContainer)
    private val btnResetProgress: MaterialButton = root.findViewById(R.id.btnResetProgress)

    init {
        btnResetProgress.setOnClickListener {
            MaterialAlertDialogBuilder(context)
                .setTitle("Resetezi progresul?")
                .setMessage("Toate punctele XP, insignele și notele salvate vor fi șterse.")
                .setNegativeButton("Anulează", null)
                .setPositiveButton("Resetează") { _, _ ->
                    store.resetAll()
                    onProgressReset()
                    refresh()
                }
                .show()
        }
        refresh()
    }

    fun refresh() {
        val gradeStr = if (store.bestExamGrade > 0) "${store.bestExamGrade}/10" else "neîncercat"
        tvGuideStats.text = """
            ⚡ Experiență totală: ${store.xp} XP
            👁️ Structuri descoperite: ${store.discoveredParts().size} / ${EyeData.parts.size}
            🧪 Experimente în Laborator: ${store.completedLabs().size} / 4
            🧩 Puzzle-uri rezolvate: ${store.solvedPuzzles().size} / ${EyeData.orderPuzzles.size}
            🏆 Cea mai bună notă la test: $gradeStr
            🎓 Notă estimată curentă: ${store.estimatedNota()} / 10
        """.trimIndent()

        badgesContainer.removeAllViews()
        for (badge in EyeData.badges) {
            val unlocked = store.isBadgeUnlocked(badge.id)
            val row = TextView(context).apply {
                text = if (unlocked) {
                    "${badge.icon} ${badge.title} — ${badge.requirement}"
                } else {
                    "🔒 ${badge.title} (${badge.requirement})"
                }
                setTextColor(
                    context.getColor(if (unlocked) R.color.success else R.color.text_secondary)
                )
                textSize = 13.5f
                setPadding(0, 8, 0, 8)
            }
            badgesContainer.addView(row)
        }
    }
}

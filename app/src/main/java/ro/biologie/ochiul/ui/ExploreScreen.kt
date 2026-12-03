package ro.biologie.ochiul.ui

import android.content.Context
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.materialswitch.MaterialSwitch
import ro.biologie.ochiul.R
import ro.biologie.ochiul.data.EyeCategory
import ro.biologie.ochiul.data.EyeData
import ro.biologie.ochiul.data.EyePartId
import ro.biologie.ochiul.data.ProgressStore
import ro.biologie.ochiul.views.EyeDiagramView

class ExploreScreen(
    private val root: View,
    private val store: ProgressStore,
    private val onProgressChanged: () -> Unit
) {
    private val context: Context = root.context
    private val diagram: EyeDiagramView = root.findViewById(R.id.eyeDiagramExplore)
    private val chipGroupLayers: ChipGroup = root.findViewById(R.id.chipGroupLayers)
    private val chipGroupParts: ChipGroup = root.findViewById(R.id.chipGroupParts)
    private val switchLightRays: MaterialSwitch = root.findViewById(R.id.switchLightRays)
    private val tvDiscoveredCount: TextView = root.findViewById(R.id.tvDiscoveredCount)

    private val tvPartBadge: TextView = root.findViewById(R.id.tvPartBadge)
    private val tvPartStatus: TextView = root.findViewById(R.id.tvPartStatus)
    private val tvPartName: TextView = root.findViewById(R.id.tvPartName)
    private val tvPartSummary: TextView = root.findViewById(R.id.tvPartSummary)
    private val tvPartFunFact: TextView = root.findViewById(R.id.tvPartFunFact)
    private val tvMiniQuestion: TextView = root.findViewById(R.id.tvMiniQuestion)
    private val miniOptionsContainer: LinearLayout = root.findViewById(R.id.miniOptionsContainer)
    private val tvMiniFeedback: TextView = root.findViewById(R.id.tvMiniFeedback)

    private var activeCategory: EyeCategory? = null
    private var currentPartId: EyePartId = EyePartId.CORNEEA

    init {
        diagram.onPartTapped = { tapped -> selectPart(tapped) }

        switchLightRays.setOnCheckedChangeListener { _, checked ->
            diagram.showLightRays = checked
        }

        chipGroupLayers.setOnCheckedStateChangeListener { _, checkedIds ->
            val cat = when (checkedIds.firstOrNull()) {
                R.id.chipLayerExt -> EyeCategory.TUNICA_EXTERNA
                R.id.chipLayerMed -> EyeCategory.TUNICA_MEDIE
                R.id.chipLayerInt -> EyeCategory.TUNICA_INTERNA
                R.id.chipLayerMedia -> EyeCategory.MEDII_TRANSPARENTE
                R.id.chipLayerAnnex -> EyeCategory.ORGANE_ANEXE
                else -> null
            }
            activeCategory = cat
            diagram.highlightCategory = cat
            rebuildPartChips()
            if (cat != null && !EyeData.partById(currentPartId).layerTags.contains(cat)) {
                EyeData.parts.firstOrNull { it.layerTags.contains(cat) }?.let { selectPart(it.id) }
            }
        }

        rebuildPartChips()
        selectPart(EyePartId.CORNEEA)
    }

    fun refresh() {
        rebuildPartChips()
        updateDiscoveredCounter()
    }

    private fun rebuildPartChips() {
        chipGroupParts.removeAllViews()
        val discovered = store.discoveredParts()
        val filtered = EyeData.parts.filter { activeCategory == null || it.layerTags.contains(activeCategory) }
        for (part in filtered) {
            val isDone = discovered.contains(part.id.name)
            val chip = Chip(context).apply {
                text = if (isDone) "✓ ${part.name}" else part.name
                isCheckable = true
                isChecked = part.id == currentPartId
                setOnClickListener { selectPart(part.id) }
            }
            chipGroupParts.addView(chip)
        }
    }

    private fun selectPart(id: EyePartId) {
        currentPartId = id
        diagram.selectedPart = id
        val part = EyeData.partById(id)

        val newlyDiscovered = store.markPartDiscovered(id)
        if (newlyDiscovered) {
            onProgressChanged()
        }

        updateDiscoveredCounter()
        rebuildPartChips()

        tvPartBadge.text = part.badgeLabel
        tvPartName.text = part.name
        tvPartSummary.text = part.summary
        tvPartFunFact.text = part.funFact
        tvPartStatus.text = if (newlyDiscovered) "★ Nou! +10 XP" else "✓ Descoperit"

        tvMiniQuestion.text = part.miniQuestion
        tvMiniFeedback.visibility = View.GONE
        miniOptionsContainer.removeAllViews()

        val alreadySolved = store.miniQuizSolved().contains(id.name)
        part.miniOptions.forEachIndexed { idx, optionText ->
            val btn = MaterialButton(
                context,
                null,
                com.google.android.material.R.attr.materialButtonOutlinedStyle
            ).apply {
                text = optionText
                isAllCaps = false
                textAlignment = View.TEXT_ALIGNMENT_TEXT_START
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = 8 }
                if (alreadySolved && idx == part.miniCorrectIndex) {
                    setTextColor(context.getColor(R.color.success))
                }
                setOnClickListener { handleMiniAnswer(id, idx, part.miniCorrectIndex) }
            }
            miniOptionsContainer.addView(btn)
        }
        if (alreadySolved) {
            tvMiniFeedback.visibility = View.VISIBLE
            tvMiniFeedback.setTextColor(context.getColor(R.color.success))
            tvMiniFeedback.text = "✓ Întrebare rapidă rezolvată!"
        }
    }

    private fun handleMiniAnswer(id: EyePartId, chosen: Int, correct: Int) {
        tvMiniFeedback.visibility = View.VISIBLE
        if (chosen == correct) {
            val bonus = store.markMiniQuizSolved(id)
            if (bonus) onProgressChanged()
            tvMiniFeedback.setTextColor(context.getColor(R.color.success))
            tvMiniFeedback.text = if (bonus) "Corect! +15 XP! 🎉" else "Corect! Foarte bine!"
        } else {
            tvMiniFeedback.setTextColor(context.getColor(R.color.coral))
            tvMiniFeedback.text = "Mai citește descrierea de mai sus și încearcă din nou!"
        }
    }

    private fun updateDiscoveredCounter() {
        val count = store.discoveredParts().size
        tvDiscoveredCount.text = "Atinge o parte a ochiului ($count/${EyeData.parts.size})"
    }
}

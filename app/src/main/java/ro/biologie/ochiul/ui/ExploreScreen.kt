package ro.biologie.ochiul.ui

import android.content.Context
import android.content.res.ColorStateList
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.materialswitch.MaterialSwitch
import ro.biologie.ochiul.R
import ro.biologie.ochiul.data.EyeCategory
import ro.biologie.ochiul.data.EyeData
import ro.biologie.ochiul.data.EyePart
import ro.biologie.ochiul.data.EyePartId
import ro.biologie.ochiul.data.ProgressStore
import ro.biologie.ochiul.views.EyeDiagramView
import kotlin.math.roundToInt

class ExploreScreen(
    private val root: View,
    private val store: ProgressStore,
    private val onProgressChanged: () -> Unit
) {
    private val context: Context = root.context
    private val diagram: EyeDiagramView = root.findViewById(R.id.eyeDiagramExplore)
    private val chipGroupLayers: ChipGroup = root.findViewById(R.id.chipGroupLayers)
    private val chipGroupParts: ChipGroup = root.findViewById(R.id.chipGroupParts)
    private val btnResetZoom: MaterialButton = root.findViewById(R.id.btnResetZoom)
    private val switchLightRays: MaterialSwitch = root.findViewById(R.id.switchLightRays)
    private val tvDiscoveredCount: TextView = root.findViewById(R.id.tvDiscoveredCount)

    private val cardPartDetails: MaterialCardView = root.findViewById(R.id.cardPartDetails)
    private val tvPartBadge: TextView = root.findViewById(R.id.tvPartBadge)
    private val tvPartStatus: TextView = root.findViewById(R.id.tvPartStatus)
    private val tvPartName: TextView = root.findViewById(R.id.tvPartName)
    private val tvPartAnalogy: TextView = root.findViewById(R.id.tvPartAnalogy)
    private val tvPartSummary: TextView = root.findViewById(R.id.tvPartSummary)
    private val tvPartFunFact: TextView = root.findViewById(R.id.tvPartFunFact)
    private val tvMiniQuestion: TextView = root.findViewById(R.id.tvMiniQuestion)
    private val miniOptionsContainer: LinearLayout = root.findViewById(R.id.miniOptionsContainer)
    private val tvMiniFeedback: TextView = root.findViewById(R.id.tvMiniFeedback)
    private val btnPrevPart: MaterialButton = root.findViewById(R.id.btnPrevPart)
    private val btnNextPart: MaterialButton = root.findViewById(R.id.btnNextPart)

    private var activeCategory: EyeCategory? = null
    private var currentPartId: EyePartId = EyePartId.CORNEEA

    init {
        diagram.onPartTapped = { tapped -> selectPart(tapped, animateCard = true) }

        diagram.onZoomChanged = { scale ->
            if (scale > 1.05f) {
                btnResetZoom.visibility = View.VISIBLE
                btnResetZoom.text = "🔍 ${(scale * 100).roundToInt()}% ✕"
            } else {
                btnResetZoom.visibility = View.GONE
            }
        }
        btnResetZoom.setOnClickListener { diagram.resetZoom() }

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
            val filtered = currentFilteredParts()
            if (filtered.none { it.id == currentPartId }) {
                filtered.firstOrNull()?.let { selectPart(it.id, animateCard = true) }
            }
        }

        btnPrevPart.setOnClickListener { stepPart(-1) }
        btnNextPart.setOnClickListener { stepPart(1) }

        rebuildPartChips()
        selectPart(EyePartId.CORNEEA, animateCard = false)
    }

    fun refresh() {
        rebuildPartChips()
        updateDiscoveredCounter()
    }

    private fun currentFilteredParts(): List<EyePart> =
        EyeData.parts.filter { activeCategory == null || it.layerTags.contains(activeCategory) }

    private fun stepPart(delta: Int) {
        val list = currentFilteredParts()
        if (list.isEmpty()) return
        val idx = list.indexOfFirst { it.id == currentPartId }.coerceAtLeast(0)
        val nextIdx = (idx + delta + list.size) % list.size
        selectPart(list[nextIdx].id, animateCard = true)
    }

    private fun rebuildPartChips() {
        chipGroupParts.removeAllViews()
        val discovered = store.discoveredParts()
        for (part in currentFilteredParts()) {
            val isDone = discovered.contains(part.id.name)
            val chip = Chip(context).apply {
                text = if (isDone) "✓ ${part.name}" else part.name
                isCheckable = true
                isChecked = part.id == currentPartId
                setOnClickListener { selectPart(part.id, animateCard = true) }
            }
            chipGroupParts.addView(chip)
        }
    }

    private fun selectPart(id: EyePartId, animateCard: Boolean) {
        currentPartId = id
        diagram.selectedPart = id
        val part = EyeData.partById(id)

        val newlyDiscovered = store.markPartDiscovered(id)
        if (newlyDiscovered) {
            onProgressChanged()
        }

        updateDiscoveredCounter()
        rebuildPartChips()

        if (animateCard) {
            cardPartDetails.alpha = 0.65f
            cardPartDetails.animate().alpha(1f).setDuration(180L).start()
        }

        tvPartBadge.text = part.badgeLabel
        tvPartName.text = part.name
        tvPartAnalogy.text = part.cameraAnalogy
        tvPartSummary.text = part.summary
        tvPartFunFact.text = part.funFact
        tvPartStatus.text = if (newlyDiscovered) "★ Nou descoperit!" else "✓ Descoperit"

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
                    styleOptionButton(this, isSuccess = true)
                }
                setOnClickListener { handleMiniAnswer(id, idx, part.miniCorrectIndex, this) }
            }
            miniOptionsContainer.addView(btn)
        }
        if (alreadySolved) {
            tvMiniFeedback.visibility = View.VISIBLE
            tvMiniFeedback.setTextColor(context.getColor(R.color.success))
            tvMiniFeedback.text = "✓ Întrebare rapidă rezolvată!"
        }
    }

    private fun handleMiniAnswer(
        id: EyePartId,
        chosen: Int,
        correct: Int,
        clickedButton: MaterialButton
    ) {
        tvMiniFeedback.visibility = View.VISIBLE
        if (chosen == correct) {
            if (store.markMiniQuizSolved(id)) onProgressChanged()
            styleOptionButton(clickedButton, isSuccess = true)
            tvMiniFeedback.setTextColor(context.getColor(R.color.success))
            tvMiniFeedback.text = "Corect! Foarte bine! 🎉"
        } else {
            styleOptionButton(clickedButton, isSuccess = false)
            tvMiniFeedback.setTextColor(context.getColor(R.color.coral))
            tvMiniFeedback.text = "Mai citește descrierea de mai sus și încearcă din nou!"
        }
    }

    private fun styleOptionButton(btn: MaterialButton, isSuccess: Boolean) {
        val bg = context.getColor(if (isSuccess) R.color.success_soft else R.color.coral_soft)
        val fg = context.getColor(if (isSuccess) R.color.success else R.color.coral)
        btn.backgroundTintList = ColorStateList.valueOf(bg)
        btn.strokeColor = ColorStateList.valueOf(fg)
        btn.setTextColor(fg)
    }

    private fun updateDiscoveredCounter() {
        val count = store.discoveredParts().size
        tvDiscoveredCount.text = "🔍 Zoom 2 degete ($count/${EyeData.parts.size})"
    }
}

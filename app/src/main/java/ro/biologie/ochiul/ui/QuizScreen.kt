package ro.biologie.ochiul.ui

import android.content.Context
import android.content.res.ColorStateList
import android.os.CountDownTimer
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.progressindicator.LinearProgressIndicator
import ro.biologie.ochiul.R
import ro.biologie.ochiul.data.*
import ro.biologie.ochiul.views.ConfettiView
import ro.biologie.ochiul.views.EyeDiagramView

class QuizScreen(
    private val root: View,
    private val store: ProgressStore,
    private val onProgressChanged: () -> Unit
) {
    private enum class Mode { MENU, PINPOINT, DETECTIVE, BLITZ, ORDER, EXAM }

    private val context: Context = root.context
    private val menuContainer: LinearLayout = root.findViewById(R.id.quizMenuContainer)
    private val playContainer: LinearLayout = root.findViewById(R.id.quizPlayContainer)
    private val tvQuizBestSummary: TextView = root.findViewById(R.id.tvQuizBestSummary)

    private val btnQuizBack: MaterialButton = root.findViewById(R.id.btnQuizBack)
    private val tvQuizStatus: TextView = root.findViewById(R.id.tvQuizStatus)
    private val quizProgressBar: LinearProgressIndicator = root.findViewById(R.id.quizProgressBar)
    private val cardQuizDiagram: MaterialCardView = root.findViewById(R.id.cardQuizDiagram)
    private val eyeDiagramQuiz: EyeDiagramView = root.findViewById(R.id.eyeDiagramQuiz)
    private val patientBanner: LinearLayout = root.findViewById(R.id.patientBanner)
    private val tvPatientHeader: TextView = root.findViewById(R.id.tvPatientHeader)
    private val tvPatientQuote: TextView = root.findViewById(R.id.tvPatientQuote)

    private val cardQuizQuestion: MaterialCardView = root.findViewById(R.id.cardQuizQuestion)
    private val tvQuizPrompt: TextView = root.findViewById(R.id.tvQuizPrompt)
    private val quizDynamicArea: LinearLayout = root.findViewById(R.id.quizDynamicArea)
    private val tvQuizExplain: TextView = root.findViewById(R.id.tvQuizExplain)
    private val btnQuizNext: MaterialButton = root.findViewById(R.id.btnQuizNext)

    private val cardQuizResult: MaterialCardView = root.findViewById(R.id.cardQuizResult)
    private val tvResultTitle: TextView = root.findViewById(R.id.tvResultTitle)
    private val tvResultScore: TextView = root.findViewById(R.id.tvResultScore)
    private val tvResultDesc: TextView = root.findViewById(R.id.tvResultDesc)
    private val btnResultReplay: MaterialButton = root.findViewById(R.id.btnResultReplay)
    private val confettiView: ConfettiView = root.findViewById(R.id.confettiView)

    private var activeMode: Mode = Mode.MENU
    private var blitzTimer: CountDownTimer? = null

    private var pinpointTargets: List<EyePart> = emptyList()
    private var questionDeck: List<QuizQuestion> = emptyList()
    private var detectiveDeck: List<ClinicalCase> = emptyList()
    private var currentIndex = 0
    private var score = 0
    private var combo = 0
    private var maxCombo = 0
    private var answeredCurrent = false

    private var puzzleIndex = 0
    private val chosenSteps = mutableListOf<String>()
    private var shuffledPool = listOf<String>()

    init {
        root.findViewById<View>(R.id.btnModePinpoint).setOnClickListener { startPinpoint() }
        root.findViewById<View>(R.id.btnModeDetective).setOnClickListener { startDetective() }
        root.findViewById<View>(R.id.btnModeBlitz).setOnClickListener { startBlitz() }
        root.findViewById<View>(R.id.btnModeOrder).setOnClickListener { startOrderPuzzles() }
        root.findViewById<View>(R.id.btnModeExam).setOnClickListener { startExam() }

        btnQuizBack.setOnClickListener { returnToMenu() }
        btnResultReplay.setOnClickListener {
            when (activeMode) {
                Mode.PINPOINT -> startPinpoint()
                Mode.DETECTIVE -> startDetective()
                Mode.BLITZ -> startBlitz()
                Mode.ORDER -> startOrderPuzzles()
                Mode.EXAM -> startExam()
                Mode.MENU -> returnToMenu()
            }
        }

        eyeDiagramQuiz.showLabels = false
        eyeDiagramQuiz.onTapCoordinates = { nx, ny, directHit ->
            handlePinpointTap(nx, ny, directHit)
        }

        refreshSummary()
    }

    fun isInsideGame(): Boolean = activeMode != Mode.MENU

    fun onHidden() {
        if (activeMode == Mode.BLITZ && blitzTimer != null) {
            returnToMenu()
        }
    }

    fun returnToMenu() {
        blitzTimer?.cancel()
        blitzTimer = null
        activeMode = Mode.MENU
        menuContainer.visibility = View.VISIBLE
        playContainer.visibility = View.GONE
        refreshSummary()
    }

    fun refreshSummary() {
        val examStr = if (store.bestExamScore > 0) "${store.bestExamScore}/10" else "—"
        tvQuizBestSummary.text =
            "Recorduri • Test: $examStr • Atinge: ${store.bestPinpointScore}/8 • Detectiv: ${store.bestDetectiveScore}/6"
    }

    // --- MODE 1: PINPOINT ON EYE ---
    private fun startPinpoint() {
        activeMode = Mode.PINPOINT
        pinpointTargets = EyeData.parts.shuffled().take(8)
        currentIndex = 0
        score = 0
        preparePlayScreen(showDiagram = true, showPatient = false)
        showPinpointRound()
    }

    private fun showPinpointRound() {
        answeredCurrent = false
        eyeDiagramQuiz.resetZoom()
        eyeDiagramQuiz.quizHighlightPart = null
        eyeDiagramQuiz.selectedPart = null
        eyeDiagramQuiz.invalidate()

        val target = pinpointTargets[currentIndex]
        tvQuizStatus.text = "Runda ${currentIndex + 1} / ${pinpointTargets.size} • Scor: $score"
        quizProgressBar.setProgressCompat(((currentIndex + 1) * 100) / pinpointTargets.size, true)
        tvQuizPrompt.text = "🎯 Atinge pe desen: ${target.name}"
        quizDynamicArea.removeAllViews()
        tvQuizExplain.visibility = View.GONE
        btnQuizNext.visibility = View.GONE
    }

    private fun handlePinpointTap(nx: Float, ny: Float, directHit: EyePartId?) {
        if (activeMode != Mode.PINPOINT || answeredCurrent) return
        val target = pinpointTargets[currentIndex]
        val isCorrect = OpticsLogic.isQuizTapCorrect(nx, ny, target.id)
        if (!isCorrect && directHit == null) return

        answeredCurrent = true
        if (isCorrect) score++

        eyeDiagramQuiz.quizHighlightPart = target.id
        eyeDiagramQuiz.quizHighlightCorrect = isCorrect
        eyeDiagramQuiz.invalidate()

        tvQuizExplain.visibility = View.VISIBLE
        if (isCorrect) {
            tvQuizExplain.setBackgroundResource(R.drawable.bg_callout_green)
            tvQuizExplain.text = "✓ Bravo! Ai găsit exact ${target.name}!"
        } else {
            val tappedName = directHit?.let { EyeData.partById(it).name } ?: "altă zonă"
            tvQuizExplain.setBackgroundResource(R.drawable.bg_callout_coral)
            tvQuizExplain.text =
                "Ai atins „$tappedName”. Cercul roșu arată unde este ${target.name}."
        }

        btnQuizNext.visibility = View.VISIBLE
        btnQuizNext.text = if (currentIndex + 1 < pinpointTargets.size) "Următoarea →" else "Vezi rezultatul"
        btnQuizNext.setOnClickListener {
            currentIndex++
            if (currentIndex < pinpointTargets.size) {
                showPinpointRound()
            } else {
                store.recordPinpointScore(score)
                onProgressChanged()
                showResult(
                    title = "🎯 Atinge Structura pe Ochi",
                    bigScore = "$score / ${pinpointTargets.size}",
                    desc = if (score >= 6) "Excelent! Insigna „Țintaș de Precizie” este deblocată!" else "Mai exersează pe diagrama din Explorator pentru 6+!",
                    celebrate = score >= 6
                )
            }
        }
    }

    // --- MODE 2: DETECTIVE CLINICAL CASES ---
    private fun startDetective() {
        activeMode = Mode.DETECTIVE
        detectiveDeck = EyeData.clinicalCases.shuffled().map { OpticsLogic.shuffleCase(it) }
        currentIndex = 0
        score = 0
        preparePlayScreen(showDiagram = false, showPatient = true)
        showDetectiveCase()
    }

    private fun showDetectiveCase() {
        answeredCurrent = false
        val c = detectiveDeck[currentIndex]
        tvQuizStatus.text = "Pacient ${currentIndex + 1} / ${detectiveDeck.size} • Corecte: $score"
        quizProgressBar.setProgressCompat(((currentIndex + 1) * 100) / detectiveDeck.size, true)

        tvPatientHeader.text = "${c.patientEmoji} Pacient: ${c.patientName}"
        tvPatientQuote.text = c.symptoms
        tvQuizPrompt.text = c.question
        tvQuizExplain.visibility = View.GONE
        btnQuizNext.visibility = View.GONE
        quizDynamicArea.removeAllViews()

        c.options.forEachIndexed { idx, option ->
            val btn = createChoiceButton(option) {
                if (answeredCurrent) return@createChoiceButton
                answeredCurrent = true
                val ok = idx == c.correctIndex
                if (ok) score++
                tintChoiceButtons(idx, c.correctIndex)

                tvQuizExplain.visibility = View.VISIBLE
                tvQuizExplain.setBackgroundResource(
                    if (ok) R.drawable.bg_callout_green else R.drawable.bg_callout_coral
                )
                tvQuizExplain.text = (if (ok) "✓ Diagnostic corect! " else "✗ Atenție! ") + c.diagnosisNote

                btnQuizNext.visibility = View.VISIBLE
                btnQuizNext.text = if (currentIndex + 1 < detectiveDeck.size) "Următorul pacient →" else "Încheie garda →"
                btnQuizNext.setOnClickListener {
                    currentIndex++
                    if (currentIndex < detectiveDeck.size) {
                        showDetectiveCase()
                    } else {
                        store.recordDetectiveScore(score)
                        onProgressChanged()
                        showResult(
                            title = "🕵️ Detectivul Oftalmolog",
                            bigScore = "$score / ${detectiveDeck.size}",
                            desc = if (score >= 5) "Super doctor! Ai deblocat insigna „Detectiv Oftalmolog”!" else "Ai ajutat $score pacienți! Încearcă din nou pentru 5+!",
                            celebrate = score >= 5
                        )
                    }
                }
            }
            quizDynamicArea.addView(btn)
        }
    }

    // --- MODE 3: BLITZ 60s ---
    private fun startBlitz() {
        activeMode = Mode.BLITZ
        questionDeck = EyeData.quizQuestions.shuffled().map { OpticsLogic.shuffleQuestion(it) }
        currentIndex = 0
        score = 0
        combo = 0
        maxCombo = 0
        preparePlayScreen(showDiagram = false, showPatient = false)
        quizProgressBar.setProgressCompat(100, false)

        blitzTimer?.cancel()
        blitzTimer = object : CountDownTimer(60_000L, 1000L) {
            override fun onTick(ms: Long) {
                val sec = (ms / 1000L).toInt()
                tvQuizStatus.text = "⏱️ ${sec}s • Scor: $score • 🔥 x${combo.coerceAtLeast(1)}"
                quizProgressBar.setProgressCompat((sec * 100) / 60, true)
            }

            override fun onFinish() {
                if (activeMode == Mode.BLITZ) {
                    blitzTimer = null
                    store.recordBlitzScore(score)
                    onProgressChanged()
                    showResult(
                        title = "⚡ Timpul a expirat!",
                        bigScore = "$score puncte",
                        desc = "Combo maxim: 🔥 x$maxCombo",
                        celebrate = score >= 8
                    )
                }
            }
        }.start()

        showChoiceQuestion(isBlitz = true)
    }

    // --- MODE 5: EXAM (10 QUESTIONS) ---
    private fun startExam() {
        activeMode = Mode.EXAM
        questionDeck = EyeData.quizQuestions.shuffled().take(10).map { OpticsLogic.shuffleQuestion(it) }
        currentIndex = 0
        score = 0
        preparePlayScreen(showDiagram = false, showPatient = false)
        showChoiceQuestion(isBlitz = false)
    }

    private fun showChoiceQuestion(isBlitz: Boolean) {
        answeredCurrent = false
        if (currentIndex >= questionDeck.size) {
            if (isBlitz) {
                questionDeck = EyeData.quizQuestions.shuffled().map { OpticsLogic.shuffleQuestion(it) }
                currentIndex = 0
            } else {
                finishExam()
                return
            }
        }

        val q = questionDeck[currentIndex]
        if (!isBlitz) {
            tvQuizStatus.text = "Întrebarea ${currentIndex + 1} / ${questionDeck.size} • Corecte: $score"
            quizProgressBar.setProgressCompat(((currentIndex + 1) * 100) / questionDeck.size, true)
        }
        tvQuizPrompt.text = q.prompt
        tvQuizExplain.visibility = View.GONE
        btnQuizNext.visibility = View.GONE
        quizDynamicArea.removeAllViews()

        q.options.forEachIndexed { idx, option ->
            val btn = createChoiceButton(option) {
                handleChoiceAnswer(q, idx, isBlitz)
            }
            quizDynamicArea.addView(btn)
        }
    }

    private fun handleChoiceAnswer(q: QuizQuestion, chosen: Int, isBlitz: Boolean) {
        if (answeredCurrent) return
        answeredCurrent = true
        val ok = chosen == q.correctIndex

        if (isBlitz) {
            if (ok) {
                combo++
                if (combo > maxCombo) maxCombo = combo
                score += if (combo >= 3) 2 else 1
            } else {
                combo = 0
            }
        } else if (ok) {
            score++
        }

        tintChoiceButtons(chosen, q.correctIndex)

        tvQuizExplain.visibility = View.VISIBLE
        tvQuizExplain.setBackgroundResource(
            if (ok) R.drawable.bg_callout_green else R.drawable.bg_callout_coral
        )
        tvQuizExplain.text = (if (ok) "✓ Corect! " else "✗ Greșit! ") + q.explanation

        btnQuizNext.visibility = View.VISIBLE
        btnQuizNext.text = if (!isBlitz && currentIndex + 1 == questionDeck.size) {
            "Vezi rezultatul →"
        } else {
            "Următoarea →"
        }
        btnQuizNext.setOnClickListener {
            currentIndex++
            showChoiceQuestion(isBlitz)
        }
    }

    private fun finishExam() {
        store.recordExamScore(score)
        onProgressChanged()
        val msg = when {
            score == 10 -> "Excepțional! Ai răspuns perfect la toate întrebările de biologie! 🎓"
            score >= 8 -> "Foarte bine! Mai ai puțin până la 10/10 — aruncă o privire pe Cartonașele Rapide!"
            score >= 5 -> "Bine! Încearcă Exploratorul și Laboratorul ca să urci spre 9–10 corecte!"
            else -> "Început bun! Explorează diagrama ochiului și revino pentru un scor mult mai mare!"
        }
        showResult(
            title = "🏆 Rezultat Test Final",
            bigScore = "$score / ${questionDeck.size}",
            desc = "Ai răspuns corect la $score din ${questionDeck.size} întrebări.\n$msg",
            celebrate = score >= 8
        )
    }

    // --- MODE 4: ORDER PUZZLE ---
    private fun startOrderPuzzles() {
        activeMode = Mode.ORDER
        puzzleIndex = 0
        score = 0
        preparePlayScreen(showDiagram = false, showPatient = false)
        showOrderPuzzle()
    }

    private fun showOrderPuzzle() {
        answeredCurrent = false
        val puzzle = EyeData.orderPuzzles[puzzleIndex]
        chosenSteps.clear()
        shuffledPool = OpticsLogic.shuffleNonIdentical(puzzle.correctOrder)

        tvQuizStatus.text = "Puzzle ${puzzleIndex + 1} / ${EyeData.orderPuzzles.size}"
        quizProgressBar.setProgressCompat(((puzzleIndex + 1) * 100) / EyeData.orderPuzzles.size, true)
        tvQuizPrompt.text = "${puzzle.title}\n${puzzle.instruction}"
        tvQuizExplain.visibility = View.GONE
        btnQuizNext.visibility = View.GONE
        renderOrderArea(puzzle)
    }

    private fun renderOrderArea(puzzle: OrderPuzzle) {
        quizDynamicArea.removeAllViews()

        val header = TextView(context).apply {
            text = "Ordinea aleasă (atinge un pas pus ca să-l scoți):"
            setTextColor(context.getColor(R.color.text_secondary))
            textSize = 12f
        }
        quizDynamicArea.addView(header)

        if (chosenSteps.isEmpty()) {
            val empty = TextView(context).apply {
                text = "— Atinge pașii de mai jos în ordine —"
                setPadding(16, 16, 16, 16)
                setTextColor(context.getColor(R.color.text_secondary))
            }
            quizDynamicArea.addView(empty)
        } else {
            chosenSteps.forEachIndexed { idx, step ->
                val btn = MaterialButton(context).apply {
                    text = "${idx + 1}. $step  ✕"
                    isAllCaps = false
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { topMargin = 6 }
                    setOnClickListener {
                        if (!answeredCurrent) {
                            chosenSteps.removeAt(idx)
                            renderOrderArea(puzzle)
                        }
                    }
                }
                quizDynamicArea.addView(btn)
            }
        }

        val remaining = shuffledPool.filter { !chosenSteps.contains(it) }
        if (remaining.isNotEmpty()) {
            val poolLabel = TextView(context).apply {
                text = "Pași disponibili:"
                setPadding(0, 14, 0, 4)
                setTextColor(context.getColor(R.color.primary_dark))
                textSize = 13f
            }
            quizDynamicArea.addView(poolLabel)

            for (item in remaining) {
                val btn = createChoiceButton(item) {
                    if (!answeredCurrent) {
                        chosenSteps.add(item)
                        renderOrderArea(puzzle)
                    }
                }
                quizDynamicArea.addView(btn)
            }
        } else if (!answeredCurrent) {
            val checkBtn = MaterialButton(context).apply {
                text = "✓ Verifică ordinea"
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = 12 }
                setOnClickListener { checkOrderAnswer(puzzle) }
            }
            quizDynamicArea.addView(checkBtn)
        }
    }

    private fun checkOrderAnswer(puzzle: OrderPuzzle) {
        answeredCurrent = true
        val ok = chosenSteps == puzzle.correctOrder
        if (ok) {
            score++
            if (store.markPuzzleSolved(puzzle.id)) onProgressChanged()
        }

        tvQuizExplain.visibility = View.VISIBLE
        tvQuizExplain.setBackgroundResource(
            if (ok) R.drawable.bg_callout_green else R.drawable.bg_callout_coral
        )
        tvQuizExplain.text = if (ok) {
            "✓ Ordine perfectă! ${puzzle.explanation}"
        } else {
            "✗ Aproape! Ordinea corectă: ${puzzle.correctOrder.joinToString(" → ")}.\n${puzzle.explanation}"
        }

        btnQuizNext.visibility = View.VISIBLE
        btnQuizNext.text = if (puzzleIndex + 1 < EyeData.orderPuzzles.size) {
            "Următorul puzzle →"
        } else {
            "Vezi rezultatul"
        }
        btnQuizNext.setOnClickListener {
            puzzleIndex++
            if (puzzleIndex < EyeData.orderPuzzles.size) {
                showOrderPuzzle()
            } else {
                showResult(
                    title = "🧩 Ordonează Drumul!",
                    bigScore = "$score / ${EyeData.orderPuzzles.size}",
                    desc = "Ai rezolvat corect $score puzzle-uri de anatomie și optică!",
                    celebrate = score >= 3
                )
            }
        }
    }

    private fun createChoiceButton(label: String, onClick: () -> Unit): MaterialButton {
        return MaterialButton(
            context,
            null,
            com.google.android.material.R.attr.materialButtonOutlinedStyle
        ).apply {
            text = label
            isAllCaps = false
            textAlignment = View.TEXT_ALIGNMENT_TEXT_START
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 8 }
            setOnClickListener { onClick() }
        }
    }

    private fun tintChoiceButtons(chosen: Int, correct: Int) {
        val okBg = ColorStateList.valueOf(context.getColor(R.color.success_soft))
        val okFg = ColorStateList.valueOf(context.getColor(R.color.success))
        val errBg = ColorStateList.valueOf(context.getColor(R.color.coral_soft))
        val errFg = ColorStateList.valueOf(context.getColor(R.color.coral))

        for (i in 0 until quizDynamicArea.childCount) {
            val btn = quizDynamicArea.getChildAt(i) as? MaterialButton ?: continue
            if (i == correct) {
                btn.backgroundTintList = okBg
                btn.strokeColor = okFg
                btn.setTextColor(okFg)
            } else if (i == chosen) {
                btn.backgroundTintList = errBg
                btn.strokeColor = errFg
                btn.setTextColor(errFg)
            }
        }
    }

    private fun preparePlayScreen(showDiagram: Boolean, showPatient: Boolean) {
        menuContainer.visibility = View.GONE
        playContainer.visibility = View.VISIBLE
        cardQuizQuestion.visibility = View.VISIBLE
        cardQuizResult.visibility = View.GONE
        cardQuizDiagram.visibility = if (showDiagram) View.VISIBLE else View.GONE
        patientBanner.visibility = if (showPatient) View.VISIBLE else View.GONE
    }

    private fun showResult(title: String, bigScore: String, desc: String, celebrate: Boolean) {
        blitzTimer?.cancel()
        blitzTimer = null
        cardQuizDiagram.visibility = View.GONE
        patientBanner.visibility = View.GONE
        cardQuizQuestion.visibility = View.GONE
        cardQuizResult.visibility = View.VISIBLE
        tvResultTitle.text = title
        tvResultScore.text = bigScore
        tvResultDesc.text = desc
        if (celebrate) {
            confettiView.burst()
        } else {
            confettiView.visibility = View.GONE
        }
        refreshSummary()
    }
}

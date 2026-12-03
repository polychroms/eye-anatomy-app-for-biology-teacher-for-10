package ro.biologie.ochiul.ui

import android.content.Context
import android.os.CountDownTimer
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import ro.biologie.ochiul.R
import ro.biologie.ochiul.data.*
import ro.biologie.ochiul.views.EyeDiagramView

class QuizScreen(
    private val root: View,
    private val store: ProgressStore,
    private val onProgressChanged: () -> Unit
) {
    private enum class Mode { MENU, PINPOINT, BLITZ, ORDER, EXAM }

    private val context: Context = root.context
    private val menuContainer: LinearLayout = root.findViewById(R.id.quizMenuContainer)
    private val playContainer: LinearLayout = root.findViewById(R.id.quizPlayContainer)
    private val tvQuizBestSummary: TextView = root.findViewById(R.id.tvQuizBestSummary)

    private val btnQuizBack: MaterialButton = root.findViewById(R.id.btnQuizBack)
    private val tvQuizStatus: TextView = root.findViewById(R.id.tvQuizStatus)
    private val cardQuizDiagram: MaterialCardView = root.findViewById(R.id.cardQuizDiagram)
    private val eyeDiagramQuiz: EyeDiagramView = root.findViewById(R.id.eyeDiagramQuiz)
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

    private var activeMode: Mode = Mode.MENU
    private var blitzTimer: CountDownTimer? = null

    // Session state
    private var pinpointTargets: List<EyePart> = emptyList()
    private var questionDeck: List<QuizQuestion> = emptyList()
    private var currentIndex = 0
    private var score = 0
    private var combo = 0
    private var maxCombo = 0
    private var answeredCurrent = false

    // Order puzzle state
    private var puzzleIndex = 0
    private val chosenSteps = mutableListOf<String>()
    private var shuffledPool = listOf<String>()

    init {
        root.findViewById<View>(R.id.btnModePinpoint).setOnClickListener { startPinpoint() }
        root.findViewById<View>(R.id.btnModeBlitz).setOnClickListener { startBlitz() }
        root.findViewById<View>(R.id.btnModeOrder).setOnClickListener { startOrderPuzzles() }
        root.findViewById<View>(R.id.btnModeExam).setOnClickListener { startExam() }

        btnQuizBack.setOnClickListener { returnToMenu() }
        btnResultReplay.setOnClickListener {
            when (activeMode) {
                Mode.PINPOINT -> startPinpoint()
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

    fun returnToMenu() {
        blitzTimer?.cancel()
        blitzTimer = null
        activeMode = Mode.MENU
        menuContainer.visibility = View.VISIBLE
        playContainer.visibility = View.GONE
        refreshSummary()
    }

    fun refreshSummary() {
        val grade = store.bestExamGrade
        val gradeStr = if (grade > 0) "Nota $grade/10" else "neîncercat"
        tvQuizBestSummary.text =
            "Cea mai bună notă la test: $gradeStr • Record Atinge pe Ochi: ${store.bestPinpointScore}/8"
    }

    // --- MODE 1: PINPOINT ON EYE ---
    private fun startPinpoint() {
        activeMode = Mode.PINPOINT
        pinpointTargets = EyeData.parts.shuffled().take(8)
        currentIndex = 0
        score = 0
        preparePlayScreen(showDiagram = true)
        showPinpointRound()
    }

    private fun showPinpointRound() {
        answeredCurrent = false
        eyeDiagramQuiz.quizHighlightPart = null
        eyeDiagramQuiz.selectedPart = null
        eyeDiagramQuiz.invalidate()

        val target = pinpointTargets[currentIndex]
        tvQuizStatus.text = "Runda ${currentIndex + 1} / ${pinpointTargets.size} • Scor: $score"
        tvQuizPrompt.text = "🎯 Atinge pe desen: ${target.name}"
        quizDynamicArea.removeAllViews()
        tvQuizExplain.visibility = View.GONE
        btnQuizNext.visibility = View.GONE
    }

    private fun handlePinpointTap(nx: Float, ny: Float, directHit: EyePartId?) {
        if (activeMode != Mode.PINPOINT || answeredCurrent) return
        val target = pinpointTargets[currentIndex]
        val isCorrect = OpticsLogic.isQuizTapCorrect(nx, ny, target.id)
        // Ignore stray taps on empty white margin unless close to target
        if (!isCorrect && directHit == null) return

        answeredCurrent = true
        if (isCorrect) score++

        eyeDiagramQuiz.quizHighlightPart = target.id
        eyeDiagramQuiz.quizHighlightCorrect = isCorrect
        eyeDiagramQuiz.invalidate()

        tvQuizExplain.visibility = View.VISIBLE
        if (isCorrect) {
            tvQuizExplain.setBackgroundColor(context.getColor(R.color.success_soft))
            tvQuizExplain.text = "✓ Bravo! Ai găsit exact ${target.name}!"
        } else {
            val tappedName = directHit?.let { EyeData.partById(it).name } ?: "altă zonă"
            tvQuizExplain.setBackgroundColor(context.getColor(R.color.coral_soft))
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
                    desc = "Ai câștigat +${score * 8} XP! ${if (score >= 6) "Insigna „Țintaș de Precizie” deblocată!" else "Mai exersează în Explorator pentru 6+!"}"
                )
            }
        }
    }

    // --- MODE 2: BLITZ 60s ---
    private fun startBlitz() {
        activeMode = Mode.BLITZ
        questionDeck = EyeData.quizQuestions.shuffled()
        currentIndex = 0
        score = 0
        combo = 0
        maxCombo = 0
        preparePlayScreen(showDiagram = false)

        blitzTimer?.cancel()
        blitzTimer = object : CountDownTimer(60_000L, 1000L) {
            override fun onTick(ms: Long) {
                val sec = (ms / 1000L).toInt()
                tvQuizStatus.text = "⏱️ ${sec}s • Scor: $score • 🔥 x${combo.coerceAtLeast(1)}"
            }

            override fun onFinish() {
                if (activeMode == Mode.BLITZ) {
                    store.recordBlitzScore(score)
                    onProgressChanged()
                    showResult(
                        title = "⚡ Timpul a expirat!",
                        bigScore = "$score puncte",
                        desc = "Combo maxim: 🔥 x$maxCombo • Ai primit +${score * 5} XP!"
                    )
                }
            }
        }.start()

        showChoiceQuestion(isBlitz = true)
    }

    // --- MODE 4: EXAM FOR NOTA 10 ---
    private fun startExam() {
        activeMode = Mode.EXAM
        questionDeck = EyeData.quizQuestions.shuffled().take(10)
        currentIndex = 0
        score = 0
        preparePlayScreen(showDiagram = false)
        showChoiceQuestion(isBlitz = false)
    }

    private fun showChoiceQuestion(isBlitz: Boolean) {
        answeredCurrent = false
        if (currentIndex >= questionDeck.size) {
            if (isBlitz) {
                questionDeck = EyeData.quizQuestions.shuffled()
                currentIndex = 0
            } else {
                finishExam()
                return
            }
        }

        val q = questionDeck[currentIndex]
        if (!isBlitz) {
            tvQuizStatus.text = "Întrebarea ${currentIndex + 1} / ${questionDeck.size}"
        }
        tvQuizPrompt.text = q.prompt
        tvQuizExplain.visibility = View.GONE
        btnQuizNext.visibility = View.GONE
        quizDynamicArea.removeAllViews()

        q.options.forEachIndexed { idx, option ->
            val btn = MaterialButton(
                context,
                null,
                com.google.android.material.R.attr.materialButtonOutlinedStyle
            ).apply {
                text = option
                isAllCaps = false
                textAlignment = View.TEXT_ALIGNMENT_TEXT_START
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = 8 }
                setOnClickListener { handleChoiceAnswer(q, idx, isBlitz) }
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

        // Highlight option buttons
        for (i in 0 until quizDynamicArea.childCount) {
            val btn = quizDynamicArea.getChildAt(i) as? MaterialButton ?: continue
            btn.isEnabled = false
            if (i == q.correctIndex) {
                btn.setBackgroundColor(context.getColor(R.color.success_soft))
                btn.setTextColor(context.getColor(R.color.success))
            } else if (i == chosen && !ok) {
                btn.setBackgroundColor(context.getColor(R.color.coral_soft))
                btn.setTextColor(context.getColor(R.color.coral))
            }
        }

        tvQuizExplain.visibility = View.VISIBLE
        tvQuizExplain.setBackgroundColor(
            context.getColor(if (ok) R.color.success_soft else R.color.coral_soft)
        )
        tvQuizExplain.text = (if (ok) "✓ Corect! " else "✗ Greșit! ") + q.explanation

        btnQuizNext.visibility = View.VISIBLE
        btnQuizNext.text = if (!isBlitz && currentIndex + 1 == questionDeck.size) {
            "Calculează Nota →"
        } else {
            "Următoarea →"
        }
        btnQuizNext.setOnClickListener {
            currentIndex++
            showChoiceQuestion(isBlitz)
        }
    }

    private fun finishExam() {
        val grade = OpticsLogic.calculateRomanianGrade(score, questionDeck.size)
        store.recordExamGrade(grade)
        onProgressChanged()
        val msg = when {
            grade == 10 -> "Excepțional! Ești pregătit(ă) de NOTA 10 la doamna/domnul profesor de biologie! 🎓"
            grade >= 8 -> "Foarte bine! Mai ai puțin până la 10 — aruncă o privire pe Fișa de Recapitulare!"
            grade >= 5 -> "Bine, ai trecut! Încearcă Exploratorul și Laboratorul ca să urci spre 9–10!"
            else -> "Început bun! Explorează diagrama ochiului și revino pentru o notă mult mai mare!"
        }
        showResult(
            title = "🏆 Diplomă la Biologie",
            bigScore = "Nota $grade / 10",
            desc = "Ai răspuns corect la $score din ${questionDeck.size} întrebări (+${grade * 10} XP).\n$msg"
        )
    }

    // --- MODE 3: ORDER PUZZLE ---
    private fun startOrderPuzzles() {
        activeMode = Mode.ORDER
        puzzleIndex = 0
        score = 0
        preparePlayScreen(showDiagram = false)
        showOrderPuzzle()
    }

    private fun showOrderPuzzle() {
        answeredCurrent = false
        val puzzle = EyeData.orderPuzzles[puzzleIndex]
        chosenSteps.clear()
        shuffledPool = puzzle.correctOrder.shuffled()

        tvQuizStatus.text = "Puzzle ${puzzleIndex + 1} / ${EyeData.orderPuzzles.size}"
        tvQuizPrompt.text = "${puzzle.title}\n${puzzle.instruction}"
        tvQuizExplain.visibility = View.GONE
        btnQuizNext.visibility = View.GONE
        renderOrderArea(puzzle)
    }

    private fun renderOrderArea(puzzle: OrderPuzzle) {
        quizDynamicArea.removeAllViews()

        // Selected sequence display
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
                    text = "${idx + 1}. $step"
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

        // Remaining pool buttons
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
                val btn = MaterialButton(
                    context,
                    null,
                    com.google.android.material.R.attr.materialButtonOutlinedStyle
                ).apply {
                    text = item
                    isAllCaps = false
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { topMargin = 6 }
                    setOnClickListener {
                        if (!answeredCurrent) {
                            chosenSteps.add(item)
                            renderOrderArea(puzzle)
                        }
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
        tvQuizExplain.setBackgroundColor(
            context.getColor(if (ok) R.color.success_soft else R.color.coral_soft)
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
                    desc = "Ai rezolvat corect $score puzzle-uri de anatomie și optică!"
                )
            }
        }
    }

    private fun preparePlayScreen(showDiagram: Boolean) {
        menuContainer.visibility = View.GONE
        playContainer.visibility = View.VISIBLE
        cardQuizQuestion.visibility = View.VISIBLE
        cardQuizResult.visibility = View.GONE
        cardQuizDiagram.visibility = if (showDiagram) View.VISIBLE else View.GONE
    }

    private fun showResult(title: String, bigScore: String, desc: String) {
        blitzTimer?.cancel()
        cardQuizDiagram.visibility = View.GONE
        cardQuizQuestion.visibility = View.GONE
        cardQuizResult.visibility = View.VISIBLE
        tvResultTitle.text = title
        tvResultScore.text = bigScore
        tvResultDesc.text = desc
        refreshSummary()
    }
}

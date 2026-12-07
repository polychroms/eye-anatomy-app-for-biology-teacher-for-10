package ro.biologie.ochiul.data

import kotlin.math.hypot
import kotlin.random.Random

/**
 * Pure geometry, shuffling, and physiological simulation math calibrated to the 1200x896
 * anatomical eye cross-section illustration (aspect ratio ~1.3393:1).
 */
object OpticsLogic {

    const val DIAGRAM_ASPECT = 1200f / 896f
    const val EYE_CX = 0.500f
    const val EYE_CY = 0.500f
    const val RETINA_BACK_X = 0.728f

    private fun aspectDist(x1: Float, y1: Float, x2: Float, y2: Float): Float {
        return hypot((x1 - x2) * DIAGRAM_ASPECT, y1 - y2)
    }

    /**
     * Maps normalized image coordinates (0..1, 0..1) on eye_anatomy_diagram.webp
     * to the anatomical structure under the user's finger.
     */
    fun hitTestNormalized(nx: Float, ny: Float): EyePartId? {
        if (nx !in 0f..1f || ny !in 0f..1f) return null

        // 1. Small high-priority posterior landmarks
        if (aspectDist(nx, ny, 0.753f, 0.498f) <= 0.048f) return EyePartId.PATA_GALBENA
        if (aspectDist(nx, ny, 0.734f, 0.600f) <= 0.052f) return EyePartId.PATA_OARBA

        // 2. Pupil opening (between upper y=0.454 and lower y=0.546 iris flaps)
        if (nx in 0.228f..0.268f && ny in 0.454f..0.546f) return EyePartId.PUPILA

        // 3. Upper and lower iris flaps
        if (nx in 0.224f..0.272f && (ny in 0.308f..0.454f || ny in 0.546f..0.692f)) {
            return EyePartId.IRIS
        }

        // 4. Biconvex crystalline lens
        val dxLens = (nx - 0.315f) / 0.052f
        val dyLens = (ny - 0.500f) / 0.148f
        if (dxLens * dxLens + dyLens * dyLens <= 1.0f) return EyePartId.CRISTALIN

        // 5. Ciliary body (pleated crimson muscle & zonule region top/bottom)
        if (nx in 0.246f..0.342f && (ny in 0.202f..0.345f || ny in 0.655f..0.798f)) {
            return EyePartId.CORP_CILIAR
        }

        // 6. Optic nerve bundle exiting right-downward
        if (distanceToSegmentAspect(nx, ny, 0.745f, 0.598f, 0.915f, 0.678f) <= 0.068f) {
            return EyePartId.NERV_OPTIC
        }

        // 7. Anterior cornea dome (tightened ny so eyelids at y<=0.31 or y>=0.69 hit ANEXE!)
        val distCornea = aspectDist(nx, ny, 0.360f, 0.500f)
        if (nx < 0.238f && ny in 0.312f..0.688f && distCornea in 0.238f..0.292f) {
            return EyePartId.CORNEEA
        }

        // 8. Aqueous humor (anterior chamber between cornea and iris/lens)
        if (nx in 0.168f..0.264f && ny in 0.318f..0.682f && distCornea < 0.242f) {
            return EyePartId.UMOARE_APOASA
        }

        // 9. Annexes: extraocular rectus muscles, lacrimal gland, eyelids & eyelashes
        if (isInsideAnnexes(nx, ny)) return EyePartId.ANEXE

        // 10. Concentric eyeball tunics around center (0.500, 0.500)
        val rEye = aspectDist(nx, ny, EYE_CX, EYE_CY)
        val cosAngle = if (rEye > 0.001f) ((nx - EYE_CX) * DIAGRAM_ASPECT) / rEye else 0f
        if (cosAngle > -0.62f) {
            when {
                rEye in 0.322f..0.367f -> return EyePartId.RETINA
                rEye in 0.367f..0.391f -> return EyePartId.COROIDA
                rEye in 0.391f..0.428f -> return EyePartId.SCLEROTICA
            }
        }

        // 11. Vitreous body filling central cavity
        if (rEye < 0.335f && nx >= 0.335f) return EyePartId.UMOARE_VITROASA

        return null
    }

    /**
     * Checks whether a user tap in "Atinge Structura pe Ochi" quiz mode counts as correct.
     */
    fun isQuizTapCorrect(nx: Float, ny: Float, expected: EyePartId): Boolean {
        if (nx !in 0f..1f || ny !in 0f..1f) return false
        val direct = hitTestNormalized(nx, ny)
        if (direct == expected) return true

        val rEye = aspectDist(nx, ny, EYE_CX, EYE_CY)
        val cosAngle = if (rEye > 0.001f) ((nx - EYE_CX) * DIAGRAM_ASPECT) / rEye else 0f

        return when (expected) {
            EyePartId.SCLEROTICA -> cosAngle > -0.64f && rEye in 0.376f..0.445f
            EyePartId.COROIDA -> cosAngle > -0.64f && rEye in 0.348f..0.408f
            EyePartId.RETINA -> (cosAngle > -0.62f && rEye in 0.305f..0.382f) ||
                aspectDist(nx, ny, 0.753f, 0.498f) <= 0.055f
            EyePartId.CORNEEA -> nx < 0.245f && ny in 0.295f..0.705f &&
                aspectDist(nx, ny, 0.360f, 0.500f) in 0.220f..0.310f
            EyePartId.UMOARE_APOASA -> nx in 0.155f..0.272f && ny in 0.305f..0.695f &&
                aspectDist(nx, ny, 0.360f, 0.500f) < 0.262f
            EyePartId.IRIS -> nx in 0.212f..0.282f && (ny in 0.295f..0.460f || ny in 0.540f..0.705f)
            EyePartId.PUPILA -> nx in 0.218f..0.280f && ny in 0.442f..0.558f
            EyePartId.CRISTALIN -> {
                val dx = (nx - 0.315f) / 0.065f
                val dy = (ny - 0.500f) / 0.165f
                dx * dx + dy * dy <= 1.0f
            }
            EyePartId.CORP_CILIAR -> nx in 0.235f..0.355f && (ny in 0.190f..0.360f || ny in 0.640f..0.810f)
            EyePartId.PATA_GALBENA -> aspectDist(nx, ny, 0.753f, 0.498f) <= 0.068f
            EyePartId.PATA_OARBA -> aspectDist(nx, ny, 0.734f, 0.600f) <= 0.070f
            EyePartId.NERV_OPTIC -> distanceToSegmentAspect(nx, ny, 0.725f, 0.598f, 0.925f, 0.682f) <= 0.085f
            EyePartId.UMOARE_VITROASA -> rEye < 0.355f && nx >= 0.320f
            EyePartId.ANEXE -> isInsideAnnexes(nx, ny, pad = 0.025f)
        }
    }

    private fun isInsideAnnexes(nx: Float, ny: Float, pad: Float = 0f): Boolean {
        if (distanceToSegmentAspect(nx, ny, 0.35f, 0.145f, 0.55f, 0.045f) <= 0.055f + pad) return true
        if (distanceToSegmentAspect(nx, ny, 0.35f, 0.855f, 0.55f, 0.955f) <= 0.055f + pad) return true
        if (aspectDist(nx, ny, 0.285f, 0.185f) <= 0.062f + pad) return true
        if (nx in (0.085f - pad)..(0.245f + pad) &&
            (ny in (0.175f - pad)..(0.350f + pad) || ny in (0.650f - pad)..(0.845f + pad))
        ) return true
        return false
    }

    /**
     * Returns normalized anchor coordinates (0..1, 0..1) aligned directly onto eye_anatomy_diagram.webp.
     */
    fun partAnchor(id: EyePartId): Pair<Float, Float> = when (id) {
        EyePartId.SCLEROTICA -> 0.680f to 0.827f
        EyePartId.CORNEEA -> 0.163f to 0.495f
        EyePartId.COROIDA -> 0.600f to 0.146f
        EyePartId.CORP_CILIAR -> 0.290f to 0.268f
        EyePartId.IRIS -> 0.248f to 0.390f
        EyePartId.PUPILA -> 0.250f to 0.500f
        EyePartId.CRISTALIN -> 0.315f to 0.500f
        EyePartId.UMOARE_APOASA -> 0.212f to 0.495f
        EyePartId.UMOARE_VITROASA -> 0.520f to 0.500f
        EyePartId.RETINA -> 0.645f to 0.203f
        EyePartId.PATA_GALBENA -> 0.753f to 0.498f
        EyePartId.PATA_OARBA -> 0.734f to 0.600f
        EyePartId.NERV_OPTIC -> 0.835f to 0.638f
        EyePartId.ANEXE -> 0.465f to 0.055f
    }

    /**
     * Secondary markers shown when Organe Anexe is selected so students see all accessory organs.
     */
    val annexSubAnchors: List<Triple<Float, Float, String>> = listOf(
        Triple(0.285f, 0.185f, "Glandă lacrimală"),
        Triple(0.185f, 0.260f, "Pleoapă & gene"),
        Triple(0.465f, 0.925f, "Mușchi inferior")
    )

    /**
     * Shuffles multiple-choice options while preserving the right answer index.
     * Leaves 2-option Myth/Truth questions in fixed order ("ADEVĂRAT" / "MIT").
     */
    fun shuffleQuestion(q: QuizQuestion, random: Random = Random.Default): QuizQuestion {
        if (q.isMyth || q.options.size <= 2) return q
        val indexed = q.options.mapIndexed { i, text -> i to text }.shuffled(random)
        val newCorrect = indexed.indexOfFirst { it.first == q.correctIndex }
        return q.copy(
            options = indexed.map { it.second },
            correctIndex = newCorrect
        )
    }

    /**
     * Shuffles clinical case options while preserving the right diagnosis index.
     */
    fun shuffleCase(c: ClinicalCase, random: Random = Random.Default): ClinicalCase {
        val indexed = c.options.mapIndexed { i, text -> i to text }.shuffled(random)
        val newCorrect = indexed.indexOfFirst { it.first == c.correctIndex }
        return c.copy(
            options = indexed.map { it.second },
            correctIndex = newCorrect
        )
    }

    /**
     * Guarantees an ordering puzzle pool never starts in the already-solved sequence.
     */
    fun shuffleNonIdentical(items: List<String>, random: Random = Random.Default): List<String> {
        if (items.size <= 1) return items
        repeat(12) {
            val candidate = items.shuffled(random)
            if (candidate != items) return candidate
        }
        return items.asReversed()
    }

    fun pupilDiameterMm(brightness01: Float): Float {
        val clamped = brightness01.coerceIn(0f, 1f)
        return 8.0f - clamped * 6.0f
    }

    fun pupilRadiusRatio(brightness01: Float): Float {
        val clamped = brightness01.coerceIn(0f, 1f)
        return 0.56f - clamped * 0.38f
    }

    fun calculateFocalX(
        defect: EyeDefect,
        nearFactor01: Float,
        glassesOn: Boolean
    ): Float {
        val near = nearFactor01.coerceIn(0f, 1f)
        return when (defect) {
            EyeDefect.NORMAL -> RETINA_BACK_X
            EyeDefect.MIOPIE -> {
                if (glassesOn) RETINA_BACK_X
                else RETINA_BACK_X - (0.085f + (1f - near) * 0.045f)
            }
            EyeDefect.HIPERMETROPIE -> {
                if (glassesOn) RETINA_BACK_X
                else RETINA_BACK_X + (0.075f + near * 0.055f)
            }
        }
    }

    const val MIN_UI_SCALE = 0.65f
    const val MAX_UI_SCALE = 1.15f
    const val DEFAULT_ZOOM_PROGRESS = 35

    fun clampUiScale(scale: Float): Float = scale.coerceIn(MIN_UI_SCALE, MAX_UI_SCALE)

    fun uiScaleFromProgress(progress: Int): Float {
        return clampUiScale((65 + progress.coerceIn(0, 50)) / 100f)
    }

    fun cappedCanvasHeight(rawHeight: Int, screenHeightPx: Int, minHeight: Int = 240): Int {
        val maxH = (screenHeightPx * 0.36f).toInt().coerceAtLeast(minHeight)
        return minOf(rawHeight, maxH).coerceAtLeast(minHeight)
    }

    private fun distanceToSegmentAspect(
        px: Float,
        py: Float,
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float
    ): Float {
        val apx = px * DIAGRAM_ASPECT
        val ax1 = x1 * DIAGRAM_ASPECT
        val ax2 = x2 * DIAGRAM_ASPECT
        val dx = ax2 - ax1
        val dy = y2 - y1
        val lenSq = dx * dx + dy * dy
        if (lenSq == 0f) return hypot(apx - ax1, py - y1)
        val t = (((apx - ax1) * dx + (py - y1) * dy) / lenSq).coerceIn(0f, 1f)
        return hypot(apx - (ax1 + t * dx), py - (y1 + t * dy))
    }
}

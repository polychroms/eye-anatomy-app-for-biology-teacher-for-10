package ro.biologie.ochiul.data

import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Pure geometry and physiological simulation math shared by the interactive views and unit tests.
 */
object OpticsLogic {

    const val EYE_CX = 0.48f
    const val EYE_CY = 0.50f
    const val RETINA_BACK_X = 0.728f

    /**
     * Maps normalized canvas coordinates (0..1, 0..1) on the sagittal cross-section diagram
     * to the anatomical structure under the user's finger.
     */
    fun hitTestNormalized(nx: Float, ny: Float): EyePartId? {
        if (nx !in 0f..1f || ny !in 0f..1f) return null

        // 1. Small/precise anatomical landmarks checked first so large cavities never swallow them
        if (hypot(nx - 0.732f, ny - 0.50f) <= 0.052f) return EyePartId.PATA_GALBENA
        if (hypot(nx - 0.708f, ny - 0.618f) <= 0.052f) return EyePartId.PATA_OARBA

        // Pupil opening at center of iris
        if (nx in 0.165f..0.242f && ny in 0.440f..0.560f) return EyePartId.PUPILA

        // Upper and lower iris flaps
        if (nx in 0.165f..0.242f && (ny in 0.315f..0.440f || ny in 0.560f..0.685f)) {
            return EyePartId.IRIS
        }

        // Biconvex lens (Cristalin)
        val dxLens = (nx - 0.282f) / 0.048f
        val dyLens = (ny - 0.50f) / 0.115f
        if (dxLens * dxLens + dyLens * dyLens <= 1.0f) return EyePartId.CRISTALIN

        // Ciliary body (top & bottom muscular thickenings)
        if (hypot(nx - 0.238f, ny - 0.305f) <= 0.055f ||
            hypot(nx - 0.238f, ny - 0.695f) <= 0.055f
        ) {
            return EyePartId.CORP_CILIAR
        }

        // Optic nerve tract exiting toward bottom-right
        if (distanceToSegment(nx, ny, 0.72f, 0.62f, 0.96f, 0.69f) <= 0.062f) {
            return EyePartId.NERV_OPTIC
        }

        // Anterior cornea dome (centered around x=0.33, y=0.50 with radius ~0.225)
        val distCorneaCenter = hypot(nx - 0.33f, ny - 0.50f)
        if (nx < 0.215f && ny in 0.28f..0.72f && distCorneaCenter in 0.195f..0.258f) {
            return EyePartId.CORNEEA
        }

        // Aqueous humor (anterior chamber between cornea and iris/lens)
        if (nx in 0.125f..0.245f && ny in 0.315f..0.685f && distCorneaCenter < 0.205f) {
            return EyePartId.UMOARE_APOASA
        }

        // Extrinsic muscles (top/bottom) and front eyelids/lacrimal icon
        if ((nx in 0.46f..0.80f && (ny in 0.08f..0.162f || ny in 0.838f..0.92f)) ||
            (nx in 0.05f..0.22f && (ny in 0.13f..0.275f || ny in 0.725f..0.87f))
        ) {
            return EyePartId.ANEXE
        }

        // Concentric layers on the main eyeball sphere (avoiding anterior opening)
        val distEyeball = hypot(nx - EYE_CX, ny - EYE_CY)
        val cosAngle = if (distEyeball > 0.001f) (nx - EYE_CX) / distEyeball else 0f
        if (cosAngle > -0.78f) {
            when {
                distEyeball in 0.225f..0.276f -> return EyePartId.RETINA
                distEyeball in 0.276f..0.312f -> return EyePartId.COROIDA
                distEyeball in 0.312f..0.365f -> return EyePartId.SCLEROTICA
            }
        }

        // Vitreous humor inside central cavity
        if (distEyeball < 0.245f && nx >= 0.29f) return EyePartId.UMOARE_VITROASA

        return null
    }

    /**
     * Returns normalized anchor coordinates (0..1, 0..1) used to draw selection halos & labels.
     */
    fun partAnchor(id: EyePartId): Pair<Float, Float> = when (id) {
        EyePartId.SCLEROTICA -> 0.36f to 0.195f
        EyePartId.CORNEEA -> 0.125f to 0.43f
        EyePartId.COROIDA -> 0.65f to 0.245f
        EyePartId.CORP_CILIAR -> 0.238f to 0.305f
        EyePartId.IRIS -> 0.202f to 0.385f
        EyePartId.PUPILA -> 0.202f to 0.50f
        EyePartId.CRISTALIN -> 0.282f to 0.50f
        EyePartId.UMOARE_APOASA -> 0.150f to 0.50f
        EyePartId.UMOARE_VITROASA -> 0.50f to 0.50f
        EyePartId.RETINA -> 0.63f to 0.715f
        EyePartId.PATA_GALBENA -> 0.732f to 0.50f
        EyePartId.PATA_OARBA -> 0.708f to 0.618f
        EyePartId.NERV_OPTIC -> 0.85f to 0.658f
        EyePartId.ANEXE -> 0.58f to 0.125f
    }

    /**
     * Maps normalized brightness (0 = dark night, 1 = bright sun) to pupil diameter in mm (8.0mm .. 2.0mm).
     */
    fun pupilDiameterMm(brightness01: Float): Float {
        val clamped = brightness01.coerceIn(0f, 1f)
        return 8.0f - clamped * 6.0f
    }

    /**
     * Maps normalized brightness (0..1) to relative pupil radius inside the iris (0.56 .. 0.18).
     */
    fun pupilRadiusRatio(brightness01: Float): Float {
        val clamped = brightness01.coerceIn(0f, 1f)
        return 0.56f - clamped * 0.38f
    }

    /**
     * Computes normalized focal plane X position in the Optics Simulator.
     * Retina back sits at [RETINA_BACK_X] (0.728f).
     * Returns < RETINA_BACK_X for myopia without glasses, > RETINA_BACK_X for hyperopia without glasses,
     * and snaps onto [RETINA_BACK_X] when glasses are active or normal eye accommodates.
     */
    fun calculateFocalX(
        defect: EyeDefect,
        nearFactor01: Float,
        glassesOn: Boolean
    ): Float {
        val near = nearFactor01.coerceIn(0f, 1f)
        return when (defect) {
            EyeDefect.NORMAL -> RETINA_BACK_X // accommodation keeps focus sharp on retina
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

    /**
     * Romanian school grade calculation on the 1..10 scale.
     */
    fun calculateRomanianGrade(correct: Int, total: Int): Int {
        if (total <= 0 || correct <= 0) return 1
        return ((correct.toDouble() / total.toDouble()) * 10.0).roundToInt().coerceIn(1, 10)
    }

    /**
     * Estimates student's current biology grade (4..10) from overall exploration & quiz mastery.
     */
    fun estimateOverallNota(
        discoveredCount: Int,
        totalParts: Int,
        bestExamGrade: Int,
        labsDone: Int
    ): Int {
        val exploreShare = if (totalParts > 0) (discoveredCount.toFloat() / totalParts).coerceIn(0f, 1f) else 0f
        val labShare = (labsDone / 4f).coerceIn(0f, 1f)
        val examShare = (bestExamGrade / 10f).coerceIn(0f, 1f)
        val raw = 4f + exploreShare * 2.5f + labShare * 1.5f + examShare * 2.0f
        return maxOf(bestExamGrade, raw.roundToInt()).coerceIn(4, 10)
    }

    private fun distanceToSegment(
        px: Float,
        py: Float,
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float
    ): Float {
        val dx = x2 - x1
        val dy = y2 - y1
        val lenSq = dx * dx + dy * dy
        if (lenSq == 0f) return hypot(px - x1, py - y1)
        val t = (((px - x1) * dx + (py - y1) * dy) / lenSq).coerceIn(0f, 1f)
        return hypot(px - (x1 + t * dx), py - (y1 + t * dy))
    }
}

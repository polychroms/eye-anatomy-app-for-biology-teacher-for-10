package ro.biologie.ochiul

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import ro.biologie.ochiul.data.*

class OpticsAndDataTest {

    @Test
    fun `every anatomical part anchor resolves to itself in hit testing`() {
        for (part in EyeData.parts) {
            val (ax, ay) = OpticsLogic.partAnchor(part.id)
            val hit = OpticsLogic.hitTestNormalized(ax, ay)
            assertEquals(part.id, hit, "Anchor for ${part.id} ($ax, $ay) should hit itself")
        }
        assertNull(OpticsLogic.hitTestNormalized(-0.1f, 0.5f))
        assertNull(OpticsLogic.hitTestNormalized(0.95f, 0.1f))
    }

    @Test
    fun `pinpoint quiz grants thumb-width tolerance without false positives`() {
        for (part in EyeData.parts) {
            val (ax, ay) = OpticsLogic.partAnchor(part.id)
            assertTrue(OpticsLogic.isQuizTapCorrect(ax, ay, part.id))
        }
        // Slightly off-center on choroid edge still accepted as Coroida
        assertTrue(OpticsLogic.isQuizTapCorrect(0.600f, 0.132f, EyePartId.COROIDA))
        // Tapping macula when asked for Retina is valid (macula is part of retina)
        assertTrue(OpticsLogic.isQuizTapCorrect(0.753f, 0.498f, EyePartId.RETINA))
        // Tapping lacrimal gland or lower rectus muscle accepted as Anexe
        assertTrue(OpticsLogic.isQuizTapCorrect(0.285f, 0.185f, EyePartId.ANEXE))
        assertTrue(OpticsLogic.isQuizTapCorrect(0.465f, 0.910f, EyePartId.ANEXE))
        // Far away tap on cornea must NOT pass as Nerv Optic
        assertFalse(OpticsLogic.isQuizTapCorrect(0.163f, 0.495f, EyePartId.NERV_OPTIC))
    }

    @Test
    fun `all 14 anatomical parts and quiz decks are valid and non-empty`() {
        assertEquals(14, EyeData.parts.size)
        assertEquals(EyePartId.entries.size, EyeData.parts.map { it.id }.toSet().size)
        for (part in EyeData.parts) {
            assertTrue(part.name.isNotBlank())
            assertTrue(part.summary.isNotBlank())
            assertTrue(part.funFact.isNotBlank())
            assertTrue(part.miniOptions.size >= 2)
            assertTrue(part.miniCorrectIndex in part.miniOptions.indices)
        }

        assertTrue(EyeData.quizQuestions.size >= 25)
        for (q in EyeData.quizQuestions) {
            assertTrue(q.prompt.isNotBlank())
            assertTrue(q.options.size >= 2)
            assertTrue(q.correctIndex in q.options.indices)
            assertTrue(q.explanation.isNotBlank())
        }

        assertEquals(4, EyeData.orderPuzzles.size)
        for (p in EyeData.orderPuzzles) {
            assertTrue(p.correctOrder.size >= 3)
        }
    }

    @Test
    fun `pupil shrinks in bright light and dilates in darkness`() {
        val darkMm = OpticsLogic.pupilDiameterMm(0f)
        val brightMm = OpticsLogic.pupilDiameterMm(1f)
        assertEquals(8.0f, darkMm, 0.01f)
        assertEquals(2.0f, brightMm, 0.01f)
        assertTrue(OpticsLogic.pupilRadiusRatio(0f) > OpticsLogic.pupilRadiusRatio(1f))
    }

    @Test
    fun `focal point logic matches normal, myopia, hyperopia, and glasses correction`() {
        assertEquals(
            OpticsLogic.RETINA_BACK_X,
            OpticsLogic.calculateFocalX(EyeDefect.NORMAL, 0.8f, false),
            0.001f
        )
        // Myopia focuses IN FRONT of retina without glasses, snaps to retina with glasses
        val myopiaNoGlasses = OpticsLogic.calculateFocalX(EyeDefect.MIOPIE, 0.2f, false)
        assertTrue(myopiaNoGlasses < OpticsLogic.RETINA_BACK_X)
        assertEquals(
            OpticsLogic.RETINA_BACK_X,
            OpticsLogic.calculateFocalX(EyeDefect.MIOPIE, 0.2f, true),
            0.001f
        )

        // Hyperopia focuses BEHIND retina without glasses, snaps to retina with glasses
        val hyperNoGlasses = OpticsLogic.calculateFocalX(EyeDefect.HIPERMETROPIE, 0.9f, false)
        assertTrue(hyperNoGlasses > OpticsLogic.RETINA_BACK_X)
        assertEquals(
            OpticsLogic.RETINA_BACK_X,
            OpticsLogic.calculateFocalX(EyeDefect.HIPERMETROPIE, 0.9f, true),
            0.001f
        )
    }

    @Test
    fun `romanian grade and progress estimation stay within school bounds`() {
        assertEquals(1, OpticsLogic.calculateRomanianGrade(0, 10))
        assertEquals(5, OpticsLogic.calculateRomanianGrade(5, 10))
        assertEquals(10, OpticsLogic.calculateRomanianGrade(10, 10))

        assertEquals(4, OpticsLogic.estimateOverallNota(0, 14, 0, 0))
        assertEquals(10, OpticsLogic.estimateOverallNota(14, 14, 10, 4))
    }
}

package ro.biologie.ochiul

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import ro.biologie.ochiul.data.*
import kotlin.random.Random

class OpticsAndDataTest {

    @Test
    fun `every anatomical part anchor resolves to itself and eyelids do not collide with cornea`() {
        for (part in EyeData.parts) {
            val (ax, ay) = OpticsLogic.partAnchor(part.id)
            val hit = OpticsLogic.hitTestNormalized(ax, ay)
            assertEquals(part.id, hit, "Anchor for ${part.id} ($ax, $ay) should hit itself")
        }
        // Upper and lower eyelids at x=0.20, y=0.29 / 0.71 must resolve to ANEXE, not CORNEEA
        assertEquals(EyePartId.ANEXE, OpticsLogic.hitTestNormalized(0.20f, 0.29f))
        assertEquals(EyePartId.ANEXE, OpticsLogic.hitTestNormalized(0.20f, 0.71f))
        assertNull(OpticsLogic.hitTestNormalized(-0.1f, 0.5f))
        assertNull(OpticsLogic.hitTestNormalized(0.95f, 0.1f))
    }

    @Test
    fun `pinpoint quiz grants thumb-width tolerance without false positives`() {
        for (part in EyeData.parts) {
            val (ax, ay) = OpticsLogic.partAnchor(part.id)
            assertTrue(OpticsLogic.isQuizTapCorrect(ax, ay, part.id))
        }
        assertTrue(OpticsLogic.isQuizTapCorrect(0.600f, 0.132f, EyePartId.COROIDA))
        assertTrue(OpticsLogic.isQuizTapCorrect(0.753f, 0.498f, EyePartId.RETINA))
        assertTrue(OpticsLogic.isQuizTapCorrect(0.285f, 0.185f, EyePartId.ANEXE))
        assertTrue(OpticsLogic.isQuizTapCorrect(0.465f, 0.910f, EyePartId.ANEXE))
        assertFalse(OpticsLogic.isQuizTapCorrect(0.163f, 0.495f, EyePartId.NERV_OPTIC))
    }

    @Test
    fun `all anatomical parts, clinical cases, flashcards, and quiz decks are valid`() {
        assertEquals(14, EyeData.parts.size)
        assertEquals(EyePartId.entries.size, EyeData.parts.map { it.id }.toSet().size)
        for (part in EyeData.parts) {
            assertTrue(part.name.isNotBlank())
            assertTrue(part.cameraAnalogy.isNotBlank())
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

        assertEquals(6, EyeData.clinicalCases.size)
        for (c in EyeData.clinicalCases) {
            assertTrue(c.patientName.isNotBlank())
            assertTrue(c.symptoms.isNotBlank())
            assertTrue(c.options.size == 4)
            assertTrue(c.correctIndex in c.options.indices)
        }

        assertTrue(EyeData.flashcards.size >= 8)
        for (f in EyeData.flashcards) {
            assertTrue(f.term.isNotBlank())
            assertTrue(f.definition.isNotBlank())
        }

        assertEquals(4, EyeData.orderPuzzles.size)
    }

    @Test
    fun `option shuffling preserves right answer and order puzzles never start solved`() {
        val rnd = Random(42)
        for (q in EyeData.quizQuestions) {
            val expectedAnswer = q.options[q.correctIndex]
            repeat(15) {
                val sq = OpticsLogic.shuffleQuestion(q, rnd)
                assertEquals(expectedAnswer, sq.options[sq.correctIndex])
                if (q.isMyth) {
                    assertEquals(q.options, sq.options)
                }
            }
        }

        for (c in EyeData.clinicalCases) {
            val expectedDiagnosis = c.options[c.correctIndex]
            repeat(15) {
                val sc = OpticsLogic.shuffleCase(c, rnd)
                assertEquals(expectedDiagnosis, sc.options[sc.correctIndex])
            }
        }

        for (puzzle in EyeData.orderPuzzles) {
            repeat(50) {
                val pool = OpticsLogic.shuffleNonIdentical(puzzle.correctOrder, rnd)
                assertNotEquals(puzzle.correctOrder, pool)
                assertEquals(puzzle.correctOrder.toSet(), pool.toSet())
            }
        }
    }

    @Test
    fun `pupil and focal point physics behave accurately`() {
        assertEquals(8.0f, OpticsLogic.pupilDiameterMm(0f), 0.01f)
        assertEquals(2.0f, OpticsLogic.pupilDiameterMm(1f), 0.01f)
        assertTrue(OpticsLogic.pupilRadiusRatio(0f) > OpticsLogic.pupilRadiusRatio(1f))

        assertEquals(
            OpticsLogic.RETINA_BACK_X,
            OpticsLogic.calculateFocalX(EyeDefect.NORMAL, 0.8f, false),
            0.001f
        )
        assertTrue(OpticsLogic.calculateFocalX(EyeDefect.MIOPIE, 0.2f, false) < OpticsLogic.RETINA_BACK_X)
        assertEquals(
            OpticsLogic.RETINA_BACK_X,
            OpticsLogic.calculateFocalX(EyeDefect.MIOPIE, 0.2f, true),
            0.001f
        )
        assertTrue(OpticsLogic.calculateFocalX(EyeDefect.HIPERMETROPIE, 0.9f, false) > OpticsLogic.RETINA_BACK_X)
        assertEquals(
            OpticsLogic.RETINA_BACK_X,
            OpticsLogic.calculateFocalX(EyeDefect.HIPERMETROPIE, 0.9f, true),
            0.001f
        )
    }

    @Test
    fun `progress store tracks session state in memory and resets cleanly`() {
        val store = ProgressStore()
        assertTrue(store.markPartDiscovered(EyePartId.CORNEEA))
        assertFalse(store.markPartDiscovered(EyePartId.CORNEEA))
        store.recordExamScore(10)
        store.recordDetectiveScore(5)
        assertTrue(store.isBadgeUnlocked("perfect_10"))
        assertTrue(store.isBadgeUnlocked("detective_ace"))
        store.resetAll()
        assertEquals(0, store.discoveredParts().size)
        assertEquals(0, store.bestExamScore)
        assertEquals(0, store.bestDetectiveScore)
        assertFalse(store.isBadgeUnlocked("perfect_10"))
    }

    @Test
    fun `ui zoom slider mapping and canvas height caps stay within bounds`() {
        assertEquals(0.65f, OpticsLogic.uiScaleFromProgress(0), 0.001f)
        assertEquals(1.00f, OpticsLogic.uiScaleFromProgress(OpticsLogic.DEFAULT_ZOOM_PROGRESS), 0.001f)
        assertEquals(1.15f, OpticsLogic.uiScaleFromProgress(50), 0.001f)
        assertEquals(0.65f, OpticsLogic.clampUiScale(0.2f), 0.001f)
        assertEquals(1.15f, OpticsLogic.clampUiScale(2.5f), 0.001f)

        assertEquals(864, OpticsLogic.cappedCanvasHeight(1150, 2400))
        assertEquals(600, OpticsLogic.cappedCanvasHeight(600, 2400))
        assertEquals(240, OpticsLogic.cappedCanvasHeight(100, 1000))
    }

    @Test
    fun `updater semver comparison and GitHub release JSON parsing work reliably`() {
        assertTrue(UpdateLogic.isNewerVersion("v1.4.0", "1.3.1"))
        assertTrue(UpdateLogic.isNewerVersion("v1.10.0", "1.9.9"))
        assertFalse(UpdateLogic.isNewerVersion("v1.4.0", "1.4.0"))
        assertFalse(UpdateLogic.isNewerVersion("v1.3.0", "1.4.0"))

        val validJson = """
            {
              "tag_name": "v1.4.0",
              "draft": false,
              "body": "Auto updater added",
              "assets": [
                {"name": "notes.txt", "browser_download_url": "https://example.com/notes.txt", "size": 100},
                {"name": "OchiulMagic-v1.4.0.apk", "browser_download_url": "https://github.com/polychroms/eye-anatomy-app-for-biology-teacher-for-10/releases/download/v1.4.0/OchiulMagic-v1.4.0.apk", "size": 4900000}
              ]
            }
        """.trimIndent()
        val parsed = UpdateLogic.parseReleaseJson(validJson)
        assertNotNull(parsed)
        assertEquals("v1.4.0", parsed!!.tagName)
        assertTrue(parsed.apkUrl.endsWith(".apk"))
        assertEquals(4900000L, parsed.sizeBytes)

        // Reject HTTP (non-HTTPS) APK links and drafts
        val insecureJson = """{"tag_name":"v2.0.0","assets":[{"name":"app.apk","browser_download_url":"http://insecure.example/app.apk"}]}"""
        assertNull(UpdateLogic.parseReleaseJson(insecureJson))
        val draftJson = """{"tag_name":"v2.0.0","draft":true,"assets":[{"name":"app.apk","browser_download_url":"https://example.com/app.apk"}]}"""
        assertNull(UpdateLogic.parseReleaseJson(draftJson))
    }
}

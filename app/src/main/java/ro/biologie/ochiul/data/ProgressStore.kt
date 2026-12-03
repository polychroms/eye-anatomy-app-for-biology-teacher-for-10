package ro.biologie.ochiul.data

/**
 * In-memory session progress tracker with zero disk persistence.
 */
class ProgressStore {

    var bestExamScore: Int = 0
        private set

    var bestPinpointScore: Int = 0
        private set

    var bestBlitzScore: Int = 0
        private set

    var bestDetectiveScore: Int = 0
        private set

    private val discovered = mutableSetOf<String>()
    private val miniSolved = mutableSetOf<String>()
    private val labsDone = mutableSetOf<String>()
    private val puzzlesDone = mutableSetOf<String>()

    fun discoveredParts(): Set<String> = discovered.toSet()

    fun miniQuizSolved(): Set<String> = miniSolved.toSet()

    fun completedLabs(): Set<String> = labsDone.toSet()

    fun solvedPuzzles(): Set<String> = puzzlesDone.toSet()

    fun markPartDiscovered(id: EyePartId): Boolean = discovered.add(id.name)

    fun markMiniQuizSolved(id: EyePartId): Boolean = miniSolved.add(id.name)

    fun markLabCompleted(labId: String): Boolean = labsDone.add(labId)

    fun markPuzzleSolved(puzzleId: String): Boolean = puzzlesDone.add(puzzleId)

    fun recordPinpointScore(score: Int) {
        if (score > bestPinpointScore) bestPinpointScore = score
    }

    fun recordBlitzScore(score: Int) {
        if (score > bestBlitzScore) bestBlitzScore = score
    }

    fun recordDetectiveScore(score: Int) {
        if (score > bestDetectiveScore) bestDetectiveScore = score
    }

    fun recordExamScore(score: Int) {
        if (score > bestExamScore) bestExamScore = score
    }

    fun isBadgeUnlocked(badgeId: String): Boolean = when (badgeId) {
        "explorer_5" -> discovered.size >= 5
        "explorer_all" -> discovered.size >= EyeData.parts.size
        "lab_scientist" -> labsDone.size >= 4
        "pinpoint_ace" -> bestPinpointScore >= 6
        "detective_ace" -> bestDetectiveScore >= 5
        "puzzle_master" -> puzzlesDone.size >= EyeData.orderPuzzles.size
        "perfect_10" -> bestExamScore >= 10
        else -> false
    }

    fun resetAll() {
        bestExamScore = 0
        bestPinpointScore = 0
        bestBlitzScore = 0
        bestDetectiveScore = 0
        discovered.clear()
        miniSolved.clear()
        labsDone.clear()
        puzzlesDone.clear()
    }
}

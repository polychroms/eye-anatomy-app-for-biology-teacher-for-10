package ro.biologie.ochiul.data

import android.content.Context
import android.content.SharedPreferences

/**
 * Lightweight SharedPreferences persistence for discovered anatomical parts,
 * completed labs, best quiz scores, and unlocked badges.
 */
class ProgressStore(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("ochiul_magic_prefs", Context.MODE_PRIVATE)

    var bestExamScore: Int
        get() = prefs.getInt(KEY_BEST_EXAM, 0)
        private set(value) = prefs.edit().putInt(KEY_BEST_EXAM, value).apply()

    var bestPinpointScore: Int
        get() = prefs.getInt(KEY_BEST_PINPOINT, 0)
        private set(value) = prefs.edit().putInt(KEY_BEST_PINPOINT, value).apply()

    var bestBlitzScore: Int
        get() = prefs.getInt(KEY_BEST_BLITZ, 0)
        private set(value) = prefs.edit().putInt(KEY_BEST_BLITZ, value).apply()

    fun discoveredParts(): Set<String> =
        prefs.getStringSet(KEY_DISCOVERED, emptySet())?.toSet() ?: emptySet()

    fun miniQuizSolved(): Set<String> =
        prefs.getStringSet(KEY_MINI_SOLVED, emptySet())?.toSet() ?: emptySet()

    fun completedLabs(): Set<String> =
        prefs.getStringSet(KEY_LABS_DONE, emptySet())?.toSet() ?: emptySet()

    fun solvedPuzzles(): Set<String> =
        prefs.getStringSet(KEY_PUZZLES_DONE, emptySet())?.toSet() ?: emptySet()

    fun markPartDiscovered(id: EyePartId): Boolean {
        val current = discoveredParts().toMutableSet()
        if (!current.add(id.name)) return false
        prefs.edit().putStringSet(KEY_DISCOVERED, current).apply()
        return true
    }

    fun markMiniQuizSolved(id: EyePartId): Boolean {
        val current = miniQuizSolved().toMutableSet()
        if (!current.add(id.name)) return false
        prefs.edit().putStringSet(KEY_MINI_SOLVED, current).apply()
        return true
    }

    fun markLabCompleted(labId: String): Boolean {
        val current = completedLabs().toMutableSet()
        if (!current.add(labId)) return false
        prefs.edit().putStringSet(KEY_LABS_DONE, current).apply()
        return true
    }

    fun markPuzzleSolved(puzzleId: String): Boolean {
        val current = solvedPuzzles().toMutableSet()
        if (!current.add(puzzleId)) return false
        prefs.edit().putStringSet(KEY_PUZZLES_DONE, current).apply()
        return true
    }

    fun recordPinpointScore(score: Int) {
        if (score > bestPinpointScore) bestPinpointScore = score
    }

    fun recordBlitzScore(score: Int) {
        if (score > bestBlitzScore) bestBlitzScore = score
    }

    fun recordExamScore(score: Int) {
        if (score > bestExamScore) bestExamScore = score
    }

    fun isBadgeUnlocked(badgeId: String): Boolean = when (badgeId) {
        "explorer_5" -> discoveredParts().size >= 5
        "explorer_all" -> discoveredParts().size >= EyeData.parts.size
        "lab_scientist" -> completedLabs().size >= 4
        "pinpoint_ace" -> bestPinpointScore >= 6
        "puzzle_master" -> solvedPuzzles().size >= EyeData.orderPuzzles.size
        "perfect_10" -> bestExamScore >= 10
        else -> false
    }

    fun resetAll() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val KEY_BEST_EXAM = "best_exam_score"
        private const val KEY_BEST_PINPOINT = "best_pinpoint"
        private const val KEY_BEST_BLITZ = "best_blitz"
        private const val KEY_DISCOVERED = "discovered_parts"
        private const val KEY_MINI_SOLVED = "mini_solved"
        private const val KEY_LABS_DONE = "labs_done"
        private const val KEY_PUZZLES_DONE = "puzzles_done"
    }
}

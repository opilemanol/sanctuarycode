package app.hosted.us_central1.studio__studio_1812582796_d4d3d.twa.data

import android.content.Context
import androidx.core.content.edit
import java.time.LocalDate

class AppPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("sanctuary_2027", Context.MODE_PRIVATE)

    var darkTheme: Boolean
        get() = prefs.getBoolean("dark_theme", false)
        set(value) = prefs.edit { putBoolean("dark_theme", value) }

    var fontSizeSp: Float
        get() = prefs.getFloat("font_size", 16f)
        set(value) = prefs.edit { putFloat("font_size", value) }

    var selectedDate: String
        get() = prefs.getString("selected_date", LocalDate.now().toString()) ?: LocalDate.now().toString()
        set(value) = prefs.edit { putString("selected_date", value) }

    fun markRead(date: String) {
        val read = prefs.getStringSet("read_dates", emptySet())?.toMutableSet() ?: mutableSetOf()
        read.add(date)
        prefs.edit { putStringSet("read_dates", read) }
        updateStreak(date)
    }

    fun isRead(date: String): Boolean =
        prefs.getStringSet("read_dates", emptySet())?.contains(date) == true

    fun toggleBookmark(date: String) {
        val bookmarks = prefs.getStringSet("bookmarks", emptySet())?.toMutableSet() ?: mutableSetOf()
        if (!bookmarks.add(date)) bookmarks.remove(date)
        prefs.edit { putStringSet("bookmarks", bookmarks) }
    }

    fun isBookmarked(date: String): Boolean =
        prefs.getStringSet("bookmarks", emptySet())?.contains(date) == true

    fun streak(): Int = prefs.getInt("streak", 0)

    fun quizStreak(): Int = prefs.getInt("quiz_streak", 0)

    fun quizRoundsCompleted(): Int = prefs.getInt("quiz_rounds", 0)

    fun quizBestPercent(): Int = prefs.getInt("quiz_best_percent", 0)

    fun quizBookBestPercent(book: String): Int =
        prefs.getInt("quiz_book_best_percent_$book", 0)

    fun recordQuizRound(book: String, score: Int, total: Int) {
        val today = LocalDate.now()
        val lastPlayed = prefs.getString("last_quiz_date", null)?.let {
            runCatching { LocalDate.parse(it) }.getOrNull()
        }
        val streak = when (lastPlayed) {
            today -> quizStreak()
            today.minusDays(1) -> quizStreak() + 1
            else -> 1
        }
        val percent = if (total > 0) score * 100 / total else 0
        prefs.edit {
            putInt("quiz_rounds", quizRoundsCompleted() + 1)
            putInt("quiz_best_percent", maxOf(quizBestPercent(), percent))
            putInt(
                "quiz_book_best_percent_$book",
                maxOf(quizBookBestPercent(book), percent)
            )
            putInt("quiz_streak", streak)
            putString("last_quiz_date", today.toString())
        }
    }

    var hasSeenReviewPrompt: Boolean
        get() = prefs.getBoolean("has_seen_review_prompt", false)
        set(value) = prefs.edit { putBoolean("has_seen_review_prompt", value) }

    private fun updateStreak(date: String) {
        val today = LocalDate.parse(date)
        val last = prefs.getString("last_read_date", null)?.let {
            runCatching { LocalDate.parse(it) }.getOrNull()
        }
        val current = prefs.getInt("streak", 0)
        val next = when {
            last == null -> 1
            !today.isAfter(last.plusDays(1)) && !today.isBefore(last.minusDays(1)) -> maxOf(1, current + if (today.isAfter(last)) 1 else 0)
            else -> 1
        }
        prefs.edit {
            putInt("streak", next)
            putString("last_read_date", date)
        }
    }

    fun saveJottings(json: String) = prefs.edit { putString("jottings", json) }
    fun jottingsJson(): String = prefs.getString("jottings", "[]") ?: "[]"
}

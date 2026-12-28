package app.hosted.us_central1.studio__studio_1812582796_d4d3d.twa.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.time.LocalDate

class DevotionalRepository(private val context: Context) {
    private val devotionals: List<Devotional> by lazy {
        val json = context.assets.open("devotionals_2027.json").bufferedReader().use { it.readText() }
        Gson().fromJson(json, object : TypeToken<List<Devotional>>() {}.type)
    }

    fun getForDate(date: LocalDate): Devotional {
        return devotionals.firstOrNull { it.date == date.toString() }
            ?: devotionals.firstOrNull { it.date == date.withMonth(1).withDayOfMonth(1).toString() }
            ?: devotionals.firstOrNull()
            ?: Devotional(
                date = date.toString(),
                title = "Peace for Today",
                scripture_ref = "Psalm 46:10",
                memory_verse = "Be still, and know that I am God.",
                body = "Take one quiet moment to rest in God's presence. Receive grace for today and hope for what comes next.",
                prayer = "God, guide me in peace and give me wisdom for today.",
                topic = "Peace"
            )
    }

    fun getAll(): List<Devotional> = devotionals
}

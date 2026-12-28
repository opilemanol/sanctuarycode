package app.hosted.us_central1.studio__studio_1812582796_d4d3d.twa.data

import com.google.gson.annotations.SerializedName

data class Devotional(
    val date: String,
    val title: String,
    val scripture_ref: String,
    val memory_verse: String,
    val body: String,
    val prayer: String,
    val topic: String
) {
    val bibleReading: String get() = scripture_ref
}

data class Jotting(
    val id: Long,
    val title: String,
    val content: String,
    val updatedAt: Long
)

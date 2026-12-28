package app.hosted.us_central1.studio__studio_1812582796_d4d3d.twa.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

internal object QuizResultImage {
    fun create(context: Context, topic: String, score: Int, total: Int): Uri {
        val bitmap = Bitmap.createBitmap(1080, 1350, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                0f,
                1080f,
                1350f,
                intArrayOf(0xFF182A49.toInt(), 0xFF354D72.toInt(), 0xFF1F385C.toInt()),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, 1080f, 1350f, backgroundPaint)

        val gold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFE6C47A.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 5f
        }
        canvas.drawCircle(540f, 190f, 55f, gold)
        gold.style = Paint.Style.FILL
        canvas.drawRect(534f, 158f, 546f, 222f, gold)
        canvas.drawRect(514f, 178f, 566f, 190f, gold)

        val white = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFBF4.toInt()
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }
        white.textSize = 39f
        canvas.drawText("SANCTUARY DEVOTIONAL", 540f, 300f, white)
        white.textSize = 28f
        white.letterSpacing = 0.12f
        canvas.drawText("SCRIPTURE CHALLENGE", 540f, 355f, white)

        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFBF4.toInt() }
        canvas.drawRoundRect(RectF(80f, 420f, 1000f, 1030f), 44f, 44f, cardPaint)

        val navy = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF25395B.toInt()
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }
        navy.textSize = 31f
        canvas.drawText(topic.uppercase(), 540f, 510f, navy)
        navy.textSize = 132f
        navy.typeface = Typeface.create("sans-serif", Typeface.BOLD)
        canvas.drawText("$score/$total", 540f, 710f, navy)
        navy.textSize = 30f
        navy.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        canvas.drawText("CORRECT ANSWERS", 540f, 772f, navy)

        val goldFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFB38739.toInt()
            textAlign = Paint.Align.CENTER
            textSize = 34f
            typeface = Typeface.create("serif", Typeface.ITALIC)
        }
        val encouragement = when {
            total > 0 && score == total -> "A perfect round. Keep growing in wisdom."
            total > 0 && score * 2 >= total -> "Every question is a step in your journey."
            else -> "Keep exploring Scripture. Your next round awaits."
        }
        canvas.drawText(encouragement, 540f, 875f, goldFill)
        navy.textSize = 30f
        canvas.drawText("Can you beat this score?", 540f, 963f, navy)

        white.textSize = 29f
        canvas.drawText("Play again in Sanctuary Devotional", 540f, 1140f, white)
        white.textSize = 25f
        canvas.drawText("A quiet place to read, reflect, and grow.", 540f, 1190f, white)

        val directory = File(context.cacheDir, "shared_quiz_results")
        if (!directory.exists() && !directory.mkdirs()) {
            bitmap.recycle()
            throw IOException("Could not prepare the quiz result image.")
        }
        val imageFile = File(directory, "quiz-${System.currentTimeMillis()}.png")
        try {
            FileOutputStream(imageFile).use { output ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                    throw IOException("Could not encode the quiz result image.")
                }
            }
        } finally {
            bitmap.recycle()
        }
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            imageFile
        )
    }
}

package app.hosted.us_central1.studio__studio_1812582796_d4d3d.twa.ui

import android.content.ClipData
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import app.hosted.us_central1.studio__studio_1812582796_d4d3d.twa.BuildConfig
import app.hosted.us_central1.studio__studio_1812582796_d4d3d.twa.R
import app.hosted.us_central1.studio__studio_1812582796_d4d3d.twa.ads.SanctuaryAds
import app.hosted.us_central1.studio__studio_1812582796_d4d3d.twa.data.AppPreferences
import app.hosted.us_central1.studio__studio_1812582796_d4d3d.twa.databinding.FragmentQuizBinding
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.nativead.MediaView
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdView
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.material.button.MaterialButton
import com.google.gson.Gson
import com.google.gson.JsonParser
import com.google.gson.annotations.SerializedName
import java.io.IOException

data class QuizCatalog(val categories: List<QuizCategory>)
data class QuizCategory(
    @SerializedName(value = "book", alternate = ["bookName"])
    val book: String,
    val questions: List<QuizQuestion>
)
data class QuizQuestion(
    val id: String? = null,
    val question: String? = null,
    val questionText: String? = null,
    val options: List<String>,
    val correct_index: Int? = null,
    val correctAnswerIndex: Int? = null,
    val explanation: String,
    val verseReference: String? = null
) {
    val displayQuestion: String
        get() = questionText ?: question ?: ""

    val correctIndex: Int
        get() = correctAnswerIndex ?: correct_index ?: -1
}

class QuizFragment : Fragment() {
    private var binding: FragmentQuizBinding? = null
    private lateinit var preferences: AppPreferences
    private var categories = emptyList<QuizCategory>()
    private var roundQuestions = emptyList<QuizQuestion>()
    private var questionIndex = 0
    private var score = 0
    private var answered = false
    private var hintUsed = false
    private var selectedAnswers = emptyList<Int?>()
    private var questionTimesMs = emptyList<Long>()
    private var roundStartedAt = 0L
    private var questionStartedAt = 0L
    private var roundFinishedAt = 0L
    private var isSubmitting = false
    private val timerHandler = Handler(Looper.getMainLooper())
    private val timerRunnable = object : Runnable {
        override fun run() {
            val b = binding ?: return
            if (roundStartedAt == 0L || roundFinishedAt != 0L || answered) return
            b.quizTimerText.text =
                "TIME THIS QUESTION  ${formatDuration(SystemClock.elapsedRealtime() - questionStartedAt)}"
            timerHandler.postDelayed(this, 1000L)
        }
    }
    private var rewardedAd: RewardedAd? = null
    private var isLoadingRewardedAd = false
    private var nativeAd: NativeAd? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val b = FragmentQuizBinding.inflate(inflater, container, false)
        binding = b
        preferences = AppPreferences(requireContext())
        val json = requireContext().assets.open("bible_quiz_topics.json").bufferedReader().use { it.readText() }
        val gson = Gson()
        val root = JsonParser.parseString(json)
        categories = if (
            root.isJsonArray &&
            root.asJsonArray.firstOrNull()?.takeIf { it.isJsonObject }?.asJsonObject?.has("questions") == true
        ) {
            gson.fromJson(root, Array<QuizCategory>::class.java).toList()
        } else if (root.isJsonArray) {
            listOf(
                QuizCategory(
                    book = "Bible Quiz",
                    questions = gson.fromJson(root, Array<QuizQuestion>::class.java).toList()
                )
            )
        } else {
            gson.fromJson(json, QuizCatalog::class.java).categories
        }
        b.bookSpinner.adapter = android.widget.ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            categories.map { it.book }
        )
        b.bookSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: android.widget.AdapterView<*>,
                view: View?,
                position: Int,
                id: Long
            ) {
                startRound(position)
            }

            override fun onNothingSelected(parent: android.widget.AdapterView<*>) = Unit
        }
        b.hintButton.setOnClickListener { requestHint() }
        b.nextButton.setOnClickListener { advanceQuestion() }
        b.shareResultButton.setOnClickListener { shareResult() }
        b.playAgainButton.setOnClickListener {
            startRound(b.bookSpinner.selectedItemPosition)
        }
        b.rateAppButton.setOnClickListener { showReviewPrompt() }
        updateStats()
        loadRewardedAd()
        loadNativeAd()
        return b.root
    }

    private fun startRound(categoryPosition: Int) {
        val category = categories.getOrNull(categoryPosition) ?: return
        roundQuestions = category.questions.shuffled()
        questionIndex = 0
        score = 0
        selectedAnswers = List(roundQuestions.size) { null }
        questionTimesMs = List(roundQuestions.size) { 0L }
        roundStartedAt = SystemClock.elapsedRealtime()
        questionStartedAt = roundStartedAt
        roundFinishedAt = 0L
        isSubmitting = false
        timerHandler.removeCallbacks(timerRunnable)
        updateStats()
        showQuestion()
    }

    private fun showQuestion() {
        val b = binding ?: return
        if (questionIndex !in roundQuestions.indices) {
            showResults()
            return
        }
        answered = false
        hintUsed = false
        questionStartedAt = SystemClock.elapsedRealtime()
        val question = roundQuestions[questionIndex]
        b.quizProgress.max = roundQuestions.size
        b.quizProgress.progress = questionIndex + 1
        b.quizProgressText.text = "QUESTION ${questionIndex + 1} OF ${roundQuestions.size}"
        b.quizQuestion.text = question.displayQuestion
        b.quizFeedback.text = ""
        b.quizOptions.removeAllViews()
        b.nextButton.visibility = View.GONE
        b.hintButton.visibility = View.VISIBLE
        b.hintButton.isEnabled = true
        b.hintButton.text = "Watch an ad for a hint"
        b.resultActions.visibility = View.GONE
        timerHandler.removeCallbacks(timerRunnable)
        timerHandler.post(timerRunnable)

        question.options.mapIndexed { index, text -> index to text }.shuffled().forEach { (answerIndex, text) ->
            val option = MaterialButton(requireContext()).apply {
                this.text = text
                isAllCaps = false
                gravity = Gravity.START or Gravity.CENTER_VERTICAL
                textSize = 14f
                cornerRadius = dp(12)
                insetTop = 0
                insetBottom = 0
                backgroundTintList = ColorStateList.valueOf(Color.WHITE)
                strokeColor = ColorStateList.valueOf(0xFFE0D9CC.toInt())
                strokeWidth = dp(1)
                setTextColor(0xFF2E436B.toInt())
                tag = answerIndex == question.correctIndex
                setOnClickListener { selectAnswer(answerIndex, this) }
            }
            b.quizOptions.addView(
                option,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    dp(48)
                ).apply { bottomMargin = dp(4) }
            )
        }
    }

    private fun selectAnswer(answerIndex: Int, selectedOption: MaterialButton) {
        if (answered) return
        answered = true
        val b = binding ?: return
        val question = roundQuestions[questionIndex]
        val correct = answerIndex == question.correctIndex
        selectedOption.apply {
            isSelected = true
            backgroundTintList =
                ColorStateList.valueOf(requireContext().getColor(R.color.quiz_option_selected))
            strokeColor = ColorStateList.valueOf(requireContext().getColor(R.color.navy))
            strokeWidth = dp(2)
        }
        selectedAnswers = selectedAnswers.toMutableList().also { it[questionIndex] = answerIndex }
        questionTimesMs = questionTimesMs.toMutableList().also {
            it[questionIndex] = SystemClock.elapsedRealtime() - questionStartedAt
        }
        timerHandler.removeCallbacks(timerRunnable)
        b.quizTimerText.text = "TIME THIS QUESTION  ${formatDuration(questionTimesMs[questionIndex])}"
        if (correct) score++
        for (index in 0 until b.quizOptions.childCount) {
            b.quizOptions.getChildAt(index).isEnabled = false
        }
        b.quizFeedback.text = ""
        b.hintButton.visibility = View.GONE
        b.nextButton.text = if (questionIndex == roundQuestions.lastIndex) "Submit quiz" else "Next question"
        b.nextButton.visibility = View.VISIBLE
    }

    private fun advanceQuestion() {
        if (questionIndex == roundQuestions.lastIndex) {
            submitRound()
        } else {
            questionIndex++
            showQuestion()
        }
    }

    private fun submitRound() {
        if (isSubmitting) return
        val b = binding ?: return
        isSubmitting = true
        roundFinishedAt = SystemClock.elapsedRealtime()
        timerHandler.removeCallbacks(timerRunnable)
        b.quizTimerText.text =
            "TOTAL TIME  ${formatDuration(roundFinishedAt - roundStartedAt)}"
        b.nextButton.text = "Preparing your result..."
        b.nextButton.isEnabled = false
        b.bookSpinner.isEnabled = false
        SanctuaryAds.showInterstitial(requireActivity()) {
            if (binding != null) showResults()
        }
    }

    private fun showResults() {
        val b = binding ?: return
        timerHandler.removeCallbacks(timerRunnable)
        val category = categories.getOrNull(b.bookSpinner.selectedItemPosition) ?: return
        preferences.recordQuizRound(category.book, score, roundQuestions.size)
        updateStats()
        b.quizProgress.max = roundQuestions.size
        b.quizProgress.progress = roundQuestions.size
        b.quizProgressText.text = "CHALLENGE COMPLETE"
        b.quizTimerText.text =
            "TOTAL TIME  ${formatDuration(roundFinishedAt - roundStartedAt)}"
        b.quizQuestion.text = "A thoughtful round."
        b.quizOptions.removeAllViews()
        val encouragement = when {
            score == roundQuestions.size -> "A perfect score. Your Scripture knowledge is flourishing."
            score * 2 >= roundQuestions.size -> "Well done. Keep exploring and growing in wisdom."
            else -> "Every round is a chance to learn something new. Try again."
        }
        val corrections = roundQuestions.mapIndexed { index, question ->
            val selected = selectedAnswers.getOrNull(index)?.let { question.options.getOrNull(it) }
                ?: "No answer"
            val correctAnswer = question.options.getOrNull(question.correctIndex).orEmpty()
            "${index + 1}. ${question.displayQuestion}\n" +
                "Your answer: $selected\n" +
                "Correct answer: $correctAnswer\n" +
                "Time: ${formatDuration(questionTimesMs.getOrElse(index) { 0L })}\n" +
                question.explanation
        }.joinToString("\n\n")
        b.quizFeedback.setTextColor(0xFF2E436B.toInt())
        b.quizFeedback.text = "$encouragement\n\nCORRECTIONS\n\n$corrections"
        b.hintButton.visibility = View.GONE
        b.nextButton.visibility = View.GONE
        b.bookSpinner.isEnabled = true
        b.resultScoreText.text =
            "$score / ${roundQuestions.size} correct\nTotal time: ${formatDuration(roundFinishedAt - roundStartedAt)}"
        b.resultActions.visibility = View.VISIBLE
        if (!preferences.hasSeenReviewPrompt) {
            preferences.hasSeenReviewPrompt = true
            b.root.postDelayed({
                if (binding != null) showReviewPrompt()
            }, 650)
        }
    }

    private fun requestHint() {
        val b = binding ?: return
        val ad = rewardedAd
        if (ad == null) {
            b.quizFeedback.setTextColor(0xFF8A4B3E.toInt())
            b.quizFeedback.text = if (isLoadingRewardedAd) {
                "Your hint is getting ready. Try again in a moment."
            } else {
                "A hint ad is unavailable right now. Please try again shortly."
            }
            loadRewardedAd()
            return
        }

        rewardedAd = null
        var rewardGranted = false
        ad.fullScreenContentCallback = object : com.google.android.gms.ads.FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                if (!rewardGranted) {
                    binding?.quizFeedback?.text = "Watch the full ad to unlock your hint."
                }
                loadRewardedAd()
            }

            override fun onAdFailedToShowFullScreenContent(error: com.google.android.gms.ads.AdError) {
                Log.w(TAG, "Rewarded ad failed to show: ${error.message}")
                binding?.quizFeedback?.text = "Your hint could not be loaded. Please try again."
                loadRewardedAd()
            }
        }
        ad.show(requireActivity()) {
            rewardGranted = true
            if (binding != null) revealHint()
        }
    }

    private fun revealHint() {
        if (hintUsed) return
        val b = binding ?: return
        hintUsed = true
        val incorrectOptions = (0 until b.quizOptions.childCount)
            .map { b.quizOptions.getChildAt(it) }
            .filter { it.tag != true }
            .shuffled()
            .drop(1)
        incorrectOptions.forEach { it.visibility = View.GONE }
        b.hintButton.text = "Hint unlocked"
        b.hintButton.isEnabled = false
        b.quizFeedback.setTextColor(0xFF2E436B.toInt())
        b.quizFeedback.text = "Hint unlocked. Two unlikely answers have been removed."
    }

    private fun loadRewardedAd() {
        val context = context ?: return
        if (isLoadingRewardedAd || rewardedAd != null) return
        isLoadingRewardedAd = true
        RewardedAd.load(
            context,
            BuildConfig.ADMOB_REWARDED_ID,
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    isLoadingRewardedAd = false
                    rewardedAd = ad
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    isLoadingRewardedAd = false
                    rewardedAd = null
                    Log.w(TAG, "Rewarded ad failed to load: ${error.message}")
                }
            }
        )
    }

    private fun loadNativeAd() {
        val context = context ?: return
        val loader = AdLoader.Builder(context, BuildConfig.ADMOB_NATIVE_ID)
            .forNativeAd { ad ->
                if (binding == null) {
                    ad.destroy()
                    return@forNativeAd
                }
                nativeAd?.destroy()
                nativeAd = ad
                renderNativeAd(ad)
            }
            .withAdListener(object : AdListener() {
                override fun onAdFailedToLoad(error: LoadAdError) {
                    Log.w(TAG, "Native ad failed to load: ${error.message}")
                }
            })
            .build()
        loader.loadAd(AdRequest.Builder().build())
    }

    private fun renderNativeAd(ad: NativeAd) {
        val b = binding ?: return
        val context = b.root.context
        val adView = NativeAdView(context)
        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(8), dp(10), dp(10))
            setBackgroundResource(R.drawable.gradient_border)
        }
        val adBadge = TextView(context).apply {
            text = "SPONSORED"
            textSize = 10f
            setTextColor(0xFF667085.toInt())
        }
        val mediaView = MediaView(context)
        val headline = TextView(context).apply {
            textSize = 15f
            setTextColor(0xFF2E436B.toInt())
            setPadding(0, dp(6), 0, dp(3))
        }
        val body = TextView(context).apply {
            textSize = 12f
            setTextColor(0xFF202633.toInt())
        }
        val callToAction = MaterialButton(context).apply {
            isAllCaps = false
            textSize = 12f
            cornerRadius = dp(10)
        }
        content.addView(adBadge)
        content.addView(
            mediaView,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(110)).apply {
                topMargin = dp(6)
            }
        )
        content.addView(headline)
        content.addView(body)
        content.addView(
            callToAction,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(44)
            ).apply { topMargin = dp(8) }
        )
        adView.addView(
            content,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )
        adView.mediaView = mediaView
        adView.headlineView = headline
        adView.bodyView = body
        adView.callToActionView = callToAction

        headline.text = ad.headline
        body.text = ad.body.orEmpty()
        body.visibility = if (ad.body.isNullOrBlank()) View.GONE else View.VISIBLE
        callToAction.text = ad.callToAction.orEmpty()
        callToAction.visibility = if (ad.callToAction.isNullOrBlank()) View.GONE else View.VISIBLE
        adView.setNativeAd(ad)
        b.nativeAdContainer.removeAllViews()
        b.nativeAdContainer.addView(adView)
        b.nativeAdContainer.visibility = View.VISIBLE
    }

    private fun shareResult() {
        val context = context ?: return
        val category = categories.getOrNull(binding?.bookSpinner?.selectedItemPosition ?: -1) ?: return
        val imageUri = try {
            QuizResultImage.create(context, category.book, score, roundQuestions.size)
        } catch (error: IOException) {
            Log.e(TAG, "Could not create quiz result image.", error)
            Toast.makeText(context, "Could not prepare the result image to share.", Toast.LENGTH_LONG).show()
            return
        }

        SanctuaryAds.showInterstitial(requireActivity()) {
            if (binding == null) return@showInterstitial
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, imageUri)
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Think you can score higher? Take the Sanctuary Scripture Quiz, then come back each day for a devotional and prayer.\n\nDownload Sanctuary:\n$PLAY_STORE_URL"
                )
                clipData = ClipData.newUri(context.contentResolver, "Quiz result", imageUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(shareIntent, "Share your quiz result"))
        }
    }

    private fun showReviewPrompt() {
        val currentContext = context ?: return
        AlertDialog.Builder(currentContext)
            .setTitle("Enjoying Sanctuary Devotional?")
            .setMessage("Would you take a moment to rate the app and write a review on Google Play?")
            .setPositiveButton("Rate and review") { _, _ -> openPlayStore() }
            .setNegativeButton("Maybe later", null)
            .show()
    }

    private fun openPlayStore() {
        val context = context ?: return
        val storeIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("market://details?id=${BuildConfig.APPLICATION_ID}")
        )
        if (storeIntent.resolveActivity(context.packageManager) == null) {
            storeIntent.data = Uri.parse("https://play.google.com/store/apps/details?id=${BuildConfig.APPLICATION_ID}")
        }
        startActivity(storeIntent)
    }

    private fun updateStats() {
        val selectedBook = categories.getOrNull(binding?.bookSpinner?.selectedItemPosition ?: -1)?.book
        val bookBest = selectedBook?.let { "\n$it best: ${preferences.quizBookBestPercent(it)}%" }.orEmpty()
        binding?.quizStatsText?.text =
            "${preferences.quizStreak()}-day quiz streak  |  Best ${preferences.quizBestPercent()}%  |  ${preferences.quizRoundsCompleted()} rounds played$bookBest"
    }

    private fun dp(value: Int): Int =
        (value * (resources.displayMetrics.density)).toInt()

    private fun formatDuration(durationMs: Long): String {
        val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
        return "%02d:%02d".format(totalSeconds / 60L, totalSeconds % 60L)
    }

    override fun onDestroyView() {
        timerHandler.removeCallbacks(timerRunnable)
        nativeAd?.destroy()
        nativeAd = null
        rewardedAd = null
        binding = null
        super.onDestroyView()
    }

    private companion object {
        const val TAG = "QuizFragment"
        const val PLAY_STORE_URL =
            "https://play.google.com/store/apps/details?id=app.hosted.us_central1.studio__studio_1812582796_d4d3d.twa"
    }
}

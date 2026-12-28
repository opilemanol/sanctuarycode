package app.hosted.us_central1.studio__studio_1812582796_d4d3d.twa.ui

import android.content.Intent
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatDelegate
import androidx.fragment.app.Fragment
import app.hosted.us_central1.studio__studio_1812582796_d4d3d.twa.ads.SanctuaryAds
import app.hosted.us_central1.studio__studio_1812582796_d4d3d.twa.data.AppPreferences
import app.hosted.us_central1.studio__studio_1812582796_d4d3d.twa.data.Devotional
import app.hosted.us_central1.studio__studio_1812582796_d4d3d.twa.data.DevotionalRepository
import app.hosted.us_central1.studio__studio_1812582796_d4d3d.twa.databinding.FragmentTodayBinding
import app.hosted.us_central1.studio__studio_1812582796_d4d3d.twa.reminder.ReminderScheduler
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class TodayFragment : Fragment(), TextToSpeech.OnInitListener {
    private var binding: FragmentTodayBinding? = null
    private lateinit var prefs: AppPreferences
    private lateinit var devotional: Devotional
    private var tts: TextToSpeech? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        binding = FragmentTodayBinding.inflate(inflater, container, false)
        return binding!!.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        prefs = AppPreferences(requireContext())
        tts = TextToSpeech(requireContext(), this)
        val date = runCatching { LocalDate.parse(prefs.selectedDate) }.getOrDefault(LocalDate.now())
        devotional = DevotionalRepository(requireContext()).getForDate(date)
        render(devotional, date)
    }

    private fun render(d: Devotional, date: LocalDate) {
        val b = binding ?: return
        b.dateText.text = date.format(DateTimeFormatter.ofPattern("EEEE, MMMM d"))
        b.topicText.text = d.topic
        b.titleText.text = d.title
        b.verseRefText.text = d.scripture_ref
        b.verseText.text = d.memory_verse
        b.bodyText.text = d.body
        b.prayerText.text = d.prayer
        b.streakText.text = "${prefs.streak()} day streak"
        b.listenButton.setOnClickListener {
            tts?.speak("${d.title}. ${d.scripture_ref}. ${d.memory_verse}. ${d.body}. ${d.prayer}", TextToSpeech.QUEUE_FLUSH, null, "devotional")
        }
        b.shareButton.setOnClickListener {
            val dateLabel = date.format(DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy", Locale.getDefault()))
            val text = "Sanctuary Devotional and Prayer\n$dateLabel\n\n${d.title}\n${d.topic}\n${d.scripture_ref}\n${d.memory_verse}\n\n${d.body}\n\nToday's Prayer\n${d.prayer}\n\n$PLAY_STORE_URL"
            SanctuaryAds.showInterstitial(requireActivity()) { share(text) }
        }
        b.bookmarkButton.text = if (prefs.isBookmarked(date.toString())) "Bookmarked" else "Bookmark"
        b.bookmarkButton.setOnClickListener {
            prefs.toggleBookmark(date.toString())
            b.bookmarkButton.text = if (prefs.isBookmarked(date.toString())) "Bookmarked" else "Bookmark"
        }
        b.readButton.setOnClickListener {
            prefs.markRead(date.toString())
            b.readButton.text = "Read"
            b.streakText.text = "${prefs.streak()} day streak"
        }
        b.themeButton.setOnClickListener {
            prefs.darkTheme = !prefs.darkTheme
            AppCompatDelegate.setDefaultNightMode(if (prefs.darkTheme) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO)
        }
        b.fontButton.setOnClickListener {
            prefs.fontSizeSp = if (prefs.fontSizeSp >= 20f) 16f else prefs.fontSizeSp + 2f
            b.bodyText.textSize = prefs.fontSizeSp
            b.verseText.textSize = prefs.fontSizeSp
            b.prayerText.textSize = prefs.fontSizeSp
        }
        b.reminderButton.setOnClickListener {
            ReminderScheduler.schedule(requireContext())
            AlertDialog.Builder(requireContext()).setTitle("Daily reminders")
                .setMessage("Morning and evening reminders are scheduled. Openings will take you to today's devotional.")
                .setPositiveButton("OK", null).show()
        }
        b.bodyText.textSize = prefs.fontSizeSp
    }

    private fun share(text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        startActivity(Intent.createChooser(intent, "Share Sanctuary Devotional"))
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) tts?.language = Locale.US
    }

    override fun onDestroyView() {
        tts?.stop()
        tts?.shutdown()
        binding = null
        super.onDestroyView()
    }

    private companion object {
        const val PLAY_STORE_URL =
            "https://play.google.com/store/apps/details?id=app.hosted.us_central1.studio__studio_1812582796_d4d3d.twa"
    }
}

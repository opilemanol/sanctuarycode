package app.hosted.us_central1.studio__studio_1812582796_d4d3d.twa.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import app.hosted.us_central1.studio__studio_1812582796_d4d3d.twa.R
import app.hosted.us_central1.studio__studio_1812582796_d4d3d.twa.data.AppPreferences
import app.hosted.us_central1.studio__studio_1812582796_d4d3d.twa.databinding.FragmentCalendarBinding
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class CalendarFragment : Fragment() {
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, saved: Bundle?): View {
        val binding = FragmentCalendarBinding.inflate(inflater, container, false)
        val prefs = AppPreferences(requireContext())
        val selected = runCatching { LocalDate.parse(prefs.selectedDate) }.getOrDefault(LocalDate.now())
        val millis = selected.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        binding.calendarView.date = millis
        binding.calendarView.setOnDateChangeListener { _, year, month, day ->
            val date = LocalDate.of(year, month + 1, day)
            prefs.selectedDate = date.toString()
            findNavController().navigate(R.id.todayFragment)
        }
        return binding.root
    }
}

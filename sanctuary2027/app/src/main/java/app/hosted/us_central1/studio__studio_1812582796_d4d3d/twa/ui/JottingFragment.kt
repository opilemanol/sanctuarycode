package app.hosted.us_central1.studio__studio_1812582796_d4d3d.twa.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import app.hosted.us_central1.studio__studio_1812582796_d4d3d.twa.ads.SanctuaryAds
import app.hosted.us_central1.studio__studio_1812582796_d4d3d.twa.data.AppPreferences
import app.hosted.us_central1.studio__studio_1812582796_d4d3d.twa.data.Jotting
import app.hosted.us_central1.studio__studio_1812582796_d4d3d.twa.databinding.FragmentJottingBinding
import app.hosted.us_central1.studio__studio_1812582796_d4d3d.twa.databinding.ItemJottingBinding
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class JottingFragment : Fragment() {
    private lateinit var prefs: AppPreferences
    private val gson = Gson()
    private var editingId: Long? = null
    private var jottings = mutableListOf<Jotting>()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, saved: Bundle?): View {
        val binding = FragmentJottingBinding.inflate(inflater, container, false)
        prefs = AppPreferences(requireContext())
        jottings = gson.fromJson(prefs.jottingsJson(), object : TypeToken<MutableList<Jotting>>() {}.type)
        binding.jottingList.layoutManager = LinearLayoutManager(requireContext())
        binding.jottingList.adapter = JottingAdapter(jottings,
            onOpen = { item ->
                editingId = item.id
                binding.jottingTitle.setText(item.title)
                binding.jottingContent.setText(item.content)
            },
            onDelete = { item ->
                AlertDialog.Builder(requireContext()).setTitle("Delete jotting?")
                    .setMessage("This note will be removed from this device.")
                    .setPositiveButton("Delete") { _, _ ->
                        jottings.removeAll { it.id == item.id }
                        persist(binding)
                    }.setNegativeButton("Cancel", null).show()
            })
        binding.saveJotting.setOnClickListener {
            val title = binding.jottingTitle.text.toString().trim()
            val content = binding.jottingContent.text.toString().trim()
            if (title.isEmpty() && content.isEmpty()) return@setOnClickListener
            val id = editingId ?: System.currentTimeMillis()
            jottings.removeAll { it.id == id }
            jottings.add(0, Jotting(id, title.ifEmpty { "Untitled" }, content, System.currentTimeMillis()))
            editingId = null
            binding.jottingTitle.text.clear()
            binding.jottingContent.text.clear()
            persist(binding)
        }
        binding.shareJotting.setOnClickListener {
            val text = "${binding.jottingTitle.text}\n${binding.jottingContent.text}\n\nShared via Sanctuary Devotional"
            SanctuaryAds.showInterstitial(requireActivity()) {
                if (!isAdded) return@showInterstitial
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, text)
                }
                startActivity(Intent.createChooser(intent, "Share jotting"))
            }
        }
        return binding.root
    }

    private fun persist(binding: FragmentJottingBinding) {
        prefs.saveJottings(gson.toJson(jottings))
        binding.jottingList.adapter?.notifyDataSetChanged()
    }

    private class JottingAdapter(
        private val items: List<Jotting>,
        private val onOpen: (Jotting) -> Unit,
        private val onDelete: (Jotting) -> Unit
    ) : RecyclerView.Adapter<JottingAdapter.Holder>() {
        inner class Holder(val binding: ItemJottingBinding) : RecyclerView.ViewHolder(binding.root)
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
            Holder(ItemJottingBinding.inflate(LayoutInflater.from(parent.context), parent, false))
        override fun getItemCount() = items.size
        override fun onBindViewHolder(holder: Holder, position: Int) {
            val item = items[position]
            holder.binding.jottingItemTitle.text = item.title
            holder.binding.jottingItemContent.text = item.content
            holder.binding.root.setOnClickListener { onOpen(item) }
            holder.binding.root.setOnLongClickListener { onDelete(item); true }
        }
    }
}

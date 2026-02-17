package com.example.satfinderpro.ui.history

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.satfinderpro.R
import com.example.satfinderpro.data.entity.AlignmentHistory
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HistoryAdapter(
    private val onDeleteClick: (AlignmentHistory) -> Unit
) : RecyclerView.Adapter<HistoryAdapter.HistoryViewHolder>() {

    private var historyList = emptyList<AlignmentHistory>()
    private val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())

    fun submitList(list: List<AlignmentHistory>) {
        historyList = list
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HistoryViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_history, parent, false)
        return HistoryViewHolder(view)
    }

    override fun onBindViewHolder(holder: HistoryViewHolder, position: Int) {
        holder.bind(historyList[position])
    }

    override fun getItemCount() = historyList.size

    inner class HistoryViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvSatelliteName: TextView = itemView.findViewById(R.id.tvSatelliteName)
        private val tvDate: TextView = itemView.findViewById(R.id.tvDate)
        private val tvAzimuth: TextView = itemView.findViewById(R.id.tvAzimuth)
        private val tvElevation: TextView = itemView.findViewById(R.id.tvElevation)
        private val tvCoordinates: TextView = itemView.findViewById(R.id.tvCoordinates)
        private val btnDelete: ImageButton = itemView.findViewById(R.id.btnDelete)

        fun bind(history: AlignmentHistory) {
            tvSatelliteName.text = history.satelliteName
            tvDate.text = dateFormat.format(Date(history.timestamp))
            tvAzimuth.text = String.format("Az: %.1f°", history.azimuth)
            tvElevation.text = String.format("El: %.1f°", history.elevation)
            tvCoordinates.text = String.format("%.4f°, %.4f°", history.latitude, history.longitude)

            btnDelete.setOnClickListener {
                onDeleteClick(history)
            }
        }
    }
}

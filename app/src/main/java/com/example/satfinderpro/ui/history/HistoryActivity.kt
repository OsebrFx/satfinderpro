package com.example.satfinderpro.ui.history

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.satfinderpro.databinding.ActivityHistoryBinding
import com.example.satfinderpro.data.entity.AlignmentHistory
import com.example.satfinderpro.data.repository.AlignmentHistoryRepository
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class HistoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHistoryBinding
    private lateinit var historyRepository: AlignmentHistoryRepository
    private lateinit var historyAdapter: HistoryAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        historyRepository = AlignmentHistoryRepository(this)

        setupToolbar()
        setupRecyclerView()
        setupButtons()
        observeHistory()
    }

    private fun setupToolbar() {
        binding.toolbar.setNavigationOnClickListener {
            finish()
        }
    }

    private fun setupRecyclerView() {
        historyAdapter = HistoryAdapter { history ->
            showDeleteConfirmation(history)
        }

        binding.recyclerViewHistory.apply {
            layoutManager = LinearLayoutManager(this@HistoryActivity)
            adapter = historyAdapter
        }
    }

    private fun setupButtons() {
        binding.btnClearAll.setOnClickListener {
            showClearAllConfirmation()
        }
    }

    private fun observeHistory() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                historyRepository.getAllHistory().collectLatest { historyList ->
                    if (historyList.isEmpty()) {
                        binding.recyclerViewHistory.visibility = View.GONE
                        binding.tvEmptyState.visibility = View.VISIBLE
                    } else {
                        binding.recyclerViewHistory.visibility = View.VISIBLE
                        binding.tvEmptyState.visibility = View.GONE
                        historyAdapter.submitList(historyList)
                    }
                }
            }
        }
    }

    private fun showDeleteConfirmation(history: AlignmentHistory) {
        AlertDialog.Builder(this)
            .setTitle("Supprimer l'alignement")
            .setMessage("Voulez-vous vraiment supprimer cet alignement ?")
            .setPositiveButton("Supprimer") { _, _ ->
                deleteHistory(history)
            }
            .setNegativeButton("Annuler", null)
            .show()
    }

    private fun showClearAllConfirmation() {
        AlertDialog.Builder(this)
            .setTitle("Effacer tout l'historique")
            .setMessage("Voulez-vous vraiment supprimer tous les alignements ?")
            .setPositiveButton("Effacer tout") { _, _ ->
                clearAllHistory()
            }
            .setNegativeButton("Annuler", null)
            .show()
    }

    private fun deleteHistory(history: AlignmentHistory) {
        lifecycleScope.launch {
            historyRepository.deleteAlignment(history)
            Toast.makeText(this@HistoryActivity, "Alignement supprimé", Toast.LENGTH_SHORT).show()
        }
    }

    private fun clearAllHistory() {
        lifecycleScope.launch {
            historyRepository.clearAll()
            Toast.makeText(this@HistoryActivity, "Historique effacé", Toast.LENGTH_SHORT).show()
        }
    }
}

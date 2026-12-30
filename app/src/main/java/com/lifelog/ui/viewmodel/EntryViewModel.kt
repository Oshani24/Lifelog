package com.lifelog.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lifelog.data.EntryRepository
import com.lifelog.model.Entry
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class EntryViewModel(private val repository: EntryRepository) : ViewModel() {

    val entries: StateFlow<List<Entry>> = repository.allEntries.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun addEntry(entry: Entry) {
        viewModelScope.launch {
            repository.insertEntry(entry)
        }
    }

    fun updateEntry(entry: Entry) {
        viewModelScope.launch {
            repository.updateEntry(entry)
        }
    }

    fun deleteEntry(id: String) {
        viewModelScope.launch {
            repository.deleteEntry(id)
        }
    }

    fun syncWithCloud(onResult: (String) -> Unit = {}) {
        viewModelScope.launch {
            val message = repository.syncAllPendingAndPull()
            onResult(message)
        }
    }

    // Since we need it synchronously for navigation params sometimes,
    // we can either fetch it from the stateflow or from db.
    // For now, looking it up in the currently loaded state is fastest.
    fun getEntryById(id: String): Entry? {
        return entries.value.find { it.id == id }
    }
}

class EntryViewModelFactory(private val repository: EntryRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(EntryViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return EntryViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

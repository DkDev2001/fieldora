package com.id8devhub.fieldora.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.id8devhub.fieldora.data.VisitEntity
import com.id8devhub.fieldora.data.VisitRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = VisitRepository.get(application)
    val visits = repository.observeToday().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init { syncNow() }
    fun syncNow() = viewModelScope.launch { repository.syncPending() }
    fun save(shop: String, outcome: String, note: String?, editingId: String?, onSaved: () -> Unit) = viewModelScope.launch {
        if (editingId == null) repository.save(shop, outcome, note) else repository.update(editingId, shop, outcome, note)
        onSaved()
        repository.syncPending()
    }
    fun delete(id: String) = viewModelScope.launch { repository.delete(id) }
}

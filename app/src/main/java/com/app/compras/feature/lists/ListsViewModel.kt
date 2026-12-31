package com.app.compras.feature.lists

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.compras.data.local.*
import com.app.compras.domain.repository.ShoppingRepository
import com.app.compras.feature.write
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class ListsViewModel @Inject constructor(private val repository: ShoppingRepository) : ViewModel() {
    val lists = repository.lists.stateIn(viewModelScope,SharingStarted.WhileSubscribed(5_000),emptyList())
    val entries = repository.allEntries.stateIn(viewModelScope,SharingStarted.WhileSubscribed(5_000),emptyList())

    fun entries(listId: String) = repository.entries(listId)
    fun create(value: ShoppingList,result: (Boolean) -> Unit) = write(result) { repository.createList(value) }
    fun add(values: List<ListEntry>,result: (Boolean) -> Unit) = write(result) { repository.addEntries(values) }
    fun edit(id: String,product: String,quantity: String,result: (Boolean) -> Unit) = write(result) { repository.editEntry(id,product,quantity) }
    fun mark(id: String,bought: Boolean,result: (Boolean) -> Unit) = write(result) { repository.markEntry(id,bought) }
}

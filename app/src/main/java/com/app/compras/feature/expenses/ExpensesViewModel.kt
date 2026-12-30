package com.app.compras.feature.expenses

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
class ExpensesViewModel @Inject constructor(private val repository: ShoppingRepository) : ViewModel() {
    val budgets = repository.budgets.stateIn(viewModelScope,SharingStarted.WhileSubscribed(5_000),emptyList())
    val movements = repository.movements.stateIn(viewModelScope,SharingStarted.WhileSubscribed(5_000),emptyList())

    fun saveBudgets(values: List<Budget>,result: (Boolean) -> Unit) = write(result) { repository.saveBudgets(values) }
    fun saveMovement(value: Movement,result: (Boolean) -> Unit) = write(result) { repository.saveMovement(value) }
    fun removeMovement(id: String,result: (Boolean) -> Unit) = write(result) { repository.removeMovement(id) }
}

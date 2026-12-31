package com.app.compras.feature.purchases

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.compras.data.local.*
import com.app.compras.domain.repository.ShoppingRepository
import com.app.compras.feature.write
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** Purchases are read once and shared by the form, prices, expenses and list estimates. */
@HiltViewModel
class PurchasesViewModel @Inject constructor(private val repository: ShoppingRepository) : ViewModel() {
    val receipts = repository.receipts.stateIn(viewModelScope,SharingStarted.WhileSubscribed(5_000),emptyList())

    fun add(purchase: Purchase,lines: List<PurchaseLine>,bought: List<String>,result: (Boolean) -> Unit) = write(result) { repository.addPurchase(purchase,lines,bought) }
    fun replace(purchase: Purchase,lines: List<PurchaseLine>,result: (Boolean) -> Unit) = write(result) { repository.replacePurchase(purchase,lines) }
    fun remove(id: String,result: (Boolean) -> Unit) = write(result) { repository.removePurchase(id) }
}

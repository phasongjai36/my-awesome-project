package com.nicheblooms.receipt.ui

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.nicheblooms.receipt.data.BillingRepository
import com.nicheblooms.receipt.data.SettingsKeys
import com.nicheblooms.receipt.data.db.AppDatabase
import com.nicheblooms.receipt.data.db.ContractWithInstallments
import com.nicheblooms.receipt.data.db.CustomerEntity
import com.nicheblooms.receipt.data.db.CustomerWithContracts
import com.nicheblooms.receipt.data.db.InstallmentEntity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AppViewModel(application: Application) : ViewModel() {

    val repository = BillingRepository(AppDatabase.get(application))

    val customers: StateFlow<List<CustomerWithContracts>?> = repository.observeCustomers()
        .map { it as List<CustomerWithContracts>? }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val settings: StateFlow<Map<String, String>> = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    fun observeCustomer(id: Long): StateFlow<CustomerWithContracts?> =
        repository.observeCustomer(id)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun addCustomer(name: String, phone: String?) = viewModelScope.launch {
        repository.addCustomer(name, phone)
    }

    fun renameCustomer(customer: CustomerEntity, name: String, phone: String?) =
        viewModelScope.launch { repository.renameCustomer(customer, name, phone) }

    fun deleteCustomer(id: Long) = viewModelScope.launch { repository.deleteCustomer(id) }

    fun addContract(
        customerId: Long,
        itemName: String,
        dueNote: String?,
        installmentCount: Int,
        amountPerInstallment: Double,
        firstDueDate: String,
    ) = viewModelScope.launch {
        repository.addContract(
            customerId, itemName, dueNote, installmentCount, amountPerInstallment, firstDueDate,
        )
    }

    fun deleteContract(id: Long) = viewModelScope.launch { repository.deleteContract(id) }

    fun toggleInstallmentPaid(installment: InstallmentEntity) = viewModelScope.launch {
        repository.toggleInstallmentPaid(installment)
    }

    fun updateInstallment(installment: InstallmentEntity) = viewModelScope.launch {
        repository.updateInstallment(installment)
    }

    fun deleteInstallment(id: Long) = viewModelScope.launch { repository.deleteInstallment(id) }

    fun setSetting(key: String, value: String) = viewModelScope.launch {
        repository.setSetting(key, value)
    }

    fun importJson(text: String, onDone: (Throwable?) -> Unit = {}) = viewModelScope.launch {
        try {
            repository.importJson(text)
            onDone(null)
        } catch (t: Throwable) {
            onDone(t)
        }
    }

    fun exportJson(onDone: (String?) -> Unit) = viewModelScope.launch {
        try {
            onDone(repository.exportJson())
        } catch (t: Throwable) {
            onDone(null)
        }
    }

    fun promptPayId(): String = settings.value[SettingsKeys.PROMPTPAY_ID].orEmpty()
    fun promptPayIdType(): String =
        settings.value[SettingsKeys.PROMPTPAY_ID_TYPE].ifEmpty { "citizen" }
    fun shopName(): String = settings.value[SettingsKeys.SHOP_NAME].ifEmpty { "NICHE BLOOMS" }
    fun merchantName(): String = settings.value[SettingsKeys.MERCHANT_NAME].ifEmpty { "PAYMENT" }
    fun merchantCity(): String = settings.value[SettingsKeys.MERCHANT_CITY].ifEmpty { "BANGKOK" }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            AppViewModel(application) as T
    }
}

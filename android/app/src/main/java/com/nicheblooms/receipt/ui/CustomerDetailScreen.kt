package com.nicheblooms.receipt.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nicheblooms.receipt.data.db.ContractWithInstallments
import com.nicheblooms.receipt.data.db.CustomerWithContracts
import com.nicheblooms.receipt.data.db.InstallmentEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerDetailScreen(
    state: CustomerWithContracts?,
    onBack: () -> Unit,
    onOpenReceipt: (Long) -> Unit,
    onRenameCustomer: (name: String, phone: String?) -> Unit,
    onAddContract: (
        itemName: String, dueNote: String?, installmentCount: Int,
        amountPerInstallment: Double, firstDueDate: String,
    ) -> Unit,
    onDeleteContract: (Long) -> Unit,
    onTogglePaid: (InstallmentEntity) -> Unit,
    onUpdateInstallment: (InstallmentEntity) -> Unit,
    onDeleteInstallment: (Long) -> Unit,
) {
    var showAddContract by remember { mutableStateOf(false) }
    var showRename by remember { mutableStateOf(false) }
    var editingInstallment by remember { mutableStateOf<InstallmentEntity?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(state?.customer?.name ?: "…") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "ย้อนกลับ")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { state?.let { onOpenReceipt(it.customer.id) } },
                        enabled = state != null,
                    ) {
                        Icon(Icons.Filled.Receipt, contentDescription = "ใบเสร็จ")
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddContract = true }, enabled = state != null) {
                Icon(Icons.Filled.Add, contentDescription = "เพิ่มสัญญา")
            }
        },
    ) { padding ->
        if (state == null) {
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) { Text("กำลังโหลด…") }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            item {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            state.customer.phone?.takeIf { it.isNotBlank() } ?: "—",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text(
                            "ค้างชำระรวม ${money(state.totalDue)} บาท",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    TextButton(onClick = { showRename = true }) { Text("แก้ชื่อ") }
                }
            }

            items(state.contracts.size) { index ->
                val contract = state.contracts[index]
                ContractCard(
                    contract = contract,
                    onTogglePaid = onTogglePaid,
                    onEditInstallment = { editingInstallment = it },
                    onDeleteInstallment = onDeleteInstallment,
                    onDeleteContract = { onDeleteContract(contract.contract.id) },
                )
            }
        }
    }

    if (showAddContract && state != null) {
        AddContractDialog(
            onDismiss = { showAddContract = false },
            onConfirm = { item, note, count, amount, dueDate ->
                onAddContract(item, note, count, amount, dueDate)
                showAddContract = false
            },
        )
    }

    if (showRename && state != null) {
        RenameCustomerDialog(
            currentName = state.customer.name,
            currentPhone = state.customer.phone.orEmpty(),
            onDismiss = { showRename = false },
            onConfirm = { name, phone ->
                onRenameCustomer(name, phone.ifBlank { null })
                showRename = false
            },
        )
    }

    editingInstallment?.let { installment ->
        EditInstallmentDialog(
            installment = installment,
            onDismiss = { editingInstallment = null },
            onConfirm = { updated ->
                onUpdateInstallment(updated)
                editingInstallment = null
            },
            onDelete = {
                onDeleteInstallment(installment.id)
                editingInstallment = null
            },
        )
    }
}

@Composable
private fun ContractCard(
    contract: ContractWithInstallments,
    onTogglePaid: (InstallmentEntity) -> Unit,
    onEditInstallment: (InstallmentEntity) -> Unit,
    onDeleteInstallment: (Long) -> Unit,
    onDeleteContract: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(contract.contract.itemName, style = MaterialTheme.typography.titleSmall)
                    if (!contract.contract.dueNote.isNullOrBlank()) {
                        Text(
                            contract.contract.dueNote.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Text(
                        "จ่ายแล้ว ${contract.paidInstallments}/${contract.totalInstallments} งวด — ค้าง ${money(contract.amountDue)} บาท",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                IconButton(onClick = onDeleteContract) {
                    Icon(Icons.Filled.Delete, contentDescription = "ลบสัญญา")
                }
            }

            contract.installments.forEach { installment ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = installment.status == InstallmentEntity.STATUS_PAID,
                        onCheckedChange = { onTogglePaid(installment) },
                    )
                    Column(
                        Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp),
                    ) {
                        Text(
                            "งวด ${installment.periodNo} — ${money(installment.amountDue)} บาท",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        if (installment.dueDate.isNotBlank()) {
                            Text(
                                installment.dueDate,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                    TextButton(onClick = { onEditInstallment(installment) }) { Text("แก้") }
                    IconButton(onClick = { onDeleteInstallment(installment.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "ลบงวด")
                    }
                }
            }
        }
    }
}

@Composable
private fun AddContractDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String?, Int, Double, String) -> Unit,
) {
    var item by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var count by remember { mutableStateOf("1") }
    var amount by remember { mutableStateOf("") }
    var dueDate by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("เพิ่มสัญญา") },
        text = {
            Column {
                OutlinedTextField(
                    value = item, onValueChange = { item = it },
                    label = { Text("รายการ") }, singleLine = true,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = amount, onValueChange = { amount = it },
                    label = { Text("ยอดต่องวด (บาท)") }, singleLine = true,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = count, onValueChange = { count = it.filter { c -> c.isDigit() } },
                    label = { Text("จำนวนงวด") }, singleLine = true,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = dueDate, onValueChange = { dueDate = it },
                    label = { Text("วันครบกำหนด (เช่น 2025-01-15, ไม่บังคับ)") },
                    singleLine = true,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = note, onValueChange = { note = it },
                    label = { Text("หมายเหตุ (ไม่บังคับ)") },
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val amountValue = amount.toDoubleOrNull() ?: 0.0
                    if (item.isNotBlank() && amountValue > 0) {
                        onConfirm(
                            item,
                            note.ifBlank { null },
                            count.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                            amountValue,
                            dueDate.trim(),
                        )
                    }
                },
            ) { Text("บันทึก") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("ยกเลิก") } },
    )
}

@Composable
private fun RenameCustomerDialog(
    currentName: String,
    currentPhone: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit,
) {
    var name by remember { mutableStateOf(currentName) }
    var phone by remember { mutableStateOf(currentPhone) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("แก้ข้อมูลลูกค้า") },
        text = {
            Column {
                OutlinedTextField(
                    value = name, onValueChange = { name = it },
                    label = { Text("ชื่อลูกค้า") }, singleLine = true,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = phone, onValueChange = { phone = it },
                    label = { Text("เบอร์โทร") }, singleLine = true,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (name.isNotBlank()) onConfirm(name.trim(), phone.trim()) },
            ) { Text("บันทึก") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("ยกเลิก") } },
    )
}

@Composable
private fun EditInstallmentDialog(
    installment: InstallmentEntity,
    onDismiss: () -> Unit,
    onConfirm: (InstallmentEntity) -> Unit,
    onDelete: () -> Unit,
) {
    var amount by remember { mutableStateOf(money(installment.amountDue).replace(",", "")) }
    var dueDate by remember { mutableStateOf(installment.dueDate) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("แก้งวดที่ ${installment.periodNo}") },
        text = {
            Column {
                OutlinedTextField(
                    value = amount, onValueChange = { amount = it },
                    label = { Text("ยอดที่ต้องชำระ (บาท)") }, singleLine = true,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = dueDate, onValueChange = { dueDate = it },
                    label = { Text("วันครบกำหนด") }, singleLine = true,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val amountValue = amount.replace(",", "").toDoubleOrNull()
                    if (amountValue != null) {
                        onConfirm(
                            installment.copy(
                                amountDue = amountValue,
                                dueDate = dueDate.trim(),
                            ),
                        )
                    }
                },
            ) { Text("บันทึก") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onDelete) { Text("ลบงวด") }
                TextButton(onClick = onDismiss) { Text("ยกเลิก") }
            }
        },
    )
}

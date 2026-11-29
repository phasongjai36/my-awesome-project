package com.nicheblooms.receipt

import android.app.Application
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.nicheblooms.receipt.ui.AppViewModel
import com.nicheblooms.receipt.ui.CustomerDetailScreen
import com.nicheblooms.receipt.ui.CustomersScreen
import com.nicheblooms.receipt.ui.ReceiptScreen
import com.nicheblooms.receipt.ui.SettingsScreen

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                AppNavigation(activity = this)
            }
        }
    }
}

@Composable
private fun AppNavigation(activity: MainActivity) {
    val vm: AppViewModel = viewModel(
        factory = AppViewModel.Factory(activity.applicationContext as Application),
    )
    val navController = rememberNavController()
    val customers by vm.customers.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()

    var pendingExportJson by remember { mutableStateOf<String?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri: Uri? ->
        val json = pendingExportJson
        pendingExportJson = null
        if (uri != null && json != null) {
            try {
                activity.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(json.toByteArray(Charsets.UTF_8))
                }
                Toast.makeText(activity, "ส่งออกสำเร็จ", Toast.LENGTH_SHORT).show()
            } catch (t: Throwable) {
                Toast.makeText(activity, "ส่งออกไม่สำเร็จ: ${t.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val text = activity.contentResolver.openInputStream(uri)
                    ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                if (text != null) {
                    vm.importJson(text) { error ->
                        if (error == null) {
                            Toast.makeText(activity, "นำเข้าสำเร็จ", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(
                                activity,
                                "นำเข้าไม่สำเร็จ: ${error.message}",
                                Toast.LENGTH_LONG,
                            ).show()
                        }
                    }
                }
            } catch (t: Throwable) {
                Toast.makeText(activity, "อ่านไฟล์ไม่สำเร็จ: ${t.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    NavHost(navController = navController, startDestination = "customers") {
        composable("customers") {
            CustomersScreen(
                customers = customers,
                onCustomerClick = { id -> navController.navigate("customer/$id") },
                onSettingsClick = { navController.navigate("settings") },
                onAddCustomer = { name, phone -> vm.addCustomer(name, phone) },
            )
        }
        composable("customer/{id}") { backStack ->
            val id = backStack.arguments?.getString("id")?.toLongOrNull() ?: return@composable
            val state by vm.observeCustomer(id).collectAsStateWithLifecycle()
            CustomerDetailScreen(
                state = state,
                onBack = { navController.popBackStack() },
                onOpenReceipt = { navController.navigate("receipt/$id") },
                onRenameCustomer = { name, phone ->
                    state?.let { vm.renameCustomer(it.customer, name, phone) }
                },
                onAddContract = { item, note, count, amount, dueDate ->
                    vm.addContract(id, item, note, count, amount, dueDate)
                },
                onDeleteContract = { vm.deleteContract(it) },
                onTogglePaid = { vm.toggleInstallmentPaid(it) },
                onUpdateInstallment = { vm.updateInstallment(it) },
                onDeleteInstallment = { vm.deleteInstallment(it) },
            )
        }
        composable("receipt/{id}") { backStack ->
            val id = backStack.arguments?.getString("id")?.toLongOrNull() ?: return@composable
            val state by vm.observeCustomer(id).collectAsStateWithLifecycle()
            ReceiptScreen(
                state = state,
                promptPayId = settings["promptpay_id"].orEmpty(),
                promptPayIdType = settings["promptpay_id_type"].ifEmpty { "citizen" },
                shopName = settings["shop_name"].ifEmpty { "NICHE BLOOMS" },
                shopSubtitle = settings["shop_subtitle"].orEmpty(),
                merchantName = settings["merchant_name"].ifEmpty { "PAYMENT" },
                merchantCity = settings["merchant_city"].ifEmpty { "BANGKOK" },
                receiptFooter = settings["receipt_footer"].orEmpty(),
                onBack = { navController.popBackStack() },
            )
        }
        composable("settings") {
            SettingsScreen(
                settings = settings,
                onBack = { navController.popBackStack() },
                onSave = { key, value -> vm.setSetting(key, value) },
                onImportRequested = { importLauncher.launch(arrayOf("application/json")) },
                onExportRequested = {
                    vm.exportJson { json ->
                        if (json == null) {
                            Toast.makeText(activity, "สร้างไฟล์ไม่สำเร็จ", Toast.LENGTH_LONG).show()
                        } else {
                            pendingExportJson = json
                            exportLauncher.launch("billing_data.json")
                        }
                    }
                },
            )
        }
    }
}

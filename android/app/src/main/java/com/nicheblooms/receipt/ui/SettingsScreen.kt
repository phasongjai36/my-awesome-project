package com.nicheblooms.receipt.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nicheblooms.receipt.promptpay.PromptPayEngine

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: Map<String, String>,
    onBack: () -> Unit,
    onSave: (key: String, value: String) -> Unit,
    onImportRequested: () -> Unit,
    onExportRequested: () -> Unit,
) {
    var promptPayId by remember { mutableStateOf("") }
    var promptPayIdType by remember { mutableStateOf("citizen") }
    var shopName by remember { mutableStateOf("") }
    var shopSubtitle by remember { mutableStateOf("") }
    var merchantName by remember { mutableStateOf("") }
    var merchantCity by remember { mutableStateOf("") }
    var receiptFooter by remember { mutableStateOf("") }
    var initialized by remember { mutableStateOf(false) }

    LaunchedEffect(settings) {
        if (!initialized && settings.isNotEmpty()) {
            promptPayId = settings["promptpay_id"].orEmpty()
            promptPayIdType = settings["promptpay_id_type"].ifEmpty { "citizen" }
            shopName = settings["shop_name"].orEmpty()
            shopSubtitle = settings["shop_subtitle"].orEmpty()
            merchantName = settings["merchant_name"].orEmpty()
            merchantCity = settings["merchant_city"].orEmpty()
            receiptFooter = settings["receipt_footer"].orEmpty()
            initialized = true
        }
    }

    val digits = promptPayId.filter { it in '0'..'9' }
    val idValid = PromptPayEngine.classifyPromptPayId(promptPayId) != null

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("ตั้งค่า") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "ย้อนกลับ")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            Text("เลขพร้อมเพย์", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = promptPayId,
                onValueChange = { promptPayId = it },
                label = { Text("เลขพร้อมเพย์ / เบอร์มือถือ / เลขบัตร") },
                singleLine = true,
                isError = promptPayId.isNotBlank() && !idValid,
                supportingText = {
                    when {
                        promptPayId.isBlank() -> Text("ยังไม่ได้ตั้งค่า")
                        !idValid -> Text("ต้องเป็นเบอร์มือถือ 10 หลัก, เลขบัตร 13 หลัก, หรือ e-Wallet 15 หลัก")
                        else -> Text(
                            "ตรวจแล้ว: ${
                                PromptPayEngine.formatPromptPayDisplay(promptPayId)
                            } (${PromptPayEngine.classifyPromptPayId(promptPayId)})",
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            androidx.compose.foundation.layout.Row {
                FilterChip(
                    selected = promptPayIdType == "phone",
                    onClick = { promptPayIdType = "phone" },
                    label = { Text("เบอร์มือถือ") },
                )
                Spacer(Modifier.padding(horizontal = 4.dp))
                FilterChip(
                    selected = promptPayIdType == "citizen",
                    onClick = { promptPayIdType = "citizen" },
                    label = { Text("บัตรประชาชน") },
                )
                Spacer(Modifier.padding(horizontal = 4.dp))
                FilterChip(
                    selected = promptPayIdType == "wallet",
                    onClick = { promptPayIdType = "wallet" },
                    label = { Text("e-Wallet") },
                )
            }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    onSave("promptpay_id", digits)
                    onSave("promptpay_id_type", promptPayIdType)
                },
                enabled = idValid && digits.isNotEmpty(),
            ) { Text("บันทึกเลขพร้อมเพย์") }

            Spacer(Modifier.height(24.dp))
            Text("ร้าน / ใบเสร็จ", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = shopName, onValueChange = { shopName = it },
                label = { Text("ชื่อร้าน") }, singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = shopSubtitle, onValueChange = { shopSubtitle = it },
                label = { Text("คำโปรยใต้ชื่อร้าน") }, singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = merchantName, onValueChange = { merchantName = it },
                label = { Text("ชื่อผู้รับเงิน (แสดงใน QR, ≤ 25 ไบต์)") }, singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = merchantCity, onValueChange = { merchantCity = it },
                label = { Text("เมือง (แสดงใน QR, ≤ 15 ไบต์)") }, singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = receiptFooter, onValueChange = { receiptFooter = it },
                label = { Text("ข้อความท้ายใบเสร็จ") },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    onSave("shop_name", shopName.trim())
                    onSave("shop_subtitle", shopSubtitle.trim())
                    onSave("merchant_name", merchantName.trim())
                    onSave("merchant_city", merchantCity.trim())
                    onSave("receipt_footer", receiptFooter.trim())
                },
            ) { Text("บันทึกข้อมูลร้าน") }

            Spacer(Modifier.height(24.dp))
            Text("ข้อมูลสำรอง", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Text(
                "นำเข้า/ส่งออกเป็นไฟล์ billing_data.json รูปแบบเดียวกับสคริปต์ Python",
                style = MaterialTheme.typography.bodySmall,
            )
            Spacer(Modifier.height(8.dp))
            androidx.compose.foundation.layout.Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(onClick = onImportRequested) { Text("นำเข้า JSON") }
                OutlinedButton(onClick = onExportRequested) { Text("ส่งออก JSON") }
            }
        }
    }
}

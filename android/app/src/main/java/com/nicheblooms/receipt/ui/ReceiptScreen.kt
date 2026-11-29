package com.nicheblooms.receipt.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.nicheblooms.receipt.data.db.CustomerWithContracts
import com.nicheblooms.receipt.pdf.ReceiptPdfWriter
import com.nicheblooms.receipt.promptpay.PromptPayEngine
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiptScreen(
    state: CustomerWithContracts?,
    promptPayId: String,
    promptPayIdType: String,
    shopName: String,
    shopSubtitle: String,
    merchantName: String,
    merchantCity: String,
    receiptFooter: String,
    onBack: () -> Unit,
) {
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("ใบเสร็จ") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "ย้อนกลับ")
                    }
                },
            )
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

        val total = state.totalDue
        val ref = "INV-${state.customer.id}"
        val payload = remember(total, promptPayId, promptPayIdType, ref, merchantName, merchantCity) {
            if (promptPayId.isBlank() || total <= 0.0) {
                null
            } else {
                PromptPayEngine.buildPromptPay(
                    amount = total,
                    ppId = promptPayId,
                    idType = promptPayIdType,
                    merchantName = merchantName,
                    merchantCity = merchantCity,
                    ref = ref,
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(shopName, style = MaterialTheme.typography.headlineSmall)
            if (shopSubtitle.isNotBlank()) {
                Text(shopSubtitle, style = MaterialTheme.typography.bodySmall)
            }
            Text(
                "วันที่ออก: ${LocalDate.now()}   |   เลขที่: $ref",
                style = MaterialTheme.typography.bodySmall,
            )
            Spacer(Modifier.height(12.dp))

            Text("ผู้รับบิล: ${state.customer.name}", style = MaterialTheme.typography.titleMedium)

            state.contracts.forEach { contract ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                ) {
                    Text(
                        "• ${contract.contract.itemName} (จ่ายแล้ว ${contract.paidInstallments}/${contract.totalInstallments} งวด)",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Text(money(contract.amountDue), style = MaterialTheme.typography.bodyMedium)
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth()) {
                Text(
                    "ยอดรวมที่ต้องชำระ",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    "${money(total)} บาท",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Spacer(Modifier.height(16.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (payload == null) {
                        Text(
                            if (promptPayId.isBlank()) {
                                "ยังไม่ได้ตั้งเลขพร้อมเพย์ — ไปที่หน้าตั้งค่าก่อน"
                            } else {
                                "ยอดรวมเป็น 0 บาท — ไม่มีรายการค้างชำระ"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    } else {
                        Text(
                            "สแกน QR PromptPay เพื่อชำระเงิน",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            "ยอดเงินถูกฝังใน QR อัตโนมัติ",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Spacer(Modifier.height(8.dp))
                        QrImage(payload)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "ยอดชำระ: ${money(total)} บาท",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                val file = ReceiptPdfWriter.write(
                                    context = context,
                                    customer = state,
                                    shopName = shopName,
                                    shopSubtitle = shopSubtitle,
                                    receiptFooter = receiptFooter,
                                    payload = payload,
                                    total = total,
                                    qrBitmap = renderQrBitmap(payload, 512),
                                )
                                ReceiptPdfWriter.sharePdf(context, file)
                            }) { Text("แชร์ PDF") }
                            OutlinedButton(onClick = {
                                ReceiptPdfWriter.shareQr(
                                    context,
                                    renderQrBitmap(payload, 1024),
                                )
                            }) { Text("แชร์ QR") }
                        }
                    }
                }
            }

            if (receiptFooter.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                Text(receiptFooter, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

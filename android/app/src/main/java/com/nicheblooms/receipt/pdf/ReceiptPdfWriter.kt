package com.nicheblooms.receipt.pdf

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.nicheblooms.receipt.data.db.CustomerWithContracts
import com.nicheblooms.receipt.ui.money
import com.nicheblooms.receipt.ui.renderQrBitmap
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate

object ReceiptPdfWriter {

    private const val PAGE_WIDTH = 420
    private const val PAGE_HEIGHT = 595
    private const val MARGIN = 28f

    fun write(
        context: Context,
        customer: CustomerWithContracts,
        shopName: String,
        shopSubtitle: String,
        receiptFooter: String,
        payload: String,
        total: Double,
        qrBitmap: Bitmap?,
    ): File {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas
        val centerX = PAGE_WIDTH / 2f

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 17f
        }
        val smallPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            textSize = 9f
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.LEFT
            textSize = 11f
        }
        val rightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.RIGHT
            textSize = 11f
        }
        val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.LEFT
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 13f
        }
        val boldRightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 15f
        }
        val boldCenterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 13f
        }

        var y = MARGIN + 14f
        canvas.drawText(shopName, centerX, y, titlePaint)
        y += 16f
        canvas.drawText(shopSubtitle, centerX, y, smallPaint)
        y += 13f
        canvas.drawText(
            "วันที่ออก: ${LocalDate.now()}   |   เลขที่: INV-${customer.customer.id}",
            centerX, y, smallPaint,
        )
        y += 12f
        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, smallPaint)
        y += 20f

        canvas.drawText("ผู้รับบิล: ${customer.customer.name}", MARGIN, y, boldPaint)
        y += 20f

        canvas.drawText("รายการ", MARGIN, y, bodyPaint)
        canvas.drawText("ยอด (บาท)", PAGE_WIDTH - MARGIN, y, rightPaint)
        y += 14f

        customer.contracts.forEach { contract ->
            val label = "${contract.contract.itemName} " +
                "(จ่ายแล้ว ${contract.paidInstallments}/${contract.totalInstallments} งวด)"
            canvas.drawText("• $label", MARGIN, y, bodyPaint)
            canvas.drawText(money(contract.amountDue), PAGE_WIDTH - MARGIN, y, rightPaint)
            y += 16f
        }

        y += 6f
        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, smallPaint)
        y += 24f
        canvas.drawText("ยอดรวมที่ต้องชำระ", MARGIN, y, boldPaint)
        canvas.drawText("${money(total)} บาท", PAGE_WIDTH - MARGIN, y, boldRightPaint)
        y += 30f

        val qrSize = 120f
        val qr = qrBitmap ?: renderQrBitmap(payload, 512)
        if (qr != null) {
            canvas.drawText("สแกน QR PromptPay เพื่อชำระเงิน", centerX, y, smallPaint)
            y += 12f
            canvas.drawBitmap(
                qr,
                null,
                RectF(centerX - qrSize / 2, y, centerX + qrSize / 2, y + qrSize),
                null,
            )
            y += qrSize + 16f
            canvas.drawText("ยอดชำระ: ${money(total)} บาท", centerX, y, boldCenterPaint)
        }

        if (receiptFooter.isNotBlank()) {
            canvas.drawText(receiptFooter, centerX, PAGE_HEIGHT - MARGIN, smallPaint)
        }

        doc.finishPage(page)

        val dir = File(context.filesDir, "receipts").apply { mkdirs() }
        val safeName = customer.customer.name.replace(" ", "").replace("คุณ", "")
        val file = File(dir, "receipt_${customer.customer.id}_$safeName.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    fun sharePdf(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "แชร์ใบเสร็จ"))
    }

    fun shareQr(context: Context, bitmap: Bitmap?) {
        if (bitmap == null) return
        val dir = File(context.filesDir, "receipts").apply { mkdirs() }
        val file = File(dir, "qr_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "แชร์ QR"))
    }
}

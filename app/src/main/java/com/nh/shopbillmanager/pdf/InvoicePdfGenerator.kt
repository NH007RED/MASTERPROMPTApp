package com.nh.shopbillmanager.pdf

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.nh.shopbillmanager.data.dao.InvoiceWithDetails
import com.nh.shopbillmanager.data.dao.SalesSummaryRow
import com.nh.shopbillmanager.data.dao.TopSellingProductRow
import com.nh.shopbillmanager.data.entity.ShopSettingsEntity
import com.nh.shopbillmanager.domain.model.PaperSize
import com.nh.shopbillmanager.utils.DateUtils
import com.nh.shopbillmanager.utils.MoneyUtils
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object InvoicePdfGenerator {

    fun generateInvoicePdf(
        context: Context,
        details: InvoiceWithDetails,
        settings: ShopSettingsEntity,
        paperSize: PaperSize
    ): File {
        val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val safeNum = details.invoice.invoiceNumber.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val file = File(dir, "Invoice_${safeNum}_${paperSize.value}.pdf")

        val document = PdfDocument()
        when (paperSize) {
            PaperSize.A4 -> drawA4Invoice(document, details, settings)
            PaperSize.RECEIPT_58 -> drawThermalReceipt(document, details, settings, widthPt = 165)
            PaperSize.RECEIPT_80 -> drawThermalReceipt(document, details, settings, widthPt = 227)
        }

        FileOutputStream(file).use { out ->
            document.writeTo(out)
        }
        document.close()
        return file
    }

    private fun drawA4Invoice(
        document: PdfDocument,
        details: InvoiceWithDetails,
        settings: ShopSettingsEntity
    ) {
        val pageWidth = 595
        val pageHeight = 842
        val margin = 36f
        val contentRight = pageWidth - margin
        val cur = settings.currencySymbol.ifBlank { "₹" }

        val titlePaint = Paint().apply {
            color = Color.rgb(23, 59, 120)
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val boldPaint = Paint().apply {
            color = Color.rgb(17, 24, 39)
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val textPaint = Paint().apply {
            color = Color.rgb(31, 41, 55)
            textSize = 10f
            isAntiAlias = true
        }
        val mutedPaint = Paint().apply {
            color = Color.rgb(100, 116, 139)
            textSize = 9.5f
            isAntiAlias = true
        }
        val linePaint = Paint().apply {
            color = Color.rgb(226, 232, 240)
            strokeWidth = 1f
        }
        val headerBgPaint = Paint().apply {
            color = Color.rgb(37, 99, 235)
        }
        val whiteBoldPaint = Paint().apply {
            color = Color.WHITE
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        var pageNum = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas
        var y = margin

        // Header with optional Logo
        var textStartX = margin
        if (settings.logoPath.isNotBlank()) {
            val logoFile = File(settings.logoPath)
            if (logoFile.exists()) {
                val bmp = BitmapFactory.decodeFile(logoFile.absolutePath)
                if (bmp != null) {
                    val logoSize = 48
                    val dest = Rect(margin.toInt(), y.toInt(), (margin + logoSize).toInt(), (y + logoSize).toInt())
                    canvas.drawBitmap(bmp, null, dest, null)
                    textStartX = margin + logoSize + 12f
                }
            }
        }

        canvas.drawText(settings.shopName.ifBlank { "NH Shop" }, textStartX, y + 18f, titlePaint)
        var shopY = y + 32f
        if (settings.address.isNotBlank()) {
            canvas.drawText(settings.address, textStartX, shopY, mutedPaint)
            shopY += 13f
        }
        val contactLine = buildString {
            if (settings.mobile.isNotBlank()) append("Ph: ${settings.mobile}")
            if (settings.gstin.isNotBlank()) {
                if (isNotEmpty()) append("  |  ")
                append("GSTIN: ${settings.gstin}")
            }
        }
        if (contactLine.isNotBlank()) {
            canvas.drawText(contactLine, textStartX, shopY, mutedPaint)
            shopY += 13f
        }

        // Invoice metadata on top-right
        val invTitlePaint = Paint(boldPaint).apply {
            textSize = 14f
            textAlign = Paint.Align.RIGHT
            color = Color.rgb(37, 99, 235)
        }
        val rightPaint = Paint(textPaint).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText("TAX INVOICE", contentRight, y + 16f, invTitlePaint)
        canvas.drawText("No: ${details.invoice.invoiceNumber}", contentRight, y + 32f, rightPaint)
        canvas.drawText("Date: ${DateUtils.formatDate(details.invoice.invoiceDate)}", contentRight, y + 46f, rightPaint)
        canvas.drawText("Status: ${details.invoice.paymentStatus}", contentRight, y + 60f, rightPaint)

        y = maxOf(shopY, y + 70f) + 8f
        canvas.drawLine(margin, y, contentRight, y, linePaint)
        y += 16f

        // Customer Block
        canvas.drawText("BILL TO:", margin, y, boldPaint)
        y += 14f
        canvas.drawText(details.invoice.customerNameSnapshot, margin, y, boldPaint)
        y += 13f
        if (details.invoice.customerMobileSnapshot.isNotBlank()) {
            canvas.drawText("Mobile: ${details.invoice.customerMobileSnapshot}", margin, y, textPaint)
            y += 13f
        }
        if (details.invoice.customerAddressSnapshot.isNotBlank()) {
            canvas.drawText(details.invoice.customerAddressSnapshot, margin, y, mutedPaint)
            y += 13f
        }
        y += 10f

        // Table Header
        fun drawTableHeader(c: Canvas, topY: Float): Float {
            c.drawRect(margin, topY, contentRight, topY + 22f, headerBgPaint)
            c.drawText("#", margin + 6f, topY + 14f, whiteBoldPaint)
            c.drawText("Item", margin + 26f, topY + 14f, whiteBoldPaint)
            c.drawText("Qty", margin + 250f, topY + 14f, whiteBoldPaint)
            c.drawText("Rate", margin + 320f, topY + 14f, whiteBoldPaint)
            c.drawText("Disc", margin + 395f, topY + 14f, whiteBoldPaint)
            val totalHdr = Paint(whiteBoldPaint).apply { textAlign = Paint.Align.RIGHT }
            c.drawText("Total", contentRight - 6f, topY + 14f, totalHdr)
            return topY + 28f
        }

        y = drawTableHeader(canvas, y)

        details.items.forEachIndexed { idx, item ->
            if (y > pageHeight - 150f) {
                document.finishPage(page)
                pageNum++
                page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                y = drawTableHeader(canvas, margin)
            }
            canvas.drawText("${idx + 1}", margin + 6f, y + 10f, textPaint)
            val name = if (item.productNameSnapshot.length > 32) {
                item.productNameSnapshot.take(30) + "…"
            } else {
                item.productNameSnapshot
            }
            canvas.drawText(name, margin + 26f, y + 10f, textPaint)
            canvas.drawText("${MoneyUtils.formatQty(item.quantityMillis)} ${item.unitSnapshot}", margin + 250f, y + 10f, textPaint)
            canvas.drawText(MoneyUtils.formatPaise(item.unitPricePaise, cur), margin + 320f, y + 10f, textPaint)
            canvas.drawText(MoneyUtils.formatPaise(item.discountPaise, cur), margin + 395f, y + 10f, textPaint)
            canvas.drawText(MoneyUtils.formatPaise(item.lineTotalPaise, cur), contentRight - 6f, y + 10f, rightPaint)
            y += 18f
            canvas.drawLine(margin, y, contentRight, y, linePaint)
            y += 4f
        }

        y += 12f
        if (y > pageHeight - 140f) {
            document.finishPage(page)
            pageNum++
            page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
            canvas = page.canvas
            y = margin
        }

        // Totals Summary
        val labelX = contentRight - 170f
        val inv = details.invoice
        fun drawSummaryRow(label: String, value: String, isBold: Boolean = false) {
            val p = if (isBold) boldPaint else textPaint
            val rp = Paint(p).apply { textAlign = Paint.Align.RIGHT }
            canvas.drawText(label, labelX, y, p)
            canvas.drawText(value, contentRight, y, rp)
            y += 16f
        }

        drawSummaryRow("Subtotal:", MoneyUtils.formatPaise(inv.subtotalPaise, cur))
        val totalDiscount = inv.itemDiscountTotalPaise + inv.overallDiscountPaise
        if (totalDiscount > 0L) {
            drawSummaryRow("Discount:", "-${MoneyUtils.formatPaise(totalDiscount, cur)}")
        }
        if (inv.taxEnabled && inv.taxPaise > 0L) {
            drawSummaryRow("Tax (${MoneyUtils.bpsToPercentString(inv.taxRateBps)}):", MoneyUtils.formatPaise(inv.taxPaise, cur))
        }
        canvas.drawLine(labelX, y - 6f, contentRight, y - 6f, linePaint)
        drawSummaryRow("Grand Total:", MoneyUtils.formatPaise(inv.grandTotalPaise, cur), isBold = true)
        drawSummaryRow("Paid Amount:", MoneyUtils.formatPaise(inv.paidAmountPaise, cur))
        drawSummaryRow("Due Amount:", MoneyUtils.formatPaise(inv.dueAmountPaise, cur), isBold = true)

        // Footer
        if (settings.invoiceFooter.isNotBlank()) {
            val footerPaint = Paint(mutedPaint).apply { textAlign = Paint.Align.CENTER }
            canvas.drawText(settings.invoiceFooter, pageWidth / 2f, pageHeight - margin, footerPaint)
        }

        document.finishPage(page)
    }

    private fun drawThermalReceipt(
        document: PdfDocument,
        details: InvoiceWithDetails,
        settings: ShopSettingsEntity,
        widthPt: Int
    ) {
        val margin = 8f
        val contentWidth = widthPt - margin * 2
        val estimatedHeight = 280 + details.items.size * 30
        val page = document.startPage(PdfDocument.PageInfo.Builder(widthPt, estimatedHeight, 1).create())
        val canvas = page.canvas
        val cur = settings.currencySymbol.ifBlank { "₹" }

        val centerBold = Paint().apply {
            color = Color.BLACK
            textSize = if (widthPt < 180) 9.5f else 11f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        val centerSmall = Paint().apply {
            color = Color.DKGRAY
            textSize = if (widthPt < 180) 7f else 8f
            typeface = Typeface.MONOSPACE
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        val leftText = Paint().apply {
            color = Color.BLACK
            textSize = if (widthPt < 180) 7.2f else 8.2f
            typeface = Typeface.MONOSPACE
            isAntiAlias = true
        }
        val rightText = Paint(leftText).apply { textAlign = Paint.Align.RIGHT }
        val leftBold = Paint(leftText).apply { typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD) }
        val rightBold = Paint(leftBold).apply { textAlign = Paint.Align.RIGHT }
        val dashPaint = Paint().apply {
            color = Color.GRAY
            strokeWidth = 0.7f
        }

        var y = 18f
        val cx = widthPt / 2f
        canvas.drawText(settings.shopName.ifBlank { "NH Shop" }, cx, y, centerBold)
        y += 12f
        if (settings.address.isNotBlank()) {
            canvas.drawText(settings.address.take(30), cx, y, centerSmall)
            y += 10f
        }
        if (settings.mobile.isNotBlank()) {
            canvas.drawText("Ph: ${settings.mobile}", cx, y, centerSmall)
            y += 10f
        }
        if (settings.gstin.isNotBlank()) {
            canvas.drawText("GSTIN: ${settings.gstin}", cx, y, centerSmall)
            y += 10f
        }

        canvas.drawLine(margin, y, widthPt - margin, y, dashPaint)
        y += 11f
        canvas.drawText("Inv: ${details.invoice.invoiceNumber}", margin, y, leftBold)
        y += 10f
        canvas.drawText(DateUtils.formatDateTime(details.invoice.invoiceDate), margin, y, leftText)
        y += 10f
        canvas.drawText("Cust: ${details.invoice.customerNameSnapshot}", margin, y, leftText)
        y += 8f
        canvas.drawLine(margin, y, widthPt - margin, y, dashPaint)
        y += 11f

        details.items.forEach { item ->
            val maxChars = if (widthPt < 180) 22 else 30
            canvas.drawText(item.productNameSnapshot.take(maxChars), margin, y, leftBold)
            y += 10f
            val qtyRate = "${MoneyUtils.formatQty(item.quantityMillis)} ${item.unitSnapshot} x ${MoneyUtils.formatPaise(item.unitPricePaise, cur)}"
            canvas.drawText(qtyRate, margin, y, leftText)
            canvas.drawText(MoneyUtils.formatPaise(item.lineTotalPaise, cur), widthPt - margin, y, rightText)
            y += 12f
        }

        canvas.drawLine(margin, y, widthPt - margin, y, dashPaint)
        y += 12f
        val inv = details.invoice
        canvas.drawText("Subtotal", margin, y, leftText)
        canvas.drawText(MoneyUtils.formatPaise(inv.subtotalPaise, cur), widthPt - margin, y, rightText)
        y += 11f

        val disc = inv.itemDiscountTotalPaise + inv.overallDiscountPaise
        if (disc > 0L) {
            canvas.drawText("Discount", margin, y, leftText)
            canvas.drawText("-${MoneyUtils.formatPaise(disc, cur)}", widthPt - margin, y, rightText)
            y += 11f
        }
        if (inv.taxEnabled && inv.taxPaise > 0L) {
            canvas.drawText("Tax", margin, y, leftText)
            canvas.drawText(MoneyUtils.formatPaise(inv.taxPaise, cur), widthPt - margin, y, rightText)
            y += 11f
        }

        canvas.drawText("TOTAL", margin, y, leftBold)
        canvas.drawText(MoneyUtils.formatPaise(inv.grandTotalPaise, cur), widthPt - margin, y, rightBold)
        y += 12f
        canvas.drawText("Paid", margin, y, leftText)
        canvas.drawText(MoneyUtils.formatPaise(inv.paidAmountPaise, cur), widthPt - margin, y, rightText)
        y += 11f
        canvas.drawText("Due (${inv.paymentStatus})", margin, y, leftText)
        canvas.drawText(MoneyUtils.formatPaise(inv.dueAmountPaise, cur), widthPt - margin, y, rightText)
        y += 14f

        if (settings.invoiceFooter.isNotBlank()) {
            canvas.drawText(settings.invoiceFooter.take(32), cx, y, centerSmall)
        }
        document.finishPage(page)
    }

    fun generateSalesReportPdf(
        context: Context,
        periodTitle: String,
        summary: SalesSummaryRow,
        paymentsTotalPaise: Long,
        topProducts: List<TopSellingProductRow>,
        settings: ShopSettingsEntity
    ): File {
        val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val file = File(dir, "Sales_Report_${System.currentTimeMillis()}.pdf")
        val document = PdfDocument()
        val page = document.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
        val canvas = page.canvas
        val cur = settings.currencySymbol.ifBlank { "₹" }
        val margin = 36f
        val right = 595 - margin

        val titlePaint = Paint().apply {
            color = Color.rgb(23, 59, 120)
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val boldPaint = Paint().apply {
            color = Color.rgb(17, 24, 39)
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val textPaint = Paint().apply {
            color = Color.rgb(55, 65, 81)
            textSize = 10.5f
            isAntiAlias = true
        }
        val rightPaint = Paint(textPaint).apply { textAlign = Paint.Align.RIGHT }

        var y = margin + 16f
        canvas.drawText("${settings.shopName.ifBlank { "NH Shop" }} - Sales Report", margin, y, titlePaint)
        y += 18f
        canvas.drawText("Period: $periodTitle", margin, y, textPaint)
        y += 24f

        fun row(label: String, value: String) {
            canvas.drawText(label, margin, y, boldPaint)
            canvas.drawText(value, right, y, rightPaint)
            y += 18f
        }

        val grossProfit = summary.totalSalesPaise - summary.totalCostPaise - summary.totalTaxPaise
        row("Total Bills:", summary.billCount.toString())
        row("Total Sales:", MoneyUtils.formatPaise(summary.totalSalesPaise, cur))
        row("Payments Received:", MoneyUtils.formatPaise(paymentsTotalPaise, cur))
        row("Outstanding Due:", MoneyUtils.formatPaise(summary.totalDuePaise, cur))
        row("Total Discounts:", MoneyUtils.formatPaise(summary.totalDiscountsPaise, cur))
        row("Total Tax:", MoneyUtils.formatPaise(summary.totalTaxPaise, cur))
        row("Estimated Gross Profit:", MoneyUtils.formatPaise(grossProfit, cur))

        y += 18f
        canvas.drawText("Top Selling Products", margin, y, titlePaint.apply { textSize = 14f })
        y += 20f
        topProducts.forEachIndexed { idx, prod ->
            if (y < 790f) {
                canvas.drawText(
                    "${idx + 1}. ${prod.productName} (${MoneyUtils.formatQty(prod.totalQuantityMillis)} ${prod.unit})",
                    margin,
                    y,
                    textPaint
                )
                canvas.drawText(MoneyUtils.formatPaise(prod.totalRevenuePaise, cur), right, y, rightPaint)
                y += 16f
            }
        }

        document.finishPage(page)
        FileOutputStream(file).use { document.writeTo(it) }
        document.close()
        return file
    }

    fun renderPdfPages(file: File): List<Bitmap> {
        val bitmaps = mutableListOf<Bitmap>()
        val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        pfd.use {
            val renderer = PdfRenderer(it)
            renderer.use { pdf ->
                for (i in 0 until pdf.pageCount) {
                    val page = pdf.openPage(i)
                    page.use { p ->
                        val scale = 2
                        val bmp = Bitmap.createBitmap(
                            p.width * scale,
                            p.height * scale,
                            Bitmap.Config.ARGB_8888
                        )
                        bmp.eraseColor(Color.WHITE)
                        p.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmaps.add(bmp)
                    }
                }
            }
        }
        return bitmaps
    }

    fun sharePdf(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Invoice PDF"))
    }

    fun savePdfToUri(context: Context, sourceFile: File, targetUri: Uri): Result<Unit> {
        return try {
            context.contentResolver.openOutputStream(targetUri)?.use { out ->
                FileInputStream(sourceFile).use { input ->
                    input.copyTo(out)
                }
            } ?: return Result.failure(IllegalStateException("Unable to open destination file"))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun printPdf(context: Context, file: File, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(file.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback?
            ) {
                val fd = destination?.fileDescriptor
                if (fd == null) {
                    callback?.onWriteFailed("Invalid print destination")
                    return
                }
                try {
                    FileInputStream(file).use { input ->
                        FileOutputStream(fd).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback?.onWriteFailed(e.message)
                }
            }
        }
        printManager.print(jobName, adapter, null)
    }
}

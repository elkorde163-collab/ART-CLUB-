package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.example.model.AttendanceRecord
import com.example.model.Member
import com.example.model.MembershipCard
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ExportHelper {

    private fun exportsDir(context: Context): File {
        return File(context.cacheDir, "exports").apply { mkdirs() }
    }

    fun exportMembersCsvExcel(context: Context, members: List<Member>): Result<File> = runCatching {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val file = File(exportsDir(context), "ART_CLUB_Members_$stamp.csv")
        val sb = StringBuilder()
        // UTF-8 BOM so Microsoft Excel renders Arabic & English cleanly
        sb.append('\uFEFF')
        sb.append("Membership ID,Full Name,Username,Phone,Email,Type,Department,Supervisor,Status,Reg Date,Reg Time\n")
        members.forEach { m ->
            sb.append(
                listOf(
                    m.membershipNumber,
                    m.fullName,
                    m.username,
                    m.phone,
                    m.email,
                    m.membershipType,
                    m.departmentName,
                    m.supervisorName,
                    m.status,
                    m.registrationDate,
                    m.registrationTime
                ).joinToString(",") { cell -> "\"${cell.replace("\"", "\"\"")}\"" }
            ).append('\n')
        }
        file.writeText(sb.toString(), Charsets.UTF_8)
        file
    }

    fun exportAttendanceCsvExcel(context: Context, records: List<AttendanceRecord>): Result<File> = runCatching {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val file = File(exportsDir(context), "ART_CLUB_Attendance_$stamp.csv")
        val sb = StringBuilder()
        sb.append('\uFEFF')
        sb.append("Date,Time,Membership ID,Member Name,Department,Status,Notes,Recorded By\n")
        records.forEach { r ->
            sb.append(
                listOf(
                    r.attendanceDate,
                    r.attendanceTime,
                    r.membershipNumber,
                    r.memberName,
                    r.departmentName,
                    r.status,
                    r.notes,
                    r.recordedByName
                ).joinToString(",") { cell -> "\"${cell.replace("\"", "\"\"")}\"" }
            ).append('\n')
        }
        file.writeText(sb.toString(), Charsets.UTF_8)
        file
    }

    fun exportReportPdf(
        context: Context,
        title: String,
        subtitle: String,
        rows: List<List<String>>
    ): Result<File> = runCatching {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val file = File(exportsDir(context), "ART_CLUB_Report_$stamp.pdf")
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842

        val bgPaint = Paint().apply { color = Color.parseColor("#08050E") }
        val headerPaint = Paint().apply {
            color = Color.parseColor("#D4AF37")
            textSize = 20f
            typeface = Typeface.DEFAULT_BOLD
        }
        val subPaint = Paint().apply {
            color = Color.parseColor("#D8B4FE")
            textSize = 11f
        }
        val rowPaint = Paint().apply {
            color = Color.parseColor("#F8F4EC")
            textSize = 10f
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#3A2463")
            strokeWidth = 1f
        }

        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas
        drawReportPageHeader(canvas, pageWidth, pageHeight, title, subtitle, bgPaint, headerPaint, subPaint)

        var y = 110f
        rows.forEach { cols ->
            if (y > pageHeight - 50f) {
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                drawReportPageHeader(canvas, pageWidth, pageHeight, title, subtitle, bgPaint, headerPaint, subPaint)
                y = 110f
            }
            val lineText = cols.joinToString("  |  ")
            canvas.drawText(lineText.take(92), 32f, y, rowPaint)
            canvas.drawLine(32f, y + 6f, pageWidth - 32f, y + 6f, linePaint)
            y += 24f
        }
        doc.finishPage(page)
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        file
    }

    private fun drawReportPageHeader(
        canvas: Canvas,
        width: Int,
        height: Int,
        title: String,
        subtitle: String,
        bgPaint: Paint,
        headerPaint: Paint,
        subPaint: Paint
    ) {
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)
        canvas.drawText("ART CLUB • $title", 32f, 48f, headerPaint)
        canvas.drawText(subtitle, 32f, 70f, subPaint)
    }

    fun exportMembershipCardPdf(context: Context, card: MembershipCard): Result<File> = runCatching {
        val file = File(exportsDir(context), "ART_CLUB_Card_${card.membershipNumber}.pdf")
        val doc = PdfDocument()
        val width = 540
        val height = 340
        val page = doc.startPage(PdfDocument.PageInfo.Builder(width, height, 1).create())
        val canvas = page.canvas

        val bg = Paint().apply { color = Color.parseColor("#120A21") }
        val border = Paint().apply {
            color = Color.parseColor("#D4AF37")
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        val goldPaint = Paint().apply {
            color = Color.parseColor("#D4AF37")
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
        }
        val titlePaint = Paint().apply {
            color = Color.parseColor("#F8F4EC")
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
        }
        val metaPaint = Paint().apply {
            color = Color.parseColor("#D8B4FE")
            textSize = 12f
        }

        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bg)
        canvas.drawRoundRect(RectF(14f, 14f, width - 14f, height - 14f), 20f, 20f, border)

        canvas.drawText("ART CLUB", 36f, 56f, goldPaint)
        canvas.drawText("OFFICIAL MEMBERSHIP CARD", 36f, 78f, metaPaint)

        canvas.drawText(card.fullName, 36f, 136f, titlePaint)
        canvas.drawText("ID: ${card.membershipNumber}", 36f, 170f, goldPaint.apply { textSize = 18f })
        canvas.drawText("Category: ${card.membershipCategory}", 36f, 204f, metaPaint)
        canvas.drawText("Issued: ${card.registrationDate}", 36f, 228f, metaPaint)
        canvas.drawText("Status: ${card.status}", 36f, 252f, metaPaint)
        canvas.drawText("MORE THAN A CLUB — CREATIVITY & EXCELLENCE", 36f, 302f, metaPaint.apply { textSize = 9.5f })

        val qrBitmap = QrCodeHelper.generateQrBitmap(card.qrPayload, sizePx = 150)
        if (qrBitmap != null) {
            canvas.drawBitmap(qrBitmap, width - 190f, 95f, null)
        }

        doc.finishPage(page)
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        file
    }

    fun exportBackupJsonFile(context: Context, backupName: String, json: String): Result<File> = runCatching {
        val safeName = backupName.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val file = File(exportsDir(context), "ART_CLUB_Backup_${safeName}.json")
        file.writeText(json, Charsets.UTF_8)
        file
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    fun printPdfFile(context: Context, pdfFile: File, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(pdfFile.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                try {
                    FileInputStream(pdfFile).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                }
            }
        }
        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
    }
}

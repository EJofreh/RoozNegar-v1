package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.provider.OpenableColumns
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.ProjectItem
import com.example.model.TaskAttachment
import com.example.model.TaskItem
import java.io.File
import java.io.FileOutputStream

object ExportUtils {

    private fun exportsDir(context: Context): File =
        File(context.cacheDir, "exports").apply { mkdirs() }

    private fun shareFile(context: Context, file: File, mimeType: String, title: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun exportGoogleCalIcs(context: Context, tasks: List<TaskItem>) {
        val lines = mutableListOf("BEGIN:VCALENDAR", "VERSION:2.0", "PRODID:-//روزنگار//FA")
        tasks.filter { !it.archived && it.dueDate.isNotBlank() }.forEach { t ->
            val cleanDate = t.dueDate.replace("-", "")
            val cleanTime = (t.dueTime.ifBlank { "09:00" }).replace(":", "") + "00"
            lines.addAll(
                listOf(
                    "BEGIN:VEVENT",
                    "UID:${t.id}@myplanner",
                    "DTSTART:${cleanDate}T$cleanTime",
                    "SUMMARY:${t.title}",
                    "DESCRIPTION:${t.description}",
                    "END:VEVENT"
                )
            )
        }
        lines.add("END:VCALENDAR")
        val file = File(exportsDir(context), "my-planner-calendar.ics")
        file.writeText(lines.joinToString("\r\n"), Charsets.UTF_8)
        shareFile(context, file, "text/calendar", "همگام‌سازی با تقویم (.ics)")
    }

    fun exportExcelCsv(context: Context, tasks: List<TaskItem>) {
        val headers = listOf("عنوان", "اولویت", "وضعیت", "تاریخ موعد", "ساعت", "مدت(دقیقه)", "مسئول", "پیشرفت%")
        val rows = tasks.map { t ->
            listOf(
                t.title,
                TaskLabelUtils.priorityLabel(t.priority),
                TaskLabelUtils.statusLabel(t.status),
                t.dueDate,
                t.dueTime,
                t.durationMin.toString(),
                t.assignee,
                t.progress.toString()
            )
        }
        val body = (listOf(headers) + rows).joinToString("\n") { row ->
            row.joinToString(",") { cell ->
                "\"${cell.replace("\"", "\"\"")}\""
            }
        }
        val file = File(exportsDir(context), "my-planner-report.csv")
        file.writeText("\uFEFF$body", Charsets.UTF_8)
        shareFile(context, file, "text/csv", "خروجی Excel (.csv)")
    }

    fun exportBackupJson(context: Context, jsonContent: String) {
        val file = File(exportsDir(context), "my-planner-backup.json")
        file.writeText(jsonContent, Charsets.UTF_8)
        shareFile(context, file, "application/json", "پشتیبان‌گیری روزنگار (JSON)")
    }

    fun exportReportPdf(
        context: Context,
        project: ProjectItem?,
        tasks: List<TaskItem>,
        userName: String,
        calendarType: String
    ) {
        val filtered = tasks.filter { !it.archived && (project == null || it.projectId == project.id) }
        val doneCount = filtered.count { it.status == "done" }
        val pct = if (filtered.isNotEmpty()) ((doneCount * 100f) / filtered.size).toInt() else 0

        val typeface = runCatching { ResourcesCompat.getFont(context, R.font.vazirmatn) }.getOrNull()
        val pdf = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        var pageNum = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E3A8A")
            textSize = 16f
            isFakeBoldText = true
            typeface?.let { this.typeface = it }
        }
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 10f
            typeface?.let { this.typeface = it }
        }
        val rowPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 10.5f
            typeface?.let { this.typeface = it }
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 1f
        }
        val accentPaint = Paint().apply {
            color = Color.parseColor("#2563EB")
            strokeWidth = 2f
        }

        fun drawTextBlock(text: String, paint: TextPaint, x: Float, y: Float, width: Int): Float {
            val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setIncludePad(false)
                .build()
            canvas.save()
            canvas.translate(x, y)
            layout.draw(canvas)
            canvas.restore()
            return layout.height.toFloat()
        }

        var y = 36f
        val heading = if (project != null) "گزارش پروژه: ${project.name}" else "گزارش جامع روزنگار"
        y += drawTextBlock(heading, titlePaint, 36f, y, pageWidth - 72) + 6f
        val todayStr = JalaliCalendar.formatDisplayDate(JalaliCalendar.todayIso(), calendarType)
        val meta = "تاریخ تهیه: $todayStr  •  کاربر: $userName  •  تکمیل‌شده: $doneCount از ${filtered.size} ($pct%)"
        y += drawTextBlock(meta, subPaint, 36f, y, pageWidth - 72) + 10f
        canvas.drawLine(36f, y, (pageWidth - 36).toFloat(), y, accentPaint)
        y += 14f

        if (filtered.isEmpty()) {
            drawTextBlock("وظیفه‌ای ثبت نشده است.", rowPaint, 36f, y, pageWidth - 72)
        } else {
            filtered.forEachIndexed { idx, task ->
                if (y > pageHeight - 80) {
                    pdf.finishPage(page)
                    pageNum++
                    page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                    canvas = page.canvas
                    y = 40f
                }
                val dateLabel = JalaliCalendar.formatDisplayDate(task.dueDate, calendarType)
                val lineText = "${idx + 1}. ${task.title}  |  ${TaskLabelUtils.priorityLabel(task.priority)}  |  ${TaskLabelUtils.statusLabel(task.status)}  |  $dateLabel (${task.dueTime})  |  ${task.progress}%"
                y += drawTextBlock(lineText, rowPaint, 36f, y, pageWidth - 72) + 6f
                canvas.drawLine(36f, y, (pageWidth - 36).toFloat(), y, linePaint)
                y += 8f
            }
        }

        val footerY = (pageHeight - 36).toFloat()
        drawTextBlock(
            "اپلیکیشن روزنگار • طراحی و توسعه: ابراهیم غلامزاده جفره (Ebrahim Gholamzadeh Jofreh)",
            subPaint,
            36f,
            footerY,
            pageWidth - 72
        )
        pdf.finishPage(page)

        val filename = if (project != null) "ruznegar-${project.id}.pdf" else "ruznegar-report.pdf"
        val file = File(exportsDir(context), filename)
        FileOutputStream(file).use { pdf.writeTo(it) }
        pdf.close()
        shareFile(context, file, "application/pdf", "دانلود / اشتراک گزارش PDF")
    }

    fun copyPickedAttachment(context: Context, uri: Uri): TaskAttachment? {
        return runCatching {
            val resolver = context.contentResolver
            var displayName = "attachment_${System.currentTimeMillis()}"
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) displayName = cursor.getString(idx) ?: displayName
                }
            }
            val mimeType = resolver.getType(uri) ?: "application/octet-stream"
            val attachDir = File(context.filesDir, "attachments").apply { mkdirs() }
            val safeName = "${System.currentTimeMillis()}_${displayName.replace(Regex("[^a-zA-Z0-9._-]"), "_")}"
            val destFile = File(attachDir, safeName)
            resolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return null
            TaskAttachment(name = displayName, type = mimeType, dataUrl = destFile.absolutePath)
        }.getOrNull()
    }
}

object TaskLabelUtils {
    fun priorityLabel(priority: String): String = when (priority) {
        "urgent" -> "فوری"
        "high" -> "زیاد"
        "medium" -> "متوسط"
        "low" -> "کم"
        else -> "متوسط"
    }

    fun statusLabel(status: String): String = when (status) {
        "todo" -> "انجام‌نشده"
        "in_progress" -> "در حال انجام"
        "paused" -> "متوقف‌شده"
        "done" -> "تکمیل‌شده"
        else -> status
    }

    fun repeatLabel(repeat: String): String = when (repeat) {
        "none" -> "بدون تکرار"
        "daily" -> "روزانه"
        "weekly" -> "هفتگی"
        "monthly" -> "ماهانه"
        "custom" -> "سفارشی (هر ۳ روز)"
        else -> repeat
    }
}

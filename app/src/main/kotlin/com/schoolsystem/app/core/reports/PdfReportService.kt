package com.schoolsystem.app.core.reports

import com.google.zxing.BarcodeFormat
import com.google.zxing.client.j2se.MatrixToImageWriter
import com.google.zxing.qrcode.QRCodeWriter
import com.lowagie.text.*
import com.lowagie.text.pdf.*
import java.awt.Color
import java.io.ByteArrayOutputStream
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.Path
import java.text.DecimalFormat
import java.time.LocalDate
import kotlin.collections.List

data class ReportHeader(
    val ministry: String = "جمهورية العراق - وزارة التربية",
    val directorate: String = "",
    val schoolName: String = "مدرسة الأمل النموذجية",
    val schoolYear: String = LocalDate.now().let {
        val start = if (it.monthValue >= 9) it.year else it.year - 1
        "$start - ${start + 1}"
    }
)

data class ExamQuestion(
    val text: String,
    val marks: Int? = null,
    val branches: List<String> = emptyList(),
    val answerLines: Int = 0
)

data class ExamPaperData(
    val ministry: String = "جمهورية العراق - وزارة التربية",
    val examTitle: String = "الامتحان الشهري - الشهر الأول",
    val duration: String = "الوقت: ساعة واحدة",
    val schoolName: String = "مدرسة الأمل النموذجية",
    val grade: String = "الأول متوسط",
    val subjectName: String,
    val note: String = "ملاحظة: الإجابة عن جميع الأسئلة الآتية.",
    val questions: List<String> = emptyList(),
    val teacherName: String = "أستاذ المادة المحترم",
    val detailedQuestions: List<ExamQuestion> = emptyList(),
    val date: String = "",
    val dayName: String = "",
    val year: String = ""
)

data class ExamScheduleEntry(
    val date: String,
    val day: String,
    val subjectName: String,
    val grade: String,
    val time: String,
    val hall: String = "القاعة الامتحانية الرئيسية"
)

data class MasterScheduleEntry(
    val gradeLabel: String,
    val day: String,
    val period: Int,
    val subjectName: String,
    val teacherName: String
)

data class ReceiptData(
    val receiptNumber: String,
    val studentName: String,
    val amount: Double,
    val date: String,
    val note: String,
    val recordedBy: String
)

object PdfReportService {
    private const val RTL = PdfWriter.RUN_DIRECTION_RTL

    private const val START = Element.ALIGN_LEFT
    private const val END = Element.ALIGN_RIGHT
    private const val CENTER = Element.ALIGN_CENTER

    private val headFill = Color(214, 226, 240)
    private val zebraFill = Color(245, 247, 250)
    private val lineColor = Color(150, 160, 175)

    private fun resource(path: String): ByteArray? =
        PdfReportService::class.java.getResourceAsStream(path)?.use { it.readBytes() }

    private fun windowsFont(fileName: String): ByteArray? {
        val path = java.nio.file.Paths.get(System.getenv("WINDIR") ?: "C:\\Windows", "Fonts", fileName)
        return if (Files.isRegularFile(path)) Files.readAllBytes(path) else null
    }

    private fun baseFont(name: String, bytes: ByteArray) = BaseFont.createFont(
        name, BaseFont.IDENTITY_H, BaseFont.EMBEDDED, true, bytes, null
    )

    private val regular: BaseFont by lazy {
        windowsFont("tahoma.ttf")?.let { return@lazy baseFont("tahoma.ttf", it) }
        windowsFont("arial.ttf")?.let { return@lazy baseFont("arial.ttf", it) }
        val bytes = resource("/fonts/Cairo-Regular.ttf")
            ?: throw IllegalStateException("Missing required font resource: /fonts/Cairo-Regular.ttf")
        baseFont("Cairo-Regular.ttf", bytes)
    }
    private val boldFile: BaseFont? by lazy {
        windowsFont("tahomabd.ttf")?.let { return@lazy baseFont("tahomabd.ttf", it) }
        windowsFont("arialbd.ttf")?.let { return@lazy baseFont("arialbd.ttf", it) }
        resource("/fonts/Cairo-Bold.ttf")?.let { baseFont("Cairo-Bold.ttf", it) }
    }

    private fun font(size: Float, bold: Boolean = false): Font {
        val real = if (bold) boldFile else null
        return when {
            real != null -> Font(real, size)
            bold -> Font(regular, size, Font.BOLD)
            else -> Font(regular, size)
        }
    }


    private fun cell(
        text: String,
        size: Float = 11f,
        bold: Boolean = false,
        align: Int = CENTER,
        fill: Color? = null,
        boxed: Boolean = false
    ) = PdfPCell(Phrase(text, font(size, bold))).apply {
        runDirection = RTL
        horizontalAlignment = align
        verticalAlignment = Element.ALIGN_MIDDLE
        isUseAscender = true
        isUseDescender = true
        setLeading(0f, 1.5f)
        setPadding(8f)
        if (fill != null) backgroundColor = fill
        if (boxed) {
            borderColor = lineColor
            borderWidth = 0.6f
        } else {
            border = Rectangle.NO_BORDER
        }
    }

    private fun table(vararg widths: Float) = PdfPTable(widths.size).apply {
        widthPercentage = 100f
        runDirection = RTL
        setWidths(widths)
    }

    private class PageFooter(private val school: String) : PdfPageEventHelper() {
        override fun onEndPage(writer: PdfWriter, document: Document) {
            val text = "$school  |  تاريخ الطباعة: ${LocalDate.now()}  |  صفحة ${writer.pageNumber}"
            ColumnText.showTextAligned(
                writer.directContent, Element.ALIGN_CENTER, Phrase(text, font(8f)),
                document.pageSize.width / 2, 20f, 0f, RTL, 0
            )
        }
    }

    private fun render(
        target: Path,
        size: Rectangle,
        school: String,
        content: (Document) -> Unit
    ): Path {
        Files.createDirectories(target.toAbsolutePath().parent)
        Files.newOutputStream(target).use { output ->
            val document = Document(size, 32f, 32f, 32f, 42f)
            val writer = PdfWriter.getInstance(document, output)
            writer.setPageEvent(PageFooter(school))
            document.open()
            try {
                content(document)
            } finally {
                document.close()
            }
        }
        return target
    }

    private fun letterhead(document: Document, header: ReportHeader, title: String) {
        val top = table(1.3f, 0.8f, 1.3f)
        val official = listOf(header.ministry, header.directorate, header.schoolName)
            .filter { it.isNotBlank() }.joinToString("\n")
        top.addCell(cell(official, 11f, bold = true, align = START).apply {
            setLeading(0f, 1.6f)
            setPaddingTop(6f)
            setPaddingBottom(6f)
        })

        val logoBytes = resource("/images/school-logo.png")
        if (logoBytes != null) {
            val logo = Image.getInstance(logoBytes).apply {
                scaleToFit(58f, 58f)
                setAlignment(Element.ALIGN_CENTER)
            }
            top.addCell(PdfPCell().apply {
                border = Rectangle.NO_BORDER
                horizontalAlignment = Element.ALIGN_CENTER
                verticalAlignment = Element.ALIGN_MIDDLE
                addElement(logo)
            })
        } else {
            top.addCell(cell(""))
        }
        top.addCell(cell("العام الدراسي\n${header.schoolYear}", 11f, bold = true, align = END).apply {
            setLeading(0f, 1.6f)
            setPaddingTop(6f)
            setPaddingBottom(6f)
        })
        document.add(top)

        val heading = table(1f)
        heading.addCell(cell(title, 15f, bold = true, align = CENTER).apply {
            border = Rectangle.BOTTOM
            borderWidthBottom = 1.5f
            borderColor = Color.DARK_GRAY
            setPaddingTop(14f)
            setPaddingBottom(12f)
        })
        heading.setSpacingAfter(14f)
        document.add(heading)
    }

    private fun dataTable(
        headers: List<String>,
        rows: List<List<String>>,
        size: Float,
        minHeight: Float = 0f
    ): PdfPTable {
        val result = table(*FloatArray(headers.size) { 1f })
        headers.forEach { result.addCell(cell(it, size + 1, bold = true, fill = headFill, boxed = true)) }
        result.setHeaderRows(1)
        rows.forEachIndexed { index, row ->
            val fill = if (index % 2 == 1) zebraFill else null
            headers.indices.forEach { column ->
                result.addCell(
                    cell(row.getOrElse(column) { "" }, size, fill = fill, boxed = true)
                        .apply { minimumHeight = minHeight }
                )
            }
        }
        return result
    }

    private fun signatures(document: Document, right: String, left: String) {
        val footer = table(1f, 1f)
        footer.addCell(cell("$right\n\n..............................", 11f, bold = true))
        footer.addCell(cell("$left\n\n..............................", 11f, bold = true))
        footer.setSpacingBefore(30f)
        footer.setKeepTogether(true)
        document.add(footer)
    }


    fun export(
        title: String,
        lines: List<String>,
        target: Path,
        header: ReportHeader = ReportHeader()
    ): Path = render(target, PageSize.A4, header.schoolName) { document ->
        letterhead(document, header, title)
        val body = table(1f)
        lines.forEachIndexed { index, line ->
            body.addCell(cell(line, align = START, fill = if (index % 2 == 1) zebraFill else null))
        }
        document.add(body)
    }

    fun exportExamsSchedule(
        title: String,
        entries: List<ExamScheduleEntry>,
        target: Path,
        header: ReportHeader = ReportHeader()
    ): Path = render(target, PageSize.A4, header.schoolName) { document ->
        letterhead(document, header, title)
        document.add(
            dataTable(
                listOf("التاريخ", "اليوم", "المادة الدراسية", "الصف", "وقت الامتحان", "القاعة"),
                entries.map { listOf(it.date, it.day, it.subjectName, it.grade, it.time, it.hall) },
                size = 10f
            )
        )
        signatures(document, "لجنة الامتحانات", "مدير المدرسة")
    }

    fun exportTeacherScheduleA3(
        target: Path,
        schedule: Map<String, List<String>> = emptyMap(),
        header: ReportHeader = ReportHeader(),
        title: String = "جدول الحصص الأسبوعي العام للمدرسين"
    ): Path = render(target, PageSize.A4.rotate(), header.schoolName) { document ->
        letterhead(document, header, title)
        val days = listOf("الأحد", "الإثنين", "الثلاثاء", "الأربعاء", "الخميس")
        val grid = table(0.75f, 1f, 1f, 1f, 1f, 1f)
        grid.addCell(cell("الحصة / اليوم", 10f, bold = true, fill = headFill, boxed = true))
        days.forEach { d ->
            grid.addCell(cell(d, 11f, bold = true, fill = headFill, boxed = true))
        }
        grid.setHeaderRows(1)

        (1..6).forEach { period ->
            grid.addCell(cell("الحصة $period", 10f, bold = true, fill = zebraFill, boxed = true).apply {
                minimumHeight = 36f
            })
            days.forEach { day ->
                val text = schedule[day]?.getOrNull(period - 1).orEmpty().ifBlank { "—" }
                grid.addCell(cell(text, 10f, bold = false, boxed = true).apply {
                    minimumHeight = 36f
                    setLeading(0f, 1.3f)
                })
            }
            if (period == 3) {
                grid.addCell(cell("فرصة واستراحة مدرسية", 10f, bold = true, fill = Color(220, 242, 232), boxed = true).apply {
                    colspan = 6
                    minimumHeight = 22f
                })
            }
        }

        document.add(grid)
        signatures(document, "مدير المدرسة", "مسؤول جدول الحصص")
    }

    fun countConsecutiveSlots(dayEntries: List<MasterScheduleEntry>): Int {
        val byTeacher = dayEntries
            .filter { it.teacherName.isNotBlank() }
            .groupBy { it.teacherName.trim().lowercase() }
        var consecutive = 0
        byTeacher.values.forEach { list ->
            val periods = list.map { it.period }.distinct().sorted()
            for (i in 1 until periods.size) {
                if (periods[i] == periods[i - 1] + 1) consecutive++
            }
        }
        return consecutive
    }

    fun exportMasterScheduleA3(
        target: Path,
        entries: List<MasterScheduleEntry>,
        header: ReportHeader = ReportHeader(),
        title: String = "الجدول الأسبوعي العام للمدرسة"
    ): Path {
        Files.createDirectories(target.toAbsolutePath().parent)
        Files.newOutputStream(target).use { output ->
            val document = Document(PageSize.A3.rotate(), 18f, 18f, 16f, 26f)
            val writer = PdfWriter.getInstance(document, output)
            writer.setPageEvent(PageFooter(header.schoolName))
            document.open()
            try {
                val top = table(1.5f, 0.7f, 1.5f)
                val official = listOf(header.ministry, header.directorate, header.schoolName)
                    .filter { it.isNotBlank() }.joinToString("  |  ")
                top.addCell(cell("$official\n$title", 11f, bold = true, align = START).apply {
                    setPadding(4f)
                    setLeading(0f, 1.4f)
                })
                val logoBytes = resource("/images/school-logo.png")
                if (logoBytes != null) {
                    val logo = Image.getInstance(logoBytes).apply {
                        scaleToFit(42f, 42f)
                        setAlignment(Element.ALIGN_CENTER)
                    }
                    top.addCell(PdfPCell().apply {
                        border = Rectangle.NO_BORDER
                        horizontalAlignment = Element.ALIGN_CENTER
                        verticalAlignment = Element.ALIGN_MIDDLE
                        setPadding(2f)
                        addElement(logo)
                    })
                } else {
                    top.addCell(cell(""))
                }
                top.addCell(cell("العام الدراسي: ${header.schoolYear}\nتاريخ الإصدار: ${LocalDate.now()}", 9.5f, bold = true, align = END).apply {
                    setPadding(4f)
                    setLeading(0f, 1.4f)
                })
                top.setSpacingAfter(6f)
                document.add(top)

                val days = listOf("الأحد", "الإثنين", "الثلاثاء", "الأربعاء", "الخميس")
                val classesOrder = entries.map { it.gradeLabel }.distinct().ifEmpty { listOf("—") }
                val lookup = entries.associateBy { Triple(it.day, it.gradeLabel, it.period) }

                val blueDayBg = Color(86, 134, 240)
                val coralBarBg = Color(241, 92, 109)
                val whiteBorder = Color.WHITE
                val stripeWhite = Color.WHITE
                val stripeGray = Color(230, 232, 235)
                val innerGrayLine = Color(210, 214, 220)
                val textDark = Color(20, 24, 30)

                val widths = floatArrayOf(1.35f, 1.35f) + FloatArray(12) { if (it % 2 == 0) 1.0f else 0.95f }
                val rowCountTotal = days.size * (classesOrder.size + 1)
                val availableHeight = 710f
                val headerRowHeight = 20f
                val totalHeaderHeight = days.size * headerRowHeight
                val dataRowHeight = ((availableHeight - totalHeaderHeight) / (days.size * maxOf(1, classesOrder.size)))
                    .coerceIn(18f, 34f)
                val dataFontSize = if (classesOrder.size >= 10) 8.5f else if (classesOrder.size >= 7) 9.5f else 10.5f

                fun coloredHeaderCell(
                    text: String,
                    bg: Color,
                    size: Float = 9.5f,
                    leftW: Float = 0.5f,
                    rightW: Float = 0.5f,
                    leftColor: Color = whiteBorder,
                    rightColor: Color = whiteBorder
                ) = PdfPCell(Phrase(text, font(size, true).apply { color = Color.WHITE })).apply {
                    runDirection = RTL
                    horizontalAlignment = Element.ALIGN_CENTER
                    verticalAlignment = Element.ALIGN_MIDDLE
                    isUseAscender = true
                    isUseDescender = true
                    backgroundColor = bg
                    minimumHeight = headerRowHeight
                    setPadding(2f)
                    border = Rectangle.LEFT or Rectangle.RIGHT or Rectangle.TOP or Rectangle.BOTTOM
                    borderColorLeft = leftColor
                    borderColorRight = rightColor
                    borderColorTop = whiteBorder
                    borderColorBottom = whiteBorder
                    borderWidthLeft = leftW
                    borderWidthRight = rightW
                    borderWidthTop = 0.5f
                    borderWidthBottom = 0.8f
                }

                fun dataCell(
                    text: String,
                    bg: Color,
                    bold: Boolean,
                    leftBorderW: Float,
                    leftBorderColor: Color,
                    rightBorderW: Float = 0f,
                    rightBorderColor: Color = innerGrayLine,
                    bottomBorderW: Float = 0.4f,
                    bottomBorderColor: Color = innerGrayLine
                ) = PdfPCell(Phrase(text, font(dataFontSize, bold).apply { color = textDark })).apply {
                    runDirection = RTL
                    horizontalAlignment = Element.ALIGN_CENTER
                    verticalAlignment = Element.ALIGN_MIDDLE
                    isUseAscender = true
                    isUseDescender = true
                    backgroundColor = bg
                    minimumHeight = dataRowHeight
                    setPadding(2f)
                    border = Rectangle.LEFT or Rectangle.BOTTOM or (if (rightBorderW > 0f) Rectangle.RIGHT else 0)
                    borderColorLeft = leftBorderColor
                    borderWidthLeft = leftBorderW
                    borderColorRight = rightBorderColor
                    borderWidthRight = rightBorderW
                    borderColorBottom = bottomBorderColor
                    borderWidthBottom = bottomBorderW
                }

                days.forEachIndexed { dayIdx, day ->
                    val dayTable = table(*widths)
                    if (dayIdx > 0) dayTable.setSpacingBefore(3f)

                    val dayEntries = entries.filter { it.day == day && (it.subjectName.isNotBlank() || it.teacherName.isNotBlank()) }
                    val dayTotalCount = dayEntries.size
                    val consecutiveCount = countConsecutiveSlots(dayEntries)

                    dayTable.addCell(coloredHeaderCell("اليوم", blueDayBg, 9.5f, leftW = 1.5f, rightW = 0.5f, leftColor = coralBarBg))
                    dayTable.addCell(coloredHeaderCell("الصف / الشعبة", coralBarBg, 8.5f, leftW = 2.0f, rightW = 0.5f, leftColor = coralBarBg))
                    (1..6).forEach { p ->
                        dayTable.addCell(coloredHeaderCell("$p", coralBarBg, 10.5f, leftW = 0.3f, rightW = 0.3f, leftColor = coralBarBg, rightColor = coralBarBg))
                        dayTable.addCell(coloredHeaderCell("المادة / المدرس", coralBarBg, 7.5f, leftW = 2.2f, rightW = 0f, leftColor = whiteBorder))
                    }

                    val dayLabel = "$day\n\nحصص اليوم\n${"%02d".format(dayTotalCount)}\n\nحصص متتالية\n${"%02d".format(consecutiveCount)}"
                    dayTable.addCell(
                        PdfPCell(Phrase(dayLabel, font(10f, true).apply { color = Color.WHITE })).apply {
                            runDirection = RTL
                            horizontalAlignment = Element.ALIGN_CENTER
                            verticalAlignment = Element.ALIGN_MIDDLE
                            isUseAscender = true
                            isUseDescender = true
                            setLeading(0f, 1.35f)
                            backgroundColor = blueDayBg
                            rowspan = classesOrder.size
                            setPadding(4f)
                            border = Rectangle.LEFT or Rectangle.BOTTOM
                            borderColorLeft = coralBarBg
                            borderWidthLeft = 2.0f
                            borderColorBottom = whiteBorder
                            borderWidthBottom = 1.2f
                        }
                    )

                    classesOrder.forEachIndexed { idx, gradeLabel ->
                        val bg = if (idx % 2 == 0) stripeWhite else stripeGray
                        val isLast = idx == classesOrder.lastIndex
                        val bWidth = if (isLast) 1.0f else 0.4f
                        val bColor = if (isLast) coralBarBg else innerGrayLine

                        dayTable.addCell(
                            dataCell(
                                text = gradeLabel,
                                bg = bg,
                                bold = true,
                                leftBorderW = 2.2f,
                                leftBorderColor = coralBarBg,
                                bottomBorderW = bWidth,
                                bottomBorderColor = bColor
                            )
                        )

                        (1..6).forEach { p ->
                            val slot = lookup[Triple(day, gradeLabel, p)]
                            val subj = slot?.subjectName.orEmpty().ifBlank { "—" }
                            val teacher = slot?.teacherName.orEmpty().ifBlank { "—" }

                            dayTable.addCell(
                                dataCell(
                                    text = subj,
                                    bg = bg,
                                    bold = true,
                                    leftBorderW = 0.5f,
                                    leftBorderColor = innerGrayLine,
                                    bottomBorderW = bWidth,
                                    bottomBorderColor = bColor
                                )
                            )
                            dayTable.addCell(
                                dataCell(
                                    text = teacher,
                                    bg = bg,
                                    bold = false,
                                    leftBorderW = 2.2f,
                                    leftBorderColor = coralBarBg,
                                    bottomBorderW = bWidth,
                                    bottomBorderColor = bColor
                                )
                            )
                        }
                    }
                    document.add(dayTable)
                }

                val footer = table(1f, 1.5f, 1f)
                footer.addCell(cell("مدير المدرسة: ........................", 9.5f, bold = true, align = START).apply { setPadding(6f) })
                footer.addCell(cell("ملاحظة: يعتمد هذا الجدول لكافة الصفوف والشعب خلال العام الدراسي ${header.schoolYear}", 8.5f, false, CENTER).apply { setPadding(6f) })
                footer.addCell(cell("مسؤول الجدول: ........................", 9.5f, bold = true, align = END).apply { setPadding(6f) })
                footer.setSpacingBefore(6f)
                document.add(footer)
            } finally {
                document.close()
            }
        }
        return target
    }

    fun exportStudentReportCard(
        studentName: String,
        studentNumber: String,
        grade: String,
        className: String,
        subjectScores: List<Pair<String, Double>>,
        target: Path,
        header: ReportHeader = ReportHeader()
    ): Path = render(target, PageSize.A4, header.schoolName) { document ->
        letterhead(document, header, "بطاقة النتائج والدرجات الفصلية (الشهادة الرسمية)")

        val info = table(2f, 2f)
        info.addCell(cell("اسم الطالب: $studentName", 11f, true, START))
        info.addCell(cell("الرقم المدرسي: $studentNumber", 11f, true, START))
        info.addCell(cell("الصف: $grade", 11f, true, START))
        info.addCell(cell("الشعبة: $className", 11f, true, START))
        info.setSpacingAfter(14f)
        document.add(info)

        val totalScore = subjectScores.sumOf { it.second }
        val avgScore = if (subjectScores.isNotEmpty()) totalScore / subjectScores.size else 0.0

        val rows = subjectScores.map { (subject, score) ->
            val status = if (score >= 50.0) "ناجح" else "راسب"
            listOf(subject, "%.1f".format(score), "100", status)
        }

        document.add(
            dataTable(
                listOf("المادة الدراسية", "الدرجة المستحقة", "الدرجة القصوى", "النتيجة"),
                rows,
                size = 11f
            )
        )

        val summary = table(1f)
        summary.addCell(cell("المجموع الكلي: %.1f | المعدل العام: %.1f%% | النتيجة العامة: %s".format(
            totalScore, avgScore, if (avgScore >= 50.0) "ناجح" else "راسب"
        ), 12f, bold = true, fill = headFill, boxed = true))
        summary.setSpacingBefore(12f)
        document.add(summary)

        signatures(document, "مرشد الصف", "مدير المدرسة")
    }

    fun exportExamPaper(data: ExamPaperData, target: Path): Path =
        render(target, PageSize.A4, data.schoolName) { document ->
            val top = table(1.3f, 0.8f, 1.3f)
            val rightInfo = buildString {
                append(data.schoolName)
                append("\nالصف: ").append(data.grade)
                append("\nالمادة: ").append(data.subjectName)
                append("\nاسم الطالب: .................................")
            }
            top.addCell(cell(rightInfo, 11f, bold = true, align = START).apply { setLeading(0f, 1.45f) })

            val logoBytes = resource("/images/school-logo.png")
            if (logoBytes != null) {
                val logo = Image.getInstance(logoBytes).apply {
                    scaleToFit(56f, 56f)
                    setAlignment(Element.ALIGN_CENTER)
                }
                top.addCell(PdfPCell().apply {
                    border = Rectangle.NO_BORDER
                    horizontalAlignment = Element.ALIGN_CENTER
                    verticalAlignment = Element.ALIGN_MIDDLE
                    addElement(logo)
                })
            } else {
                top.addCell(cell(""))
            }

            val leftInfo = "${data.ministry}\n${data.examTitle}\n${data.duration}"
            top.addCell(cell(leftInfo, 11f, bold = true, align = END).apply { setLeading(0f, 1.45f) })
            document.add(top)

            if (data.note.isNotBlank()) {
                val noteTable = table(1f)
                noteTable.addCell(cell(data.note, 11f, bold = true, align = CENTER).apply {
                    setPaddingTop(8f)
                    setPaddingBottom(6f)
                })
                document.add(noteTable)
            }

            val divider = table(1f)
            divider.addCell(cell("", size = 1f).apply {
                border = Rectangle.BOTTOM
                borderWidthBottom = 1.2f
                borderColor = Color.DARK_GRAY
                setPadding(2f)
            })
            divider.setSpacingAfter(10f)
            document.add(divider)

            val questions = data.detailedQuestions.ifEmpty { data.questions.map { ExamQuestion(it) } }
            val letters = listOf("أ", "ب", "ج", "د", "هـ", "و", "ز", "ح")
            questions.forEachIndexed { index, question ->
                val block = table(1f)
                val rawLines = question.text.lines().map { it.trim() }.filter { it.isNotEmpty() }
                val mainText = rawLines.firstOrNull() ?: question.text.trim()
                val marksSuffix = question.marks?.let { m ->
                    val unit = if (m in 3..10) "درجات" else "درجة"
                    " ($m $unit)"
                } ?: ""

                block.addCell(
                    cell("س${index + 1}: $mainText$marksSuffix", 12f, bold = true, align = START).apply {
                        setPaddingTop(4f)
                        setPaddingBottom(3f)
                    }
                )

                rawLines.drop(1).forEach { subLine ->
                    block.addCell(
                        cell(subLine, 11f, bold = false, align = START).apply {
                            paddingRight = 28f
                            setPaddingTop(2f)
                            setPaddingBottom(2f)
                        }
                    )
                }

                question.branches.forEachIndexed { i, branch ->
                    val label = letters.getOrElse(i) { "${i + 1}" }
                    block.addCell(
                        cell("($label) $branch", 11f, bold = false, align = START).apply {
                            paddingRight = 28f
                            setPaddingTop(2f)
                            setPaddingBottom(2f)
                        }
                    )
                }

                repeat(question.answerLines) {
                    block.addCell(cell("").apply {
                        minimumHeight = 22f
                        border = Rectangle.BOTTOM
                        borderColor = Color.LIGHT_GRAY
                    })
                }

                block.setSpacingBefore(6f)
                block.setKeepTogether(true)
                document.add(block)
            }

            val footer = table(1f, 1.3f, 1f)
            footer.addCell(cell("مدرس المادة\n${data.teacherName}", 10f, bold = true, align = START))
            footer.addCell(cell("— مع تمنياتي لكم بالنجاح والتوفيق —", 10f, bold = false, align = CENTER))
            footer.addCell(cell("توقيع وختم إدارة المدرسة\n......................", 10f, bold = true, align = END))
            footer.setSpacingBefore(28f)
            footer.setKeepTogether(true)
            document.add(footer)
        }

    fun exportReceipt(
        receipt: ReceiptData,
        target: Path,
        header: ReportHeader = ReportHeader()
    ): Path = render(target, PageSize.A5, header.schoolName) { document ->
        val headerTable = table(1f, 1f).apply {
            widthPercentage = 100f
        }
        headerTable.addCell(cell("${header.ministry}\n${header.schoolName}", 11f, bold = true, align = START))
        headerTable.addCell(cell("إيصال قبض مالية\nرقم الوصل: ${receipt.receiptNumber.ifBlank { "................" }}\nالتاريخ: ${receipt.date.ifBlank { "............/..../...." }}", 11f, bold = true, align = END))
        headerTable.setSpacingBefore(10f)
        document.add(headerTable)

        val divider = table(1f)
        divider.addCell(cell("").apply {
            minimumHeight = 4f
            border = Rectangle.BOTTOM
            borderColor = Color.BLACK
        })
        divider.setSpacingBefore(8f)
        document.add(divider)

        val details = table(1.2f, 3f).apply {
            widthPercentage = 100f
        }

        fun addRow(label: String, value: String) {
            details.addCell(cell(label, 11f, bold = true, align = START))
            details.addCell(cell(value.ifBlank { "............................................................" }, 11f, align = START))
        }

        addRow("اسم الطالب / المستفيد:", receipt.studentName)
        val amountStr = if (receipt.amount > 0.0) "${"%,.0f".format(receipt.amount)} دينار عراقي" else "............................................ دينار عراقي"
        addRow("المبلغ الواصل:", amountStr)
        addRow("البيان / الوصف:", receipt.note)
        addRow("الموظف المُستلم:", receipt.recordedBy)

        details.setSpacingBefore(10f)
        document.add(details)

        val sigTable = table(1f, 1f).apply {
            widthPercentage = 100f
        }
        sigTable.addCell(cell("توقيع المحاسب / المُستلم\n\n..................................", 10f, bold = true, align = START))
        sigTable.addCell(cell("توقيع المدير / الختم\n\n..................................", 10f, bold = true, align = END))
        sigTable.setSpacingBefore(35f)
        sigTable.setKeepTogether(true)
        document.add(sigTable)
    }

    private fun generateQrImage(text: String): Image {
        return try {
            val qrWriter = QRCodeWriter()
            val matrix = qrWriter.encode(text, BarcodeFormat.QR_CODE, 120, 120)
            val out = ByteArrayOutputStream()
            MatrixToImageWriter.writeToStream(matrix, "PNG", out)
            Image.getInstance(out.toByteArray())
        } catch (e: Exception) {
            Image.getInstance(ByteArray(0))
        }
    }

    fun generateDualReceiptPdf(receipt: SchoolReceipt, target: Path): Path {
        val document = Document(PageSize.A4, 25f, 25f, 20f, 20f)
        PdfWriter.getInstance(document, FileOutputStream(target.toFile()))
        document.open()

        document.add(buildSingleReceiptBlock(receipt, "نسخة ولي الأمر"))

        val separator = Paragraph("-------------------------------------------------- قص من هنا --------------------------------------------------", font(8f)).apply {
            alignment = Element.ALIGN_CENTER
            spacingBefore = 10f
            spacingAfter = 10f
        }
        document.add(separator)

        document.add(buildSingleReceiptBlock(receipt, "نسخة الإدارة / المحاسبة"))
        document.close()
        return target
    }

    private fun buildSingleReceiptBlock(r: SchoolReceipt, copyLabel: String): PdfPTable {
        val outerTable = PdfPTable(1).apply {
            widthPercentage = 100f
            runDirection = PdfWriter.RUN_DIRECTION_RTL
        }

        val containerCell = PdfPCell().apply {
            borderColor = Color(26, 54, 93)
            borderWidth = 1.5f
            setPadding(10f)
        }

        val font = font(10f, false)
        val boldFont = font(10f, true)
        val titleFont = font(14f, true)
        val smallFont = font(8f, false)
        val redBoldFont = Font(boldFile ?: regular, 11f, Font.BOLD, Color(197, 48, 48))

        val numFormat = DecimalFormat("#,###")

        val headerTable = PdfPTable(3).apply {
            widthPercentage = 100f
            setWidths(floatArrayOf(50f, 35f, 15f))
            runDirection = PdfWriter.RUN_DIRECTION_RTL
        }

        val schoolInfoCell = PdfPCell().apply {
            border = Rectangle.NO_BORDER
            addElement(Paragraph(r.schoolName, titleFont))
            addElement(Paragraph(r.licenseInfo, smallFont))
            addElement(Paragraph(r.addressAndPhone, smallFont))
        }

        val receiptMetaCell = PdfPCell().apply {
            border = Rectangle.NO_BORDER
            addElement(Paragraph("وصل قبض قسط مدرسي", boldFont))
            addElement(Paragraph("رقم الوصل: #${r.receiptNumber}", redBoldFont))
            addElement(Paragraph("التاريخ: ${r.date}", font))
            addElement(Paragraph("($copyLabel)", smallFont))
        }

        val qrCell = PdfPCell(generateQrImage("ID:${r.receiptNumber}|STD:${r.studentCode}|AMT:${r.amountPaid}"), true).apply {
            border = Rectangle.NO_BORDER
            fixedHeight = 50f
            horizontalAlignment = Element.ALIGN_LEFT
        }

        headerTable.addCell(schoolInfoCell)
        headerTable.addCell(receiptMetaCell)
        headerTable.addCell(qrCell)
        containerCell.addElement(headerTable)

        val detailsTable = PdfPTable(2).apply {
            widthPercentage = 100f
            setWidths(floatArrayOf(22f, 78f))
            setSpacingBefore(8f)
            runDirection = PdfWriter.RUN_DIRECTION_RTL
        }

        fun addDetailRow(label: String, value: String, valueFont: Font = font) {
            detailsTable.addCell(PdfPCell(Phrase(label, boldFont)).apply {
                border = Rectangle.BOTTOM
                borderColor = Color.LIGHT_GRAY
                setPadding(4f)
            })
            detailsTable.addCell(PdfPCell(Phrase(value, valueFont)).apply {
                border = Rectangle.BOTTOM
                borderColor = Color.LIGHT_GRAY
                setPadding(4f)
            })
        }

        val studentDisplay = if (r.studentName.isBlank()) "............................................................" else "${r.studentName}   (الكود: ${r.studentCode})"
        addDetailRow("اسم الطالب:", studentDisplay)

        val gradeDisplay = if (r.gradeAndSection.isBlank()) "............................................................" else "${r.gradeAndSection}   |   العام الدراسي: ${r.academicYear}"
        addDetailRow("الصف والشعبة:", gradeDisplay)

        addDetailRow("استلمنا من السيد:", r.guardianName.ifBlank { "............................................................" })

        val amountDisplay = if (r.amountPaid > 0L) {
            "${numFormat.format(r.amountPaid)} دينار عراقي  (${IraqiDinarTafqeet.convert(r.amountPaid)})"
        } else {
            ".................................................................................................."
        }
        addDetailRow("مبلغاً وقدره:", amountDisplay)

        val paymentInfo = if (r.paymentCategory.isNotBlank() || r.paymentMethod.isNotBlank()) {
            "${r.paymentCategory}   —   طريقة الدفع: ${r.paymentMethod}"
        } else {
            ".................................................................................................."
        }
        addDetailRow("وذلك عن:", paymentInfo)

        containerCell.addElement(detailsTable)

        val summaryTable = PdfPTable(4).apply {
            widthPercentage = 100f
            setSpacingBefore(8f)
            runDirection = PdfWriter.RUN_DIRECTION_RTL
        }

        val headers = listOf("القسط الكلي الصافي", "المدفوع سابقاً", "المدفوع حالياً", "المتبقي بذمة الطالب")
        headers.forEach { title ->
            summaryTable.addCell(PdfPCell(Phrase(title, boldFont)).apply {
                backgroundColor = Color(237, 242, 247)
                horizontalAlignment = Element.ALIGN_CENTER
                setPadding(4f)
            })
        }

        val values = listOf(
            "${numFormat.format(r.totalAnnualFee)} د.ع",
            "${numFormat.format(r.previousPaid)} د.ع",
            "${numFormat.format(r.amountPaid)} د.ع",
            "${numFormat.format(r.remainingBalance)} د.ع"
        )
        values.forEachIndexed { index, value ->
            summaryTable.addCell(PdfPCell(Phrase(value, if (index == 3) redBoldFont else boldFont)).apply {
                horizontalAlignment = Element.ALIGN_CENTER
                setPadding(4f)
            })
        }
        containerCell.addElement(summaryTable)

        val footerTable = PdfPTable(3).apply {
            widthPercentage = 100f
            setSpacingBefore(10f)
            runDirection = PdfWriter.RUN_DIRECTION_RTL
        }

        footerTable.addCell(PdfPCell(Phrase("توقيع المحاسب (${r.cashierName}): ................", smallFont)).apply { border = Rectangle.NO_BORDER })
        footerTable.addCell(PdfPCell(Phrase("توقيع ولي الأمر: ................", smallFont)).apply { border = Rectangle.NO_BORDER })
        footerTable.addCell(PdfPCell(Phrase("ختم إدارة المدرسة:", boldFont)).apply { border = Rectangle.NO_BORDER })

        containerCell.addElement(footerTable)
        outerTable.addCell(containerCell)
        return outerTable
    }
}

data class SchoolReceipt(
    val schoolName: String,
    val licenseInfo: String,
    val addressAndPhone: String,
    val academicYear: String,
    val receiptNumber: String,
    val date: String,
    val studentName: String,
    val studentCode: String,
    val gradeAndSection: String,
    val guardianName: String,
    val amountPaid: Long,
    val paymentCategory: String,
    val paymentMethod: String,
    val totalAnnualFee: Long,
    val previousPaid: Long,
    val cashierName: String
) {
    val remainingBalance: Long
        get() = totalAnnualFee - (previousPaid + amountPaid)
}

object IraqiDinarTafqeet {
    private val ones = arrayOf("", "واحد", "اثنان", "ثلاثة", "أربعة", "خمسة", "ستة", "سبعة", "ثمانية", "تسعة")
    private val teens = arrayOf("عشرة", "أحد عشر", "اثنا عشر", "ثلاثة عشر", "أربعة عشر", "خمسة عشر", "ستة عشر", "سبعة عشر", "ثمانية عشر", "تسعة عشر")
    private val tens = arrayOf("", "", "عشرون", "ثلاثون", "أربعون", "خمسون", "ستون", "سبعون", "ثمانون", "تسعون")
    private val hundreds = arrayOf("", "مائة", "مائتان", "ثلاثمائة", "أربعمائة", "خمسمائة", "ستمائة", "سبعمائة", "ثمانمائة", "تسعمائة")

    fun convert(amount: Long): String {
        if (amount == 0L) return "صفر دينار عراقي"
        return "فقط ${convertNumber(amount)} دينار عراقي لا غير"
    }

    private fun convertNumber(n: Long): String {
        if (n < 10) return ones[n.toInt()]
        if (n < 20) return teens[(n - 10).toInt()]
        if (n < 100) {
            val rem = (n % 10).toInt()
            return if (rem == 0) tens[(n / 10).toInt()] else "${ones[rem]} و${tens[(n / 10).toInt()]}"
        }
        if (n < 1000) {
            val rem = n % 100
            return if (rem == 0L) hundreds[(n / 100).toInt()] else "${hundreds[(n / 100).toInt()]} و${convertNumber(rem)}"
        }
        if (n < 1_000_000) {
            val thousands = n / 1000
            val rem = n % 1000
            val thousandWord = when (thousands) {
                1L -> "ألف"
                2L -> "ألفان"
                in 3..10 -> "${convertNumber(thousands)} آلاف"
                else -> "${convertNumber(thousands)} ألف"
            }
            return if (rem == 0L) thousandWord else "$thousandWord و${convertNumber(rem)}"
        }
        if (n < 1_000_000_000) {
            val millions = n / 1_000_000
            val rem = n % 1_000_000
            val millionWord = when (millions) {
                1L -> "مليون"
                2L -> "مليونان"
                in 3..10 -> "${convertNumber(millions)} ملايين"
                else -> "${convertNumber(millions)} مليون"
            }
            return if (rem == 0L) millionWord else "$millionWord و${convertNumber(rem)}"
        }
        return n.toString()
    }
}

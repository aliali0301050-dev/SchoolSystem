package com.schoolsystem.app.core.reports

import org.apache.poi.xssf.usermodel.XSSFWorkbook
import java.nio.file.Files
import java.nio.file.Path

object ExcelExporter {
    fun export(name: String, headers: List<String>, rows: List<List<Any?>>, target: Path): Path {
        require(headers.isNotEmpty()) { "يجب توفير عناوين للأعمدة" }
        Files.createDirectories(target.toAbsolutePath().parent)
        XSSFWorkbook().use { workbook ->
            val sheet = workbook.createSheet(name.take(31))
            val header = sheet.createRow(0)
            headers.forEachIndexed { index, value -> header.createCell(index).setCellValue(value) }
            rows.forEachIndexed { rowIndex, values ->
                val row = sheet.createRow(rowIndex + 1)
                values.forEachIndexed { column, value ->
                    val cell = row.createCell(column)
                    when (value) {
                        null -> cell.setBlank()
                        is Number -> cell.setCellValue(value.toDouble())
                        is Boolean -> cell.setCellValue(value)
                        else -> cell.setCellValue(value.toString())
                    }
                }
            }
            headers.indices.forEach(sheet::autoSizeColumn)
            Files.newOutputStream(target).use(workbook::write)
        }
        return target
    }

    fun exportCsv(headers: List<String>, rows: List<List<Any?>>, target: Path): Path {
        require(headers.isNotEmpty()) { "يجب توفير عناوين للأعمدة" }
        Files.createDirectories(target.toAbsolutePath().parent)
        val lines = sequenceOf(headers) + rows.asSequence().map { row -> row.map { it?.toString().orEmpty() } }
        Files.newBufferedWriter(target, Charsets.UTF_8).use { writer ->
            writer.write('\uFEFF'.code)
            lines.forEach { values ->
                writer.appendLine(values.joinToString(",") { value ->
                    "\"${value.replace("\"", "\"\"")}\""
                })
            }
        }
        return target
    }
}

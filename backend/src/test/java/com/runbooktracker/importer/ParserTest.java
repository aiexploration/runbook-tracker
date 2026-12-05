package com.runbooktracker.importer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.runbooktracker.common.InvalidRequestException;
import com.runbooktracker.importer.parse.CsvRunbookParser;
import com.runbooktracker.importer.parse.ExcelRunbookParser;
import com.runbooktracker.importer.parse.ParserRegistry;
import com.runbooktracker.importer.parse.RawRow;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

class ParserTest {

  private final CsvRunbookParser csv = new CsvRunbookParser();
  private final ExcelRunbookParser excel = new ExcelRunbookParser();
  private final ParserRegistry registry = new ParserRegistry(List.of(csv, excel));

  @Test
  void csvHandlesBomQuotesAndBlankRows() throws Exception {
    String text = "\uFEFFStep ID,Title\nS-001,\"Stop writes, then sync\"\n,\n\nS-002,DNS\n";

    List<RawRow> rows = csv.parse(new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8)));

    assertThat(rows).hasSize(2);
    assertThat(rows.get(0).values()).containsEntry("Step ID", "S-001");
    assertThat(rows.get(0).values()).containsEntry("Title", "Stop writes, then sync");
    assertThat(rows.get(0).rowNumber()).isEqualTo(2);
    // Two blank lines are skipped but still counted, so the row number matches the file.
    assertThat(rows.get(1).rowNumber()).isEqualTo(5);
  }

  @Test
  void excelWritesDateCellsAsLocalDateTimeText() throws Exception {
    byte[] file;
    try (XSSFWorkbook wb = new XSSFWorkbook();
        ByteArrayOutputStream out = new ByteArrayOutputStream()) {
      Sheet sheet = wb.createSheet();
      Row header = sheet.createRow(0);
      header.createCell(0).setCellValue("Step ID");
      header.createCell(1).setCellValue("Planned start");
      Row row = sheet.createRow(1);
      row.createCell(0).setCellValue("S-001");
      Cell when = row.createCell(1);
      CellStyle dateStyle = wb.createCellStyle();
      dateStyle.setDataFormat(
          wb.getCreationHelper().createDataFormat().getFormat("yyyy-mm-dd hh:mm"));
      when.setCellStyle(dateStyle);
      when.setCellValue(LocalDateTime.of(2026, 12, 4, 9, 30));
      sheet.createRow(2);
      Row later = sheet.createRow(3);
      later.createCell(0).setCellValue("S-002");
      later.createCell(1).setCellFormula("DATE(2026,12,4)+TIME(10,0,0)");
      later.getCell(1).setCellStyle(dateStyle);
      wb.write(out);
      file = out.toByteArray();
    }

    List<RawRow> rows = excel.parse(new ByteArrayInputStream(file));

    assertThat(rows).hasSize(2);
    assertThat(rows.get(0).values()).containsEntry("Planned start", "2026-12-04 09:30");
    assertThat(rows.get(0).rowNumber()).isEqualTo(2);
    assertThat(rows.get(1).rowNumber()).isEqualTo(4);
    assertThat(rows.get(1).values()).containsEntry("Step ID", "S-002");
  }

  @Test
  void registryPicksParserByExtension() {
    assertThat(registry.forFile("plan.CSV")).isSameAs(csv);
    assertThat(registry.forFile("plan.xlsx")).isSameAs(excel);
  }

  @Test
  void registryRejectsUnsupportedTypes() {
    assertThatThrownBy(() -> registry.forFile("plan.pdf"))
        .isInstanceOf(InvalidRequestException.class);
  }
}

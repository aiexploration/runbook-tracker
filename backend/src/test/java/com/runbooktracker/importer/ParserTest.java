package com.runbooktracker.importer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.runbooktracker.common.InvalidRequestException;
import com.runbooktracker.importer.parse.CsvRunbookParser;
import com.runbooktracker.importer.parse.ExcelRunbookParser;
import com.runbooktracker.importer.parse.ParserRegistry;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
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
    String text = "﻿Step ID,Title\nS-001,\"Stop writes, then sync\"\n,\nS-002,DNS\n";

    List<Map<String, String>> rows =
        csv.parse(new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8)));

    assertThat(rows).hasSize(2);
    assertThat(rows.get(0)).containsEntry("Step ID", "S-001");
    assertThat(rows.get(0)).containsEntry("Title", "Stop writes, then sync");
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
      wb.write(out);
      file = out.toByteArray();
    }

    List<Map<String, String>> rows = excel.parse(new ByteArrayInputStream(file));

    assertThat(rows).hasSize(1);
    assertThat(rows.get(0)).containsEntry("Planned start", "2026-12-04 09:30");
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

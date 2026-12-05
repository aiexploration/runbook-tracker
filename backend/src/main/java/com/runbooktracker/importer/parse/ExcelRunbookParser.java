package com.runbooktracker.importer.parse;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.stereotype.Component;

/**
 * Parses the first sheet of an Excel workbook (.xlsx or .xls). Date cells are written out as {@code
 * yyyy-MM-dd HH:mm} so they go through the same time parsing as CSV text.
 */
@Component
public class ExcelRunbookParser implements RunbookFileParser {

  private static final DateTimeFormatter DATE_TIME =
      DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

  private final DataFormatter formatter = new DataFormatter(Locale.ROOT);

  @Override
  public boolean supports(String fileName) {
    String name = fileName.toLowerCase(Locale.ROOT);
    return name.endsWith(".xlsx") || name.endsWith(".xls");
  }

  @Override
  public List<Map<String, String>> parse(InputStream in) throws IOException {
    try (Workbook workbook = WorkbookFactory.create(in)) {
      Sheet sheet = workbook.getSheetAt(0);
      Row headerRow = sheet.getRow(sheet.getFirstRowNum());
      if (headerRow == null) {
        return List.of();
      }
      List<String> headers = new ArrayList<>();
      headerRow.forEach(cell -> headers.add(text(cell).strip()));

      List<Map<String, String>> rows = new ArrayList<>();
      for (int r = sheet.getFirstRowNum() + 1; r <= sheet.getLastRowNum(); r++) {
        Row row = sheet.getRow(r);
        if (row == null) {
          continue;
        }
        Map<String, String> values = new LinkedHashMap<>();
        for (int c = 0; c < headers.size(); c++) {
          Cell cell = row.getCell(c, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
          values.put(headers.get(c), cell == null ? "" : text(cell).strip());
        }
        if (values.values().stream().anyMatch(v -> !v.isBlank())) {
          rows.add(values);
        }
      }
      return rows;
    }
  }

  private String text(Cell cell) {
    if (cell.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell)) {
      LocalDateTime value = cell.getLocalDateTimeCellValue();
      return value.format(DATE_TIME);
    }
    return formatter.formatCellValue(cell);
  }
}

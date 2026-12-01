package com.iams.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.iams.web.crud.Column;
import java.io.ByteArrayInputStream;
import java.util.List;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

class ExcelExportServiceTest {

    @Test
    void writesHeaderRowsAndNeutralisesFormulas() throws Exception {
        record Row(String name, Integer n) {}
        List<Column<Row>> cols = List.of(Column.<Row>of("Name", Row::name), Column.<Row>of("N", Row::n));
        byte[] bytes = new ExcelExportService().write("Test", cols,
                List.of(new Row("=SUM(A1)", 3), new Row("a & b < c", null)));
        try (XSSFWorkbook wb = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            var sheet = wb.getSheetAt(0);
            assertThat(sheet.getRow(0).getCell(0).getStringCellValue()).isEqualTo("Name");
            assertThat(sheet.getRow(1).getCell(0).getStringCellValue()).isEqualTo("'=SUM(A1)");
            assertThat(sheet.getRow(1).getCell(1).getNumericCellValue()).isEqualTo(3.0);
            assertThat(sheet.getRow(2).getCell(0).getStringCellValue()).isEqualTo("a & b < c");
        }
    }
}

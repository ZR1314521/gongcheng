package cn.edu.cjlu.inkflow.common;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

@Service
public class ExcelService {
    public byte[] export(String title, String[] headers, List<List<Object>> rows) {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet(title);
            Row head = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) head.createCell(i).setCellValue(headers[i]);
            for (int r = 0; r < rows.size(); r++) {
                Row row = sheet.createRow(r + 1);
                for (int c = 0; c < headers.length; c++) {
                    Object value = rows.get(r).get(c);
                    row.createCell(c).setCellValue(value == null ? "" : String.valueOf(value));
                }
            }
            for (int i = 0; i < headers.length; i++) sheet.setColumnWidth(i, 24 * 256);
            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) { throw new BizException("导出失败"); }
    }
}

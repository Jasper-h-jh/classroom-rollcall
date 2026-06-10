package com.rollcall.util;

import com.rollcall.model.Student;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;

import java.io.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Excel 导入导出工具类
 * 支持 .xlsx (XSSF) 和 .xls (HSSF) 格式
 *
 * @version 1.0
 */
public class ExcelUtil {

    /**
     * 从 Excel 文件导入学生名单（委托到流式导入）
     *
     * @param filePath Excel 文件路径
     * @return 学生列表
     */
    public static List<Student> importStudents(String filePath) throws IOException {
        try (FileInputStream fis = new FileInputStream(filePath)) {
            String fileName = new File(filePath).getName();
            return importStudents(fis, fileName).students;
        }
    }

    /**
     * 导入结果封装
     */
    public static class ImportResult {
        public List<Student> students;
        public int skippedCount;
        public List<String> skippedNos = new ArrayList<>();
        public String message;
        /** 表头错误（如找不到学号列），非空表示导入失败 */
        public String headerError;
    }

    /**
     * 从 InputStream 导入（适用于 Web 上传）
     *
     * 表头语义匹配：自动识别各列含义，不依赖固定列顺序。
     * 校验规则：学号必须恰好12位数字，否则跳过。
     */
    public static ImportResult importStudents(InputStream is, String fileName) throws IOException {
        List<Student> students = new ArrayList<>();
        List<String> skippedNos = new ArrayList<>();
        Workbook workbook;
        if (fileName.endsWith(".xlsx")) {
            workbook = new XSSFWorkbook(is);
        } else if (fileName.endsWith(".xls")) {
            workbook = new HSSFWorkbook(is);
        } else {
            throw new IOException("Unsupported file format: " + fileName);
        }

        Sheet sheet = workbook.getSheetAt(0);
        if (sheet.getLastRowNum() < 0) {
            workbook.close();
            ImportResult empty = new ImportResult();
            empty.students = students;
            empty.message = "Excel 文件为空";
            empty.headerError = "Excel 文件没有任何数据行";
            return empty;
        }

        // ====== 第一步：扫描表头行（第0行），建立列映射 ======
        Row headerRow = sheet.getRow(0);
        if (headerRow == null) {
            workbook.close();
            ImportResult err = new ImportResult();
            err.students = students;
            err.headerError = "未检测到表头行，请确保第1行为列名（如：学号、姓名）";
            return err;
        }

        int studentNoCol = -1;
        int nameCol = -1;
        int classNameCol = -1;

        for (int c = 0; c < headerRow.getLastCellNum(); c++) {
            String header = getCellString(headerRow.getCell(c)).toLowerCase();
            if (header.isEmpty()) continue;

            // 匹配学号列：学号 / 学生学号 / studentNo / student_no
            if (studentNoCol < 0 && (header.contains("学号") || header.contains("studentno") || header.contains("student_no"))) {
                studentNoCol = c;
            }
            // 匹配姓名列：姓名 / 学生姓名 / name
            else if (nameCol < 0 && (header.contains("姓名") || header.contains("名字") ||
                    header.equals("name") || header.contains("student name"))) {
                nameCol = c;
            }
            // 匹配班级列：班级 / 所在班级 / class
            else if (classNameCol < 0 && (header.contains("班级") || header.contains("class"))) {
                classNameCol = c;
            }
        }

        // 验证必须列是否存在
        if (studentNoCol < 0 || nameCol < 0) {
            workbook.close();
            ImportResult err = new ImportResult();
            err.students = students;
            StringBuilder missing = new StringBuilder();
            if (studentNoCol < 0) missing.append("「学号」");
            if (nameCol < 0) {
                if (missing.length() > 0) missing.append("、");
                missing.append("「姓名」");
            }
            err.headerError = "未找到列：" + missing.toString()
                    + "。请检查 Excel 表头是否包含这些列名（支持：学号/学生学号、姓名/学生姓名、班级）";
            return err;
        }

        // ====== 第二步：按映射读取数据行 ======
        for (int i = 1; i <= sheet.getLastRowNum(); i++) {
            Row row = sheet.getRow(i);
            if (row == null) continue;

            String studentNo = getCellString(row.getCell(studentNoCol));
            String name = getCellString(row.getCell(nameCol));
            String className = classNameCol >= 0 ? getCellString(row.getCell(classNameCol)) : "";

            if (studentNo.isEmpty() || name.isEmpty()) continue;

            // 校验学号：必须恰好12位
            if (studentNo.length() != 12) {
                skippedNos.add(studentNo + "(" + name + ")");
                continue;
            }

            students.add(new Student(studentNo, name, className));
        }
        workbook.close();

        // ====== 第三步：构建返回结果 ======
        ImportResult result = new ImportResult();
        result.students = students;
        result.skippedCount = skippedNos.size();
        result.skippedNos = skippedNos;
        if (skippedNos.isEmpty()) {
            result.message = "成功导入 " + students.size() + " 名学生";
        } else {
            result.message = "成功导入 " + students.size() + " 人，跳过 "
                    + skippedNos.size() + " 人（学号不为12位）";
        }
        return result;
    }

    /**
     * 导出学生名单到 Excel
     */
    public static void exportStudents(List<Student> students, OutputStream os) throws IOException {
        Workbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet("Student List");

        // 表头
        Row header = sheet.createRow(0);
        header.createCell(0).setCellValue("学号");
        header.createCell(1).setCellValue("姓名");
        header.createCell(2).setCellValue("班级");
        header.createCell(3).setCellValue("点名次数");
        header.createCell(4).setCellValue("回答次数");
        header.createCell(5).setCellValue("回答率");

        // 数据行
        int rowIdx = 1;
        for (Student s : students) {
            Row row = sheet.createRow(rowIdx++);
            row.createCell(0).setCellValue(s.getStudentNo());
            row.createCell(1).setCellValue(s.getName());
            row.createCell(2).setCellValue(s.getClassName());
            row.createCell(3).setCellValue(s.getTotalCalled());
            row.createCell(4).setCellValue(s.getTotalAnswered());
            row.createCell(5).setCellValue(String.format("%.1f%%", s.getAnswerRate() * 100));
        }

        // 自动调整列宽
        for (int i = 0; i < 6; i++) {
            sheet.autoSizeColumn(i);
        }

        workbook.write(os);
        workbook.close();
    }

    /**
     * 安全获取单元格字符串值（处理数字、空白等情况）
     */
    private static String getCellString(Cell cell) {
        if (cell == null) return "";
        switch (cell.getCellType()) {
            case STRING:
                return cell.getStringCellValue().trim();
            case NUMERIC:
                double val = cell.getNumericCellValue();
                if (val == Math.floor(val) && !Double.isInfinite(val)) {
                    return String.valueOf((long) val);
                }
                return String.valueOf(val);
            case BOOLEAN:
                return String.valueOf(cell.getBooleanCellValue());
            default:
                return "";
        }
    }
}

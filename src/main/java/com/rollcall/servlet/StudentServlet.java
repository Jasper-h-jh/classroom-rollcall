package com.rollcall.servlet;

import com.google.gson.Gson;
import com.rollcall.model.Student;
import com.rollcall.service.StudentService;
import com.rollcall.util.JsonUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 学生管理 REST API
 * GET    /api/students        -> 获取所有学生
 * GET    /api/students?id=1   -> 获取单个学生
 * POST   /api/students        -> 添加学生 (JSON body)
 * PUT    /api/students        -> 更新学生 (JSON body)
 * DELETE /api/students?id=1   -> 删除学生
 * POST   /api/students/import -> Excel 批量导入 (multipart/form-data)
 *
 * @version 1.0
 */
@WebServlet("/api/students/*")
@MultipartConfig(maxFileSize = 10 * 1024 * 1024)  // 10MB
public class StudentServlet extends HttpServlet {

    private final StudentService studentService = new StudentService();
    private final Gson gson = new Gson();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");

        String pathInfo = req.getPathInfo();
        String idParam = req.getParameter("id");

        if ("/import".equals(pathInfo)) {
            JsonUtil.sendError(resp, "GET not supported for import");
            return;
        }

        if (idParam != null) {
            // 获取单个学生
            Student s = studentService.getStudentById(Integer.parseInt(idParam), getUserId(req));
            if (s != null) {
                JsonUtil.sendSuccess(resp, s);
            } else {
                JsonUtil.sendError(resp, "Student not found");
            }
        } else {
            // 获取所有学生
            List<Student> students = studentService.getAllStudents(getUserId(req));
            JsonUtil.sendSuccess(resp, students);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");

        String pathInfo = req.getPathInfo();

        if ("/import".equals(pathInfo)) {
            // Excel 批量导入
            handleExcelImport(req, resp);
        } else {
            // 添加单个学生 (JSON)
            handleAddStudent(req, resp);
        }
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");

        BufferedReader reader = req.getReader();
        Student student = gson.fromJson(reader, Student.class);

        if (student.getId() <= 0) {
            JsonUtil.sendError(resp, "Invalid student ID for update");
            return;
        }

        int result = studentService.updateStudent(student);
        if (result > 0) {
            JsonUtil.sendSuccess(resp, "Updated successfully");
        } else {
            JsonUtil.sendError(resp, "Update failed");
        }
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");

        String pathInfo = req.getPathInfo();

        if ("/batch".equals(pathInfo)) {
            // 批量删除 (JSON body: {ids: [1,2,3]})
            handleBatchDelete(req, resp);
            return;
        }

        String idParam = req.getParameter("id");
        if (idParam == null) {
            JsonUtil.sendError(resp, "Missing id parameter");
            return;
        }

        int result = studentService.deleteStudent(Integer.parseInt(idParam), getUserId(req));
        if (result > 0) {
            JsonUtil.sendSuccess(resp, "Deleted successfully");
        } else {
            JsonUtil.sendError(resp, "Delete failed");
        }
    }

    /**
     * 处理 JSON 格式的添加学生请求
     */
    private void handleAddStudent(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {
        BufferedReader reader = req.getReader();
        Student student = gson.fromJson(reader, Student.class);

        int result = studentService.addStudent(student, getUserId(req));
        if (result > 0) {
            JsonUtil.sendSuccess(resp, "Added successfully");
        } else if (result == -2) {
            JsonUtil.sendError(resp, "学号已存在");
        } else {
            JsonUtil.sendError(resp, "Add failed - invalid data");
        }
    }

    /**
     * 处理 Excel 文件上传导入
     */
    private void handleExcelImport(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {
        try {
            Part filePart = req.getPart("file");
            if (filePart == null || filePart.getSize() == 0) {
                JsonUtil.sendError(resp, "No file uploaded");
                return;
            }

            String fileName = filePart.getSubmittedFileName();
            if (!fileName.endsWith(".xlsx") && !fileName.endsWith(".xls")) {
                JsonUtil.sendError(resp, "Only .xlsx or .xls files are supported");
                return;
            }

            java.util.Map<String, Object> result = studentService.importFromExcel(
                    filePart.getInputStream(), fileName, getUserId(req));

            int count = (int) result.get("count");
            if (count >= 0) {
                JsonUtil.sendSuccess(resp, result);
            } else {
                JsonUtil.sendError(resp, (String) result.get("message"));
            }
        } catch (ServletException e) {
            JsonUtil.sendError(resp, "File upload error: " + e.getMessage());
        }
    }

    /**
     * 处理批量删除请求
     */
    private void handleBatchDelete(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {
        try {
            BufferedReader reader = req.getReader();
            Map<String, Object> body = gson.fromJson(reader, Map.class);
            @SuppressWarnings("unchecked")
            List<Double> rawIds = (List<Double>) body.get("ids");
            if (rawIds == null || rawIds.isEmpty()) {
                JsonUtil.sendError(resp, "No student IDs provided");
                return;
            }
            List<Integer> ids = new ArrayList<>();
            for (Double d : rawIds) {
                ids.add(d.intValue());
            }

            int count = studentService.batchDeleteStudents(ids, getUserId(req));
            if (count > 0) {
                JsonUtil.sendSuccess(resp, "Deleted " + count + " students successfully");
            } else {
                JsonUtil.sendError(resp, "Delete failed or no matching students");
            }
        } catch (Exception e) {
            JsonUtil.sendError(resp, "Batch delete error: " + e.getMessage());
        }
    }


    /**
     * 从请求中获取当前登录用户ID
     */
    private int getUserId(HttpServletRequest req) {
        Object uid = req.getAttribute("userId");
        return uid != null ? (int) uid : 0;
    }

    @Override
    protected void doOptions(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        setCorsHeaders(resp);
        resp.setStatus(HttpServletResponse.SC_OK);
    }

    private void setCorsHeaders(HttpServletResponse resp) {
        resp.setHeader("Access-Control-Allow-Origin", "*");
        resp.setHeader("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        resp.setHeader("Access-Control-Allow-Headers", "Content-Type");
    }
}

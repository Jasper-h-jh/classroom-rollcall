package com.rollcall.servlet;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.rollcall.model.RollCallRecord;
import com.rollcall.model.Student;
import com.rollcall.service.RollCallService;
import com.rollcall.util.JsonUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.*;

/**
 * 点名 REST API
 * POST /api/rollcall             -> 执行点名（加权随机选人）
 * POST /api/rollcall/answer      -> 记录回答状态
 * GET  /api/rollcall/records     -> 获取点名记录
 * GET  /api/rollcall/status      -> 获取点名状态（未点名人数等）
 *
 * @version 1.0
 */
@WebServlet("/api/rollcall/*")
public class RollCallServlet extends HttpServlet {

    private final RollCallService rollCallService = new RollCallService();
    private final Gson gson = new Gson();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");

        String pathInfo = req.getPathInfo();

        if ("/records".equals(pathInfo)) {
            // 获取最近点名记录
            String limitParam = req.getParameter("limit");
            int limit = (limitParam != null) ? Integer.parseInt(limitParam) : 20;
            List<RollCallRecord> records = rollCallService.getRecentRecords(limit, getUserId(req));
            JsonUtil.sendSuccess(resp, records);

        } else if ("/status".equals(pathInfo)) {
            // 获取点名状态
            Map<String, Object> status = new LinkedHashMap<>();
            List<RollCallRecord> recent = rollCallService.getRecentRecords(5, getUserId(req));
            status.put("recentRecords", recent);
            JsonUtil.sendSuccess(resp, status);

        } else {
            JsonUtil.sendError(resp, "Unknown endpoint: " + pathInfo);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");

        String pathInfo = req.getPathInfo();

        if ("/answer".equals(pathInfo)) {
            // 记录回答状态
            handleAnswer(req, resp);
        } else {
            // 执行点名
            handleRollCall(req, resp);
        }
    }

    /**
     * 执行点名：加权随机选取学生
     */
    private void handleRollCall(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {
        Student selected = rollCallService.rollCall(getUserId(req));
        if (selected == null) {
            JsonUtil.sendError(resp, "No students in the system");
            return;
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("student", selected);
        result.put("message", "点名成功：" + selected.getName());
        JsonUtil.sendSuccess(resp, result);
    }

    /**
     * 记录回答状态
     * Request body: {"studentId": 1, "answered": true}
     */
    private void handleAnswer(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {
        BufferedReader reader = req.getReader();
        JsonObject body = gson.fromJson(reader, JsonObject.class);

        if (body == null || !body.has("studentId")) {
            JsonUtil.sendError(resp, "Missing studentId");
            return;
        }

        int studentId = body.get("studentId").getAsInt();
        boolean answered = body.has("answered") && body.get("answered").getAsBoolean();

        rollCallService.markAnswer(studentId, answered);

        String msg = answered ? "已记录：回答正确" : "已记录：未回答";
        JsonUtil.sendSuccess(resp, msg);
    }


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
        resp.setHeader("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        resp.setHeader("Access-Control-Allow-Headers", "Content-Type");
    }
}

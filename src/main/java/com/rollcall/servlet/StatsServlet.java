package com.rollcall.servlet;

import com.rollcall.service.StatisticsService;
import com.rollcall.util.JsonUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * 统计 REST API
 * GET /api/stats/overview      -> 全班概况统计
 * GET /api/stats/ranking       -> 学生排名（按回答率）
 * GET /api/stats/chart         -> 图表数据（ECharts）
 * GET /api/stats/student?id=1  -> 个人详细统计
 *
 * @version 1.0
 */
@WebServlet("/api/stats/*")
public class StatsServlet extends HttpServlet {

    private final StatisticsService statsService = new StatisticsService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");

        String pathInfo = req.getPathInfo();

        if ("/overview".equals(pathInfo)) {
            // 全班概况
            Map<String, Object> overview = statsService.getOverview(getUserId(req));
            JsonUtil.sendSuccess(resp, overview);

        } else if ("/ranking".equals(pathInfo)) {
            // 排名
            List<Map<String, Object>> ranking = statsService.getRanking(getUserId(req));
            JsonUtil.sendSuccess(resp, ranking);

        } else if ("/chart".equals(pathInfo)) {
            // 图表数据
            Map<String, Object> chartData = statsService.getChartData(getUserId(req));
            JsonUtil.sendSuccess(resp, chartData);

        } else if ("/student".equals(pathInfo)) {
            // 个人统计
            String idParam = req.getParameter("id");
            if (idParam == null) {
                JsonUtil.sendError(resp, "Missing id parameter");
                return;
            }
            Map<String, Object> stats = statsService.getStudentStats(
                    Integer.parseInt(idParam));
            JsonUtil.sendSuccess(resp, stats);

        } else {
            // 默认返回概况
            Map<String, Object> overview = statsService.getOverview(getUserId(req));
            JsonUtil.sendSuccess(resp, overview);
        }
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
        resp.setHeader("Access-Control-Allow-Methods", "GET, OPTIONS");
        resp.setHeader("Access-Control-Allow-Headers", "Content-Type");
    }
}

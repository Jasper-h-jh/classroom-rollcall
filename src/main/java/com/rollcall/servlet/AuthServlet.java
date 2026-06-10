package com.rollcall.servlet;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.rollcall.model.User;
import com.rollcall.service.UserService;
import com.rollcall.util.JsonUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.Map;

/**
 * 用户认证 REST API
 * POST /api/auth/login    -> 登录
 * POST /api/auth/register -> 注册
 * GET  /api/auth/status   -> 检查登录状态
 * POST /api/auth/logout   -> 退出
 *
 * @version 2.0
 */
@WebServlet("/api/auth/*")
public class AuthServlet extends HttpServlet {

    private final UserService userService = new UserService();
    private final Gson gson = new Gson();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");

        String pathInfo = req.getPathInfo();
        if ("/status".equals(pathInfo)) {
            HttpSession session = req.getSession(false);
            if (session != null && session.getAttribute("currentUser") != null) {
                User user = (User) session.getAttribute("currentUser");
                user.setPassword(null);
                JsonUtil.sendSuccess(resp, user);
            } else {
                JsonUtil.sendError(resp, "Not logged in");
            }
        } else {
            JsonUtil.sendError(resp, "Unknown endpoint");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");

        String pathInfo = req.getPathInfo();

        if ("/login".equals(pathInfo)) {
            handleLogin(req, resp);
        } else if ("/register".equals(pathInfo)) {
            handleRegister(req, resp);
        } else if ("/logout".equals(pathInfo)) {
            handleLogout(req, resp);
        } else {
            JsonUtil.sendError(resp, "Unknown endpoint: " + pathInfo);
        }
    }

    private void handleLogin(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {
        BufferedReader reader = req.getReader();
        JsonObject body = gson.fromJson(reader, JsonObject.class);

        String username = body.has("username") ? body.get("username").getAsString() : "";
        String password = body.has("password") ? body.get("password").getAsString() : "";

        Map<String, Object> result = userService.login(username, password);

        if ((boolean) result.get("success")) {
            User user = (User) result.get("user");
            // 创建 session
            HttpSession session = req.getSession(true);
            session.setAttribute("currentUser", user);
            session.setMaxInactiveInterval(30 * 60); // 30分钟

            JsonUtil.sendSuccess(resp, result);
        } else {
            JsonUtil.sendError(resp, (String) result.get("message"));
        }
    }

    private void handleRegister(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {
        BufferedReader reader = req.getReader();
        JsonObject body = gson.fromJson(reader, JsonObject.class);

        String username = body.has("username") ? body.get("username").getAsString() : "";
        String phone = body.has("phone") ? body.get("phone").getAsString() : "";
        String password = body.has("password") ? body.get("password").getAsString() : "";

        Map<String, Object> result = userService.register(username, phone, password);

        if ((boolean) result.get("success")) {
            JsonUtil.sendSuccess(resp, result);
        } else {
            JsonUtil.sendError(resp, (String) result.get("message"));
        }
    }

    private void handleLogout(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {
        HttpSession session = req.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        JsonUtil.sendSuccess(resp, "已退出登录");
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

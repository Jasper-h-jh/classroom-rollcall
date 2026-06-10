package com.rollcall.filter;

import com.rollcall.model.User;
import com.rollcall.util.JsonUtil;

import javax.servlet.*;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;

/**
 * 登录认证过滤器
 * 拦截 /api/* 请求（/api/auth/* 除外），验证登录状态
 *
 * @version 2.0
 */
@WebFilter("/api/*")
public class AuthFilter implements Filter {

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {}

    @Override
    public void doFilter(ServletRequest request, ServletResponse response,
                         FilterChain chain) throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        String path = req.getRequestURI();

        // 放行 OPTIONS 预检
        if ("OPTIONS".equalsIgnoreCase(req.getMethod())) {
            chain.doFilter(request, response);
            return;
        }

        // 放行认证接口
        if (path.startsWith("/api/auth")) {
            chain.doFilter(request, response);
            return;
        }

        // 检查登录状态
        HttpSession session = req.getSession(false);
        if (session != null) {
            User user = (User) session.getAttribute("currentUser");
            if (user != null) {
                // 将 user_id 存入 request attribute，供后续使用
                req.setAttribute("userId", user.getId());
                chain.doFilter(request, response);
                return;
            }
        }

        // 未登录：返回 401
        resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        resp.setContentType("application/json;charset=UTF-8");
        resp.getWriter().write("{\"code\":401,\"msg\":\"未登录，请先登录\",\"data\":null}");
    }

    @Override
    public void destroy() {}
}

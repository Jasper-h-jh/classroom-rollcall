package com.rollcall.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * JSON 响应工具类
 * 统一 API 返回格式：{"code": 0, "msg": "success", "data": {...}}
 *
 * @version 1.0
 */
public class JsonUtil {

    private static final Gson gson = new GsonBuilder()
            .setDateFormat("yyyy-MM-dd HH:mm:ss")
            .serializeNulls()
            .create();

    /**
     * 发送成功响应
     */
    public static void sendSuccess(HttpServletResponse resp, Object data) throws IOException {
        send(resp, 0, "success", data);
    }

    /**
     * 发送成功响应（自定义消息）
     */
    public static void sendSuccess(HttpServletResponse resp, String msg, Object data) throws IOException {
        send(resp, 0, msg, data);
    }

    /**
     * 发送失败响应
     */
    public static void sendError(HttpServletResponse resp, String msg) throws IOException {
        send(resp, -1, msg, null);
    }

    /**
     * 发送 JSON 响应
     */
    private static void send(HttpServletResponse resp, int code, String msg, Object data)
            throws IOException {
        resp.setContentType("application/json;charset=UTF-8");
        resp.setHeader("Access-Control-Allow-Origin", "*");

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("code", code);
        result.put("msg", msg);
        result.put("data", data);

        PrintWriter out = resp.getWriter();
        out.print(gson.toJson(result));
        out.flush();
    }

    /**
     * 将对象转为 JSON 字符串
     */
    public static String toJson(Object obj) {
        return gson.toJson(obj);
    }

    /**
     * 从 JSON 字符串解析对象
     */
    public static <T> T fromJson(String json, Class<T> clazz) {
        return gson.fromJson(json, clazz);
    }
}

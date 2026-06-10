package com.rollcall.util;

import com.alibaba.druid.pool.DruidDataSource;
import com.alibaba.druid.pool.DruidDataSourceFactory;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

/**
 * JDBC 工具类 - 基于 Alibaba Druid 连接池
 * 参考课程资料 JDBCUtil 模式，使用 Druid 管理 SQL Server 连接
 *
 * @version 1.0
 */
public class JDBCUtil {

    private static DruidDataSource dataSource;

    static {
        try {
            Properties props = new Properties();
            InputStream is = JDBCUtil.class.getClassLoader()
                    .getResourceAsStream("db.properties");
            props.load(is);

            // 手动构建 DruidDataSource，兼容 db.properties 格式
            dataSource = new DruidDataSource();
            dataSource.setDriverClassName(props.getProperty("jdbc.driver"));
            dataSource.setUrl(props.getProperty("jdbc.url"));
            dataSource.setInitialSize(
                    Integer.parseInt(props.getProperty("druid.initialSize", "5")));
            dataSource.setMaxActive(
                    Integer.parseInt(props.getProperty("druid.maxActive", "20")));
            dataSource.setMinIdle(
                    Integer.parseInt(props.getProperty("druid.minIdle", "5")));
            dataSource.setMaxWait(
                    Integer.parseInt(props.getProperty("druid.maxWait", "60000")));
            dataSource.setValidationQuery(
                    props.getProperty("druid.validationQuery", "SELECT 1"));

            // ===== 连接池保活配置 =====
            // 启用空闲连接检测线程
            dataSource.setTestWhileIdle(true);
            dataSource.setTimeBetweenEvictionRunsMillis(
                    Long.parseLong(props.getProperty("druid.timeBetweenEvictionRunsMillis", "60000")));
            dataSource.setMinEvictableIdleTimeMillis(
                    Long.parseLong(props.getProperty("druid.minEvictableIdleTimeMillis", "1800000")));
            // 对空闲连接发送 keepAlive 心跳，防止被数据库端断开
            dataSource.setKeepAlive(true);
            dataSource.setKeepAliveBetweenTimeMillis(
                    Long.parseLong(props.getProperty("druid.keepAliveBetweenTimeMillis", "120000")));
            // 借用连接时做快速验证
            dataSource.setTestOnBorrow(
                    Boolean.parseBoolean(props.getProperty("druid.testOnBorrow", "true")));
            // 归还时不验证（减少开销）
            dataSource.setTestOnReturn(false);
            // 自动回收泄漏连接
            dataSource.setRemoveAbandoned(true);
            dataSource.setRemoveAbandonedTimeout(
                    Integer.parseInt(props.getProperty("druid.removeAbandonedTimeout", "1800")));
            dataSource.setLogAbandoned(true);

            // 如果配置了用户名密码则设置
            String username = props.getProperty("jdbc.username");
            String password = props.getProperty("jdbc.password");
            if (username != null && !username.isEmpty()) {
                dataSource.setUsername(username);
                dataSource.setPassword(password);
            }

        } catch (Exception e) {
            throw new RuntimeException("Druid 数据源初始化失败", e);
        }
    }

    /**
     * 获取数据库连接
     */
    public static Connection getConnection() throws SQLException {
        return dataSource.getConnection();
    }

    /**
     * 关闭资源（Connection, Statement, ResultSet）
     */
    public static void close(Connection conn, Statement stmt, ResultSet rs) {
        try {
            if (rs != null) {
                rs.close();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        try {
            if (stmt != null) {
                stmt.close();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        try {
            if (conn != null) {
                conn.close();  // Druid 连接池：close() 实际是归还连接
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    /**
     * 关闭 Connection 和 Statement
     */
    public static void close(Connection conn, Statement stmt) {
        close(conn, stmt, null);
    }

    /**
     * 获取 Druid 数据源（供监控使用）
     */
    public static DruidDataSource getDataSource() {
        return dataSource;
    }
}

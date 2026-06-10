package com.rollcall.util;

import java.sql.Connection;
import java.sql.Statement;

/**
 * 数据库迁移工具
 * 在应用启动时自动创建所需的表结构
 *
 * @version 2.0
 */
public class DbMigration {

    public static void run() {
        String[] sqls = {
            // 用户表 (app_user 避免 system_user 关键字冲突)
            "IF OBJECT_ID(N'app_user', N'U') IS NULL "
            + "CREATE TABLE app_user ("
            + "id INT IDENTITY(1,1) PRIMARY KEY, "
            + "username VARCHAR(50) NOT NULL UNIQUE, "
            + "phone VARCHAR(20), "
            + "password VARCHAR(100) NOT NULL, "
            + "created_at DATETIME DEFAULT GETDATE())",

            // student 表加 user_id 列
            "IF NOT EXISTS (SELECT * FROM sys.columns WHERE object_id=OBJECT_ID('student') AND name='user_id') "
            + "ALTER TABLE student ADD user_id INT DEFAULT 0",

            // roll_call_record 表加 user_id 列
            "IF NOT EXISTS (SELECT * FROM sys.columns WHERE object_id=OBJECT_ID('roll_call_record') AND name='user_id') "
            + "ALTER TABLE roll_call_record ADD user_id INT DEFAULT 0",

            // 删除 student_no 的单字段唯一约束（允许不同用户拥有相同学号）
            "DECLARE @cname NVARCHAR(200); "
            + "SELECT TOP 1 @cname = kc.name FROM sys.key_constraints kc "
            + "JOIN sys.index_columns ic ON kc.parent_object_id = ic.object_id AND kc.unique_index_id = ic.index_id "
            + "JOIN sys.columns c ON ic.object_id = c.object_id AND ic.column_id = c.column_id "
            + "WHERE kc.parent_object_id = OBJECT_ID('student') AND kc.type = 'UQ' AND c.name = 'student_no'; "
            + "IF @cname IS NOT NULL "
            + "BEGIN "
            + "  DECLARE @dsql NVARCHAR(500) = 'ALTER TABLE student DROP CONSTRAINT ' + QUOTENAME(@cname); "
            + "  EXEC sp_executesql @dsql; "
            + "  PRINT 'Dropped unique constraint: ' + @cname; "
            + "END",
            // 创建复合唯一索引（同用户下学号唯一）
            "IF NOT EXISTS (SELECT * FROM sys.indexes WHERE object_id=OBJECT_ID('student') AND name='IX_student_no_user_id') "
            + "CREATE UNIQUE INDEX IX_student_no_user_id ON student(student_no, user_id)"
        };

        Connection conn = null;
        Statement stmt = null;
        try {
            conn = JDBCUtil.getConnection();
            stmt = conn.createStatement();
            for (String sql : sqls) {
                try {
                    stmt.execute(sql);
                } catch (Exception ex) {
                    System.err.println("[DbMigration] Statement warning: " + ex.getMessage());
                }
            }
            System.out.println("[DbMigration] Database migration completed.");
        } catch (Exception e) {
            System.err.println("[DbMigration] Warning: " + e.getMessage());
        } finally {
            JDBCUtil.close(conn, stmt);
        }
    }
}

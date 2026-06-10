-- ============================================
-- Multi-User Auth Setup Script
-- 数据库：ClassroomRollCall (SQL Server)
-- 说明：此脚本用于手动初始化多用户认证所需的数据库结构。
--       DbMigration.java 在应用启动时会自动执行等效操作，
--       表名使用 app_user (避免 system_user 与 SQL 关键字冲突)。
-- 使用方法：在 SSMS 中连接到 ClassroomRollCall 数据库后执行即可。
-- ============================================

-- Create app_user table (user accounts)
IF NOT EXISTS (SELECT * FROM sysobjects WHERE name='app_user' AND xtype='U')
BEGIN
    CREATE TABLE app_user (
        id INT IDENTITY(1,1) PRIMARY KEY,
        username VARCHAR(50) NOT NULL UNIQUE,
        phone VARCHAR(20),
        password VARCHAR(100) NOT NULL,
        created_at DATETIME DEFAULT GETDATE()
    );
    PRINT 'app_user table created';
END
ELSE
    PRINT 'app_user table already exists';

-- Add user_id column to student table if not exists
IF NOT EXISTS (SELECT * FROM sys.columns WHERE object_id = OBJECT_ID('student') AND name = 'user_id')
BEGIN
    ALTER TABLE student ADD user_id INT DEFAULT 0;
    PRINT 'user_id column added to student';
END
ELSE
    PRINT 'user_id column already exists in student';

-- Add user_id column to roll_call_record table if not exists
IF NOT EXISTS (SELECT * FROM sys.columns WHERE object_id = OBJECT_ID('roll_call_record') AND name = 'user_id')
BEGIN
    ALTER TABLE roll_call_record ADD user_id INT DEFAULT 0;
    PRINT 'user_id column added to roll_call_record';
END
ELSE
    PRINT 'user_id column already exists in roll_call_record';

-- Remove old unique constraint on student_no (single field)
-- and create composite unique index on (student_no, user_id)
-- This allows different users to have the same student number.
DECLARE @cname NVARCHAR(200);
SELECT TOP 1 @cname = kc.name
FROM sys.key_constraints kc
JOIN sys.index_columns ic ON kc.parent_object_id = ic.object_id AND kc.unique_index_id = ic.index_id
JOIN sys.columns c ON ic.object_id = c.object_id AND ic.column_id = c.column_id
WHERE kc.parent_object_id = OBJECT_ID('student') AND kc.type = 'UQ' AND c.name = 'student_no';
IF @cname IS NOT NULL
BEGIN
    DECLARE @dsql NVARCHAR(500) = 'ALTER TABLE student DROP CONSTRAINT ' + QUOTENAME(@cname);
    EXEC sp_executesql @dsql;
    PRINT 'Dropped unique constraint: ' + @cname;
END

IF NOT EXISTS (SELECT * FROM sys.indexes WHERE object_id = OBJECT_ID('student') AND name = 'IX_student_no_user_id')
BEGIN
    CREATE UNIQUE INDEX IX_student_no_user_id ON student(student_no, user_id);
    PRINT 'Created composite unique index IX_student_no_user_id';
END

PRINT 'Multi-user auth setup completed!';

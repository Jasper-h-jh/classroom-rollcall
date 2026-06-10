-- ============================================
-- Classroom Roll Call System - DB Init Script
-- Database: SQL Server (ClassroomRollCall)
-- Author: Han Jinhao
-- ============================================

-- Create student table
IF NOT EXISTS (SELECT * FROM sysobjects WHERE name='student' AND xtype='U')
CREATE TABLE student (
    id              INT IDENTITY(1,1) PRIMARY KEY,
    student_no      VARCHAR(50)  NOT NULL UNIQUE,
    name            NVARCHAR(50) NOT NULL,
    class_name      NVARCHAR(100),
    total_called    INT DEFAULT 0,
    total_answered  INT DEFAULT 0,
    created_at      DATETIME DEFAULT GETDATE()
);
GO

-- Create roll call record table
IF NOT EXISTS (SELECT * FROM sysobjects WHERE name='roll_call_record' AND xtype='U')
CREATE TABLE roll_call_record (
    id              INT IDENTITY(1,1) PRIMARY KEY,
    student_id      INT NOT NULL,
    called_time     DATETIME DEFAULT GETDATE(),
    answered        TINYINT DEFAULT 0,
    note            NVARCHAR(200),
    CONSTRAINT FK_record_student FOREIGN KEY (student_id)
        REFERENCES student(id) ON DELETE CASCADE
);
GO

-- Insert sample data
IF NOT EXISTS (SELECT TOP 1 1 FROM student)
BEGIN
    INSERT INTO student (student_no, name, class_name) VALUES
    (N'202400000001', N'Zhang San',  N'CS 24-2'),
    (N'202496033002', N'Li Si',     N'CS 24-2'),
    (N'202496033003', N'Wang Wu',   N'CS 24-2'),
    (N'202496033004', N'Zhao Liu',  N'CS 24-2'),
    (N'202496033005', N'Sun Qi',    N'CS 24-2'),
    (N'202496033006', N'Zhou Ba',   N'CS 24-2'),
    (N'202496033007', N'Wu Jiu',    N'CS 24-2'),
    (N'202496033008', N'Zheng Shi', N'CS 24-2');
END
GO

PRINT 'Database initialization completed!';
GO

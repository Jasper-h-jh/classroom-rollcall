# 带状态的课堂点名系统

## 项目简介
Java课程设计项目

基于课堂教师提问场景，设计一个带状态的课堂点名系统。系统支持从Excel导入学生名单，根据学生历史回答次数进行加权随机点名，并提供统计功能。

## 技术栈
- **后端**: Java Servlet (REST API)
- **前端**: Vue.js 3 + Bootstrap 5 + ECharts
- **数据库**: SQL Server
- **连接池**: Alibaba Druid
- **Excel**: Apache POI
- **构建**: Maven

## 功能模块
1. 学生信息管理（Excel导入/手动增删改查）
2. 加权随机点名（未回答者优先）
3. 回答状态记录（点名次数/回答次数）
4. 统计报表（个人/全班，图表可视化）

## 快速开始

### 环境要求
- JDK 17+
- Maven 3.8+
- SQL Server (SSMS)
- IntelliJ IDEA 2025+

### 数据库配置
1. 在 SQL Server 中创建数据库 `ClassroomRollCall`
2. 执行 `database/init.sql` 建表脚本
3. 修改 `src/main/resources/db.properties` 中的数据库连接信息

### 运行
```bash
mvn clean package
```
将生成的 war 包部署到 Tomcat，或直接在 IntelliJ IDEA 中配置 Tomcat 运行。

## 项目结构
```
classroom-rollcall/
├── pom.xml
├── README.md
├── database/
│   └── init.sql
├── src/
│   ├── main/
│   │   ├── java/com/rollcall/
│   │   │   ├── model/        # 实体类
│   │   │   ├── dao/          # 数据访问层
│   │   │   ├── service/      # 业务逻辑层
│   │   │   ├── servlet/      # Servlet控制器
│   │   │   └── util/         # 工具类
│   │   ├── resources/        # 配置文件
│   │   └── webapp/           # 前端资源
│   └── test/java/            # 单元测试
```

## 作者
	Jinhao Han
## 许可证
本项目为课程设计作业，仅供学习参考。

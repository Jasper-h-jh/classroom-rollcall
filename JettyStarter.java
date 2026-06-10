import org.eclipse.jetty.server.Server;
import org.eclipse.jetty.webapp.WebAppContext;
import java.io.File;
import java.sql.Connection;
import java.sql.Statement;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class JettyStarter {
    public static void main(String[] args) throws Exception {
        Server server = new Server(8088);

        WebAppContext ctx = new WebAppContext();
        ctx.setContextPath("/");
        ctx.setDescriptor("src/main/webapp/WEB-INF/web.xml");
        ctx.setResourceBase("src/main/webapp");
        ctx.setParentLoaderPriority(false);

        // Ensure temp directory exists
        File tempDir = new File("target/jetty-temp");
        tempDir.mkdirs();
        ctx.setTempDirectory(tempDir);

        // Run database migration
        com.rollcall.util.DbMigration.run();

        // ===== 数据库心跳探活 =====
        // 每 5 分钟执行一次 SELECT 1，防止 SQL Server 断开空闲连接
        ScheduledExecutorService heartbeat = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "db-heartbeat");
            t.setDaemon(true);
            return t;
        });
        heartbeat.scheduleWithFixedDelay(() -> {
            try (Connection conn = com.rollcall.util.JDBCUtil.getConnection();
                 Statement stmt = conn.createStatement()) {
                stmt.execute("SELECT 1");
            } catch (Exception e) {
                System.err.println("[DB-Heartbeat] ping failed: " + e.getMessage());
            }
        }, 2, 5, TimeUnit.MINUTES);

        server.setHandler(ctx);
        server.start();
        System.out.println("Jetty started at http://localhost:8088/");
        System.out.println("DB heartbeat thread started (interval: 5min)");
        System.out.println("Press Ctrl+C to stop.");
        server.join();
    }
}

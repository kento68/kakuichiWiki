package util;

import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Enumeration;

import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;

import com.mysql.cj.jdbc.AbandonedConnectionCleanupThread;

/**
 * Eclipseでの再配置時に、このアプリが読み込んだJDBCリソースを解放する。
 * Tomcat共通libのドライバーは他アプリも使用するため、停止・登録解除しない。
 */
public class JdbcCleanupListener implements ServletContextListener {
	@Override
	public void contextDestroyed(ServletContextEvent event) {
		ClassLoader applicationLoader = getClass().getClassLoader();
		// アプリ専用のクリーンアップスレッドだけを停止し、再配置後のクラスローダー保持を防ぐ。
		if (AbandonedConnectionCleanupThread.class.getClassLoader() == applicationLoader) {
			AbandonedConnectionCleanupThread.checkedShutdown();
		}
		Enumeration<Driver> drivers = DriverManager.getDrivers();
		while (drivers.hasMoreElements()) {
			Driver driver = drivers.nextElement();
			if (driver.getClass().getClassLoader() == applicationLoader) {
				try {
					DriverManager.deregisterDriver(driver);
				} catch (SQLException e) {
					event.getServletContext().log("WikiのJDBCドライバー解放に失敗しました。", e);
				}
			}
		}
	}
}

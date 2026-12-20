package util;

import java.sql.Connection;
import java.sql.SQLException;

import javax.naming.InitialContext;
import javax.naming.NamingException;
import javax.sql.DataSource;

/** TomcatのWiki専用JNDI接続を取得する。起動時にDBへ接続しない。 */
public final class DBConnection {
	private DBConnection() {
	}

	public static Connection getConnection() throws SQLException {
		try {
			return ((DataSource) new InitialContext().lookup("java:comp/env/jdbc/kakuichiWiki")).getConnection();
		} catch (NamingException e) {
			throw new SQLException("Wiki用DataSourceが設定されていません。", e);
		}
	}
}

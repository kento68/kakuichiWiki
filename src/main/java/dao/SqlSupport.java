package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** DAO内部の共通JDBC処理。SQLとバインド値を分離し、リソースを確実に解放する。 */
public final class SqlSupport {
	private SqlSupport() {
	}

	public interface RowMapper<T> {
		T map(ResultSet rs) throws SQLException;
	}

	public static void bind(PreparedStatement ps, Object... args) throws SQLException {
		for (int i = 0; i < args.length; i++)
			ps.setObject(i + 1, args[i]);
	}

	public static int update(Connection c, String sql, Object... args) throws SQLException {
		try (PreparedStatement ps = c.prepareStatement(sql)) {
			bind(ps, args);
			return ps.executeUpdate();
		}
	}

	public static long insert(Connection c, String sql, Object... args) throws SQLException {
		try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
			bind(ps, args);
			ps.executeUpdate();
			try (ResultSet rs = ps.getGeneratedKeys()) {
				if (rs.next())
					return rs.getLong(1);
				throw new SQLException("採番できませんでした。");
			}
		}
	}

	public static <T> List<T> query(Connection c, String sql, RowMapper<T> mapper, Object... args) throws SQLException {
		try (PreparedStatement ps = c.prepareStatement(sql)) {
			bind(ps, args);
			try (ResultSet rs = ps.executeQuery()) {
				List<T> result = new ArrayList<>();
				while (rs.next())
					result.add(mapper.map(rs));
				return result;
			}
		}
	}
}

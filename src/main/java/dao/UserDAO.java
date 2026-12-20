package dao;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

import model.UserInfo;
import util.DBConnection;

/** usersの認証用取得と管理者による登録更新。利用停止でも履歴の参照先を保持する。 */
public class UserDAO {
	private static UserInfo map(ResultSet rs) throws SQLException {
		UserInfo u = new UserInfo();
		u.setId(rs.getLong("id"));
		u.setLoginId(rs.getString("login_id"));
		u.setPassword(rs.getString("password"));
		u.setUserName(rs.getString("user_name"));
		u.setDepartment(rs.getString("department"));
		u.setRole(rs.getString("role"));
		u.setActive(rs.getBoolean("active"));
		return u;
	}

	public UserInfo findLoginUser(String loginId) throws SQLException {
		try (Connection c = DBConnection.getConnection()) {
			List<UserInfo> rows = SqlSupport.query(c, "SELECT * FROM users WHERE login_id=? AND active=TRUE",
					UserDAO::map, loginId);
			return rows.isEmpty() ? null : rows.get(0);
		}
	}

	public UserInfo findOne(long id) throws SQLException {
		try (Connection c = DBConnection.getConnection()) {
			List<UserInfo> rows = SqlSupport.query(c, "SELECT * FROM users WHERE id=?", UserDAO::map, id);
			return rows.isEmpty() ? null : rows.get(0);
		}
	}

	public List<UserInfo> findAll() throws SQLException {
		try (Connection c = DBConnection.getConnection()) {
			List<UserInfo> rows = SqlSupport.query(c, "SELECT * FROM users ORDER BY id", UserDAO::map);
			rows.forEach(u -> u.setPassword(""));
			return rows;
		}
	}

	/** 管理者数の確認から更新までロックし、最後の有効管理者を失う操作を防ぐ。 */
	public void save(UserInfo u) throws SQLException {
		try (Connection c = DBConnection.getConnection()) {
			c.setAutoCommit(false);
			try {
				List<UserInfo> all = SqlSupport.query(c, "SELECT * FROM users ORDER BY id FOR UPDATE", UserDAO::map);
				if (u.getId() > 0) {
					UserInfo old = all.stream().filter(x -> x.getId() == u.getId()).findFirst()
							.orElseThrow(() -> new IllegalArgumentException("ユーザーが見つかりません。"));
					long admins = all.stream().filter(x -> x.isActive() && "ADMIN".equals(x.getRole())).count();
					if (old.isActive() && "ADMIN".equals(old.getRole())
							&& (!u.isActive() || !"ADMIN".equals(u.getRole())) && admins <= 1)
						throw new IllegalArgumentException("最後の有効な管理者は無効化・権限変更できません。");
					SqlSupport.update(c,
							"UPDATE users SET login_id=?,user_name=?,department=?,role=?,active=? WHERE id=?",
							u.getLoginId(), u.getUserName(), u.getDepartment(), u.getRole(), u.isActive(), u.getId());
					if (!u.getPassword().isEmpty())
						SqlSupport.update(c, "UPDATE users SET password=? WHERE id=?", u.getPassword(), u.getId());
				} else {
					SqlSupport.insert(c,
							"INSERT INTO users(login_id,password,user_name,department,role,active) VALUES(?,?,?,?,?,?)",
							u.getLoginId(), u.getPassword(), u.getUserName(), u.getDepartment(), u.getRole(),
							u.isActive());
				}
				c.commit();
			} catch (SQLException | RuntimeException e) {
				c.rollback();
				throw e;
			}
		}
	}
}

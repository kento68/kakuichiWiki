package model;

import java.sql.SQLException;

import dao.UserDAO;
import util.PasswordUtil;

/** BCryptで認証し、session用Userへ秘密情報以外を転記する。 */
public class LoginLogic {
	// 存在しないIDでもBCryptを実行し、IDの有無による処理時間差を軽減する。
	private static final String DUMMY = PasswordUtil.hash("WikiDummyPassword2026");

	public User authenticate(String loginId, String password) throws SQLException {
		UserInfo info = new UserDAO().findLoginUser(loginId);
		boolean valid = PasswordUtil.verify(password, info == null ? DUMMY : info.getPassword());
		return !valid || info == null ? null : sessionUser(info);
	}

	public static User sessionUser(UserInfo info) {
		User u = new User();
		u.setId(info.getId());
		u.setLoginId(info.getLoginId());
		u.setUserName(info.getUserName());
		u.setRole(info.getRole());
		return u;
	}
}

package model;

/** セッションに保持する認証済み利用者。秘密情報は保持しない。 */
public class User implements java.io.Serializable {
	private static final long serialVersionUID = 1L;
	private long id; // idに対応するDB値・画面表示値
	private String loginId = ""; // loginIdに対応するDB値・画面表示値
	private String userName = ""; // userNameに対応するDB値・画面表示値
	private String role = ""; // roleに対応するDB値・画面表示値

	public long getId() {
		return id;
	}

	public void setId(long value) {
		this.id = value;
	}

	public String getLoginId() {
		return loginId;
	}

	public void setLoginId(String value) {
		this.loginId = value;
	}

	public String getUserName() {
		return userName;
	}

	public void setUserName(String value) {
		this.userName = value;
	}

	public String getRole() {
		return role;
	}

	public void setRole(String value) {
		this.role = value;
	}

	/** JSPとサーバーで同じ管理者判定を使用する。 */
	public boolean isAdmin() {
		return "ADMIN".equals(role);
	}
}

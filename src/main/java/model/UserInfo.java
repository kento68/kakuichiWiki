package model;

/** UserInfoはDB・画面間で受け渡す情報。関連名はJOINで取得した表示値。 */
public class UserInfo implements java.io.Serializable {
	private static final long serialVersionUID = 1L;
	private long id; // idに対応するDB値・画面表示値
	private String loginId = ""; // loginIdに対応するDB値・画面表示値
	private String password = ""; // passwordに対応するDB値・画面表示値
	private String userName = ""; // userNameに対応するDB値・画面表示値
	private String department = ""; // departmentに対応するDB値・画面表示値
	private String role = ""; // roleに対応するDB値・画面表示値
	private boolean active; // activeに対応するDB値・画面表示値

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

	public String getPassword() {
		return password;
	}

	public void setPassword(String value) {
		this.password = value;
	}

	public String getUserName() {
		return userName;
	}

	public void setUserName(String value) {
		this.userName = value;
	}

	public String getDepartment() {
		return department;
	}

	public void setDepartment(String value) {
		this.department = value;
	}

	public String getRole() {
		return role;
	}

	public void setRole(String value) {
		this.role = value;
	}

	public boolean isActive() {
		return active;
	}

	public void setActive(boolean value) {
		this.active = value;
	}
}

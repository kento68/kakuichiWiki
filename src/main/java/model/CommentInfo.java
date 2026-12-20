package model;

/** CommentInfoはDB・画面間で受け渡す情報。関連名はJOINで取得した表示値。 */
public class CommentInfo implements java.io.Serializable {
	private static final long serialVersionUID = 1L;
	private long id; // idに対応するDB値・画面表示値
	private long wordId; // wordIdに対応するDB値・画面表示値
	private long userId; // userIdに対応するDB値・画面表示値
	private String word = ""; // wordに対応するDB値・画面表示値
	private String userName = ""; // userNameに対応するDB値・画面表示値
	private String comment = ""; // commentに対応するDB値・画面表示値
	private boolean adminChecked; // adminCheckedに対応するDB値・画面表示値
	private java.sql.Timestamp checkedAt; // checkedAtに対応するDB値・画面表示値
	private String checkedByName = ""; // checkedByNameに対応するDB値・画面表示値
	private java.sql.Timestamp createdAt; // createdAtに対応するDB値・画面表示値

	public long getId() {
		return id;
	}

	public void setId(long value) {
		this.id = value;
	}

	public long getWordId() {
		return wordId;
	}

	public void setWordId(long value) {
		this.wordId = value;
	}

	public long getUserId() {
		return userId;
	}

	public void setUserId(long value) {
		this.userId = value;
	}

	public String getWord() {
		return word;
	}

	public void setWord(String value) {
		this.word = value;
	}

	public String getUserName() {
		return userName;
	}

	public void setUserName(String value) {
		this.userName = value;
	}

	public String getComment() {
		return comment;
	}

	public void setComment(String value) {
		this.comment = value;
	}

	public boolean isAdminChecked() {
		return adminChecked;
	}

	public void setAdminChecked(boolean value) {
		this.adminChecked = value;
	}

	public java.sql.Timestamp getCheckedAt() {
		return checkedAt;
	}

	public void setCheckedAt(java.sql.Timestamp value) {
		this.checkedAt = value;
	}

	public String getCheckedByName() {
		return checkedByName;
	}

	public void setCheckedByName(String value) {
		this.checkedByName = value;
	}

	public java.sql.Timestamp getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(java.sql.Timestamp value) {
		this.createdAt = value;
	}
}

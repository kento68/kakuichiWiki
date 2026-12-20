package model;

/** TagInfoはDB・画面間で受け渡す情報。関連名はJOINで取得した表示値。 */
public class TagInfo implements java.io.Serializable {
	private static final long serialVersionUID = 1L;
	private long id; // idに対応するDB値・画面表示値
	private String tagName = ""; // tagNameに対応するDB値・画面表示値

	public long getId() {
		return id;
	}

	public void setId(long value) {
		this.id = value;
	}

	public String getTagName() {
		return tagName;
	}

	public void setTagName(String value) {
		this.tagName = value;
	}
}

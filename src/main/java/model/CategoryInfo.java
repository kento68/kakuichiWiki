package model;

/** CategoryInfoはDB・画面間で受け渡す情報。関連名はJOINで取得した表示値。 */
public class CategoryInfo implements java.io.Serializable {
	private static final long serialVersionUID = 1L;
	private long id; // idに対応するDB値・画面表示値
	private String categoryName = ""; // categoryNameに対応するDB値・画面表示値
	private java.util.List<WordInfo> words = new java.util.ArrayList<>(); // 横メニューの配下に表示する公開用語

	public java.util.List<WordInfo> getWords() {
		return words;
	}

	public long getId() {
		return id;
	}

	public void setId(long value) {
		this.id = value;
	}

	public String getCategoryName() {
		return categoryName;
	}

	public void setCategoryName(String value) {
		this.categoryName = value;
	}
}

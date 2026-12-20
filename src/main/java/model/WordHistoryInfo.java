package model;

/** WordHistoryInfoはDB・画面間で受け渡す情報。関連名はJOINで取得した表示値。 */
public class WordHistoryInfo implements java.io.Serializable {
	private static final long serialVersionUID = 1L;
	private long id; // idに対応するDB値・画面表示値
	private long wordId; // wordIdに対応するDB値・画面表示値
	private String word = ""; // wordに対応するDB値・画面表示値
	private String reading = ""; // readingに対応するDB値・画面表示値
	private String englishName = ""; // englishNameに対応するDB値・画面表示値
	private String categoryName = ""; // categoryNameに対応するDB値・画面表示値
	private String summary = ""; // summaryに対応するDB値・画面表示値
	private String content = ""; // contentに対応するDB値・画面表示値
	private String internalUsage = ""; // internalUsageに対応するDB値・画面表示値
	private String notes = ""; // notesに対応するDB値・画面表示値
	private long version; // versionに対応するDB値・画面表示値
	private String editedByName = ""; // editedByNameに対応するDB値・画面表示値
	private String editComment = ""; // editCommentに対応するDB値・画面表示値
	private java.sql.Timestamp editedAt; // editedAtに対応するDB値・画面表示値
	private String tagsText = ""; // tagsTextに対応するDB値・画面表示値
	private String relationsText = ""; // relationsTextに対応するDB値・画面表示値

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

	public String getWord() {
		return word;
	}

	public void setWord(String value) {
		this.word = value;
	}

	public String getReading() {
		return reading;
	}

	public void setReading(String value) {
		this.reading = value;
	}

	public String getEnglishName() {
		return englishName;
	}

	public void setEnglishName(String value) {
		this.englishName = value;
	}

	public String getCategoryName() {
		return categoryName;
	}

	public void setCategoryName(String value) {
		this.categoryName = value;
	}

	public String getSummary() {
		return summary;
	}

	public void setSummary(String value) {
		this.summary = value;
	}

	public String getContent() {
		return content;
	}

	public void setContent(String value) {
		this.content = value;
	}

	public String getInternalUsage() {
		return internalUsage;
	}

	public void setInternalUsage(String value) {
		this.internalUsage = value;
	}

	public String getNotes() {
		return notes;
	}

	public void setNotes(String value) {
		this.notes = value;
	}

	public long getVersion() {
		return version;
	}

	public void setVersion(long value) {
		this.version = value;
	}

	public String getEditedByName() {
		return editedByName;
	}

	public void setEditedByName(String value) {
		this.editedByName = value;
	}

	public String getEditComment() {
		return editComment;
	}

	public void setEditComment(String value) {
		this.editComment = value;
	}

	public java.sql.Timestamp getEditedAt() {
		return editedAt;
	}

	public void setEditedAt(java.sql.Timestamp value) {
		this.editedAt = value;
	}

	public String getTagsText() {
		return tagsText;
	}

	public void setTagsText(String value) {
		this.tagsText = value;
	}

	public String getRelationsText() {
		return relationsText;
	}

	public void setRelationsText(String value) {
		this.relationsText = value;
	}
}

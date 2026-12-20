package model;

/** WordInfoはDB・画面間で受け渡す情報。関連名はJOINで取得した表示値。 */
public class WordInfo implements java.io.Serializable {
	private static final long serialVersionUID = 1L;
	private long id; // idに対応するDB値・画面表示値
	private String word = ""; // wordに対応するDB値・画面表示値
	private String reading = ""; // readingに対応するDB値・画面表示値
	private String englishName = ""; // englishNameに対応するDB値・画面表示値
	private long categoryId; // categoryIdに対応するDB値・画面表示値
	private String categoryName = ""; // categoryNameに対応するDB値・画面表示値
	private String summary = ""; // summaryに対応するDB値・画面表示値
	private String content = ""; // contentに対応するDB値・画面表示値
	private String internalUsage = ""; // internalUsageに対応するDB値・画面表示値
	private String notes = ""; // notesに対応するDB値・画面表示値
	private long createdBy; // createdByに対応するDB値・画面表示値
	private long updatedBy; // updatedByに対応するDB値・画面表示値
	private java.sql.Timestamp createdAt; // createdAtに対応するDB値・画面表示値
	private java.sql.Timestamp updatedAt; // updatedAtに対応するDB値・画面表示値
	private String updatedByName = ""; // updatedByNameに対応するDB値・画面表示値
	private long version; // versionに対応するDB値・画面表示値
	private java.util.List<TagInfo> tags = new java.util.ArrayList<>(); // tagsに対応するDB値・画面表示値
	private java.util.List<WordInfo> relations = new java.util.ArrayList<>(); // relationsに対応するDB値・画面表示値

	public long getId() {
		return id;
	}

	public void setId(long value) {
		this.id = value;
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

	public long getCategoryId() {
		return categoryId;
	}

	public void setCategoryId(long value) {
		this.categoryId = value;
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

	public long getCreatedBy() {
		return createdBy;
	}

	public void setCreatedBy(long value) {
		this.createdBy = value;
	}

	public long getUpdatedBy() {
		return updatedBy;
	}

	public void setUpdatedBy(long value) {
		this.updatedBy = value;
	}

	public java.sql.Timestamp getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(java.sql.Timestamp value) {
		this.createdAt = value;
	}

	public java.sql.Timestamp getUpdatedAt() {
		return updatedAt;
	}

	public void setUpdatedAt(java.sql.Timestamp value) {
		this.updatedAt = value;
	}

	public String getUpdatedByName() {
		return updatedByName;
	}

	public void setUpdatedByName(String value) {
		this.updatedByName = value;
	}

	public long getVersion() {
		return version;
	}

	public void setVersion(long value) {
		this.version = value;
	}

	public java.util.List<TagInfo> getTags() {
		return tags;
	}

	public void setTags(java.util.List<TagInfo> value) {
		this.tags = value;
	}

	public java.util.List<WordInfo> getRelations() {
		return relations;
	}

	public void setRelations(java.util.List<WordInfo> value) {
		this.relations = value;
	}
}

package dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import model.WordHistoryInfo;
import util.DBConnection;

/** 更新前のwordsと関連情報を同一トランザクション内で保存する。 */
public class HistoryDAO {
	public void snapshot(Connection c, long wordId, long editor, String comment) throws SQLException {
		long historyId = SqlSupport.insert(c,
				"INSERT INTO word_history(word_id,word,reading,english_name,category_id,summary,content,internal_usage,notes,version,edited_by,edit_comment) SELECT id,word,reading,english_name,category_id,summary,content,internal_usage,notes,version,?,? FROM words WHERE id=?",
				editor, comment, wordId);
		SqlSupport.update(c,
				"INSERT INTO word_history_tags(history_id,tag_id,tag_name) SELECT ?,t.id,t.tag_name FROM tags t JOIN word_tags wt ON wt.tag_id=t.id WHERE wt.word_id=?",
				historyId, wordId);
		SqlSupport.update(c,
				"INSERT INTO word_history_relations(history_id,related_word_id,related_word_name) SELECT ?,w.id,w.word FROM words w JOIN word_relations r ON r.related_word_id=w.id WHERE r.word_id=?",
				historyId, wordId);
	}

	public List<WordHistoryInfo> findPage(long wordId, int page) throws SQLException {
		try (Connection c = DBConnection.getConnection()) {
			List<WordHistoryInfo> list = SqlSupport.query(c,
					"SELECT h.*,c.category_name,u.user_name FROM word_history h JOIN categories c ON c.id=h.category_id JOIN users u ON u.id=h.edited_by JOIN words w ON w.id=h.word_id WHERE h.word_id=? AND w.deleted_at IS NULL ORDER BY h.id DESC LIMIT 20 OFFSET ?",
					rs -> {
						WordHistoryInfo h = new WordHistoryInfo();
						h.setId(rs.getLong("id"));
						h.setWordId(rs.getLong("word_id"));
						h.setWord(rs.getString("word"));
						h.setReading(rs.getString("reading"));
						h.setEnglishName(rs.getString("english_name"));
						h.setCategoryName(rs.getString("category_name"));
						h.setSummary(rs.getString("summary"));
						h.setContent(rs.getString("content"));
						h.setInternalUsage(rs.getString("internal_usage"));
						h.setNotes(rs.getString("notes"));
						h.setVersion(rs.getLong("version"));
						h.setEditedByName(rs.getString("user_name"));
						h.setEditComment(rs.getString("edit_comment"));
						h.setEditedAt(rs.getTimestamp("edited_at"));
						return h;
					}, wordId, (page - 1) * 20);
			for (WordHistoryInfo h : list) {
				h.setTagsText(String.join(" / ",
						SqlSupport.query(c,
								"SELECT tag_name FROM word_history_tags WHERE history_id=? ORDER BY tag_name",
								rs -> rs.getString(1), h.getId())));
				h.setRelationsText(String.join(" / ", SqlSupport.query(c,
						"SELECT related_word_name FROM word_history_relations WHERE history_id=? ORDER BY related_word_name",
						rs -> rs.getString(1), h.getId())));
			}
			return list;
		}
	}
}

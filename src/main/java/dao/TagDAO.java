package dao;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

import model.TagInfo;
import util.DBConnection;

/** タグ表示と記事への割当を扱う。保存では呼出し元と同じConnectionを使用する。 */
public class TagDAO {
	public List<TagInfo> findAll() throws SQLException {
		try (Connection c = DBConnection.getConnection()) {
			return SqlSupport.query(c, "SELECT id,tag_name FROM tags ORDER BY tag_name", TagDAO::map);
		}
	}

	static TagInfo map(ResultSet rs) throws SQLException {
		TagInfo t = new TagInfo();
		t.setId(rs.getLong("id"));
		t.setTagName(rs.getString("tag_name"));
		return t;
	}

	public List<TagInfo> findByWordId(Connection c, long id) throws SQLException {
		return SqlSupport.query(c,
				"SELECT t.id,t.tag_name FROM tags t JOIN word_tags wt ON wt.tag_id=t.id WHERE wt.word_id=? ORDER BY t.tag_name",
				TagDAO::map, id);
	}

	public void replace(Connection c, long wordId, List<String> tags) throws SQLException {
		SqlSupport.update(c, "DELETE FROM word_tags WHERE word_id=?", wordId);
		for (String name : tags) {
			// 同時登録でもタグ名の一意制約を利用して同じタグへ集約する。
			SqlSupport.update(c,
					"INSERT INTO tags(tag_name) VALUES(?) ON DUPLICATE KEY UPDATE tag_name=VALUES(tag_name)", name);
			SqlSupport.update(c, "INSERT IGNORE INTO word_tags(word_id,tag_id) SELECT ?,id FROM tags WHERE tag_name=?",
					wordId, name);
		}
	}
}

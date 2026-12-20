package dao;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import model.WordInfo;
import util.DBConnection;

/** words検索と保存。削除済み記事を公開検索・詳細から除外する。 */
public class WordDAO {
	private static final String SELECT = "SELECT w.*,c.category_name,u.user_name AS updated_by_name FROM words w JOIN categories c ON c.id=w.category_id JOIN users u ON u.id=w.updated_by ";

	public static WordInfo map(ResultSet rs) throws SQLException {
		WordInfo w = new WordInfo();
		w.setId(rs.getLong("id"));
		w.setWord(rs.getString("word"));
		w.setReading(rs.getString("reading"));
		w.setEnglishName(rs.getString("english_name"));
		w.setCategoryId(rs.getLong("category_id"));
		w.setCategoryName(rs.getString("category_name"));
		w.setSummary(rs.getString("summary"));
		w.setContent(rs.getString("content"));
		w.setInternalUsage(rs.getString("internal_usage"));
		w.setNotes(rs.getString("notes"));
		w.setCreatedBy(rs.getLong("created_by"));
		w.setUpdatedBy(rs.getLong("updated_by"));
		w.setCreatedAt(rs.getTimestamp("created_at"));
		w.setUpdatedAt(rs.getTimestamp("updated_at"));
		w.setUpdatedByName(rs.getString("updated_by_name"));
		w.setVersion(rs.getLong("version"));
		return w;
	}

	public WordInfo findOne(long id) throws SQLException {
		try (Connection c = DBConnection.getConnection()) {
			return findOne(c, id);
		}
	}

	public WordInfo findOne(Connection c, long id) throws SQLException {
		List<WordInfo> rows = SqlSupport.query(c, SELECT + "WHERE w.id=? AND w.deleted_at IS NULL", WordDAO::map, id);
		if (rows.isEmpty())
			return null;
		WordInfo w = rows.get(0);
		w.setTags(new TagDAO().findByWordId(c, id));
		w.setRelations(SqlSupport.query(c, SELECT
				+ "JOIN word_relations r ON r.related_word_id=w.id WHERE r.word_id=? AND w.deleted_at IS NULL ORDER BY w.word",
				WordDAO::map, id));
		return w;
	}

	/** キーワードごとはAND、項目間はOR。LIKEの%、_、!を文字として扱う。 */
	private String conditions(String q, long category, long tag, List<Object> args) {
		StringBuilder where = new StringBuilder(" WHERE w.deleted_at IS NULL");
		if (category > 0) {
			where.append(" AND w.category_id=?");
			args.add(category);
		}
		if (tag > 0) {
			where.append(" AND EXISTS(SELECT 1 FROM word_tags wt WHERE wt.word_id=w.id AND wt.tag_id=?)");
			args.add(tag);
		}
		if (!q.isEmpty())
			for (String token : q.split(" +")) {
				String value = "%" + token.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
				String reading = "%" + util.FormValueNormalizer.reading(token).replace("!", "!!").replace("%", "!%")
						.replace("_", "!_") + "%";
				where.append(
						" AND (w.word LIKE ? ESCAPE '!' OR w.reading LIKE ? ESCAPE '!' OR w.english_name LIKE ? ESCAPE '!' OR w.summary LIKE ? ESCAPE '!' OR w.content LIKE ? ESCAPE '!' OR EXISTS(SELECT 1 FROM word_tags wt JOIN tags t ON t.id=wt.tag_id WHERE wt.word_id=w.id AND t.tag_name LIKE ? ESCAPE '!'))");
				Collections.addAll(args, value, reading, value, value, value, value);
			}
		return where.toString();
	}

	public List<WordInfo> findPage(String q, long category, long tag, int page, int size) throws SQLException {
		List<Object> args = new ArrayList<>();
		String where = conditions(q, category, tag, args);
		args.add(size);
		args.add((page - 1) * size);
		try (Connection c = DBConnection.getConnection()) {
			return SqlSupport.query(c, SELECT + where + " ORDER BY w.updated_at DESC,w.id DESC LIMIT ? OFFSET ?",
					WordDAO::map, args.toArray());
		}
	}

	public long count(String q, long category, long tag) throws SQLException {
		List<Object> args = new ArrayList<>();
		String where = conditions(q, category, tag, args);
		try (Connection c = DBConnection.getConnection()) {
			return SqlSupport.query(c, "SELECT COUNT(*) FROM words w" + where, rs -> rs.getLong(1), args.toArray())
					.get(0);
		}
	}

	/** 関連用語フォームの選択肢。削除済み記事は選択させない。 */
	public List<WordInfo> findAll() throws SQLException {
		try (Connection c = DBConnection.getConnection()) {
			return SqlSupport.query(c, SELECT + "WHERE w.deleted_at IS NULL ORDER BY w.word", WordDAO::map);
		}
	}

	public long insertOne(Connection c, WordInfo w, long userId) throws SQLException {
		return SqlSupport.insert(c,
				"INSERT INTO words(word,reading,english_name,category_id,summary,content,internal_usage,notes,created_by,updated_by) VALUES(?,?,?,?,?,?,?,?,?,?)",
				w.getWord(), w.getReading(), w.getEnglishName(), w.getCategoryId(), w.getSummary(), w.getContent(),
				w.getInternalUsage(), w.getNotes(), userId, userId);
	}

	public void updateOne(Connection c, WordInfo w, long userId) throws SQLException {
		int n = SqlSupport.update(c,
				"UPDATE words SET word=?,reading=?,english_name=?,category_id=?,summary=?,content=?,internal_usage=?,notes=?,updated_by=?,updated_at=CURRENT_TIMESTAMP,version=version+1 WHERE id=? AND version=? AND deleted_at IS NULL",
				w.getWord(), w.getReading(), w.getEnglishName(), w.getCategoryId(), w.getSummary(), w.getContent(),
				w.getInternalUsage(), w.getNotes(), userId, w.getId(), w.getVersion());
		if (n != 1)
			throw new IllegalArgumentException("他の利用者が更新しました。最新の内容を開き直してください。");
	}

	public boolean deleteOne(long id, long version, long userId) throws SQLException {
		try (Connection c = DBConnection.getConnection()) {
			return SqlSupport.update(c,
					"UPDATE words SET deleted_at=CURRENT_TIMESTAMP,deleted_by=?,version=version+1 WHERE id=? AND version=? AND deleted_at IS NULL",
					userId, id, version) == 1;
		}
	}
}

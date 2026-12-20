package dao;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

import model.CommentInfo;
import util.DBConnection;

/** commentsの投稿・公開表示・管理者確認。削除済み用語のコメントは表示件数から除外する。 */
public class CommentDAO {
	private static final String SELECT = "SELECT c.*,w.word,u.user_name,a.user_name AS checked_by_name FROM comments c JOIN words w ON w.id=c.word_id JOIN users u ON u.id=c.user_id LEFT JOIN users a ON a.id=c.checked_by WHERE w.deleted_at IS NULL ";

	private static CommentInfo map(ResultSet rs) throws SQLException {
		CommentInfo x = new CommentInfo();
		x.setId(rs.getLong("id"));
		x.setWordId(rs.getLong("word_id"));
		x.setUserId(rs.getLong("user_id"));
		x.setWord(rs.getString("word"));
		x.setUserName(rs.getString("user_name"));
		x.setComment(rs.getString("comment"));
		x.setAdminChecked(rs.getBoolean("admin_checked"));
		x.setCheckedAt(rs.getTimestamp("checked_at"));
		x.setCheckedByName(rs.getString("checked_by_name"));
		x.setCreatedAt(rs.getTimestamp("created_at"));
		return x;
	}

	public boolean insert(long wordId, long userId, String comment) throws SQLException {
		try (Connection c = DBConnection.getConnection()) {
			return SqlSupport.update(c,
					"INSERT INTO comments(word_id,user_id,comment,admin_checked) SELECT id,?,?,FALSE FROM words WHERE id=? AND deleted_at IS NULL",
					userId, comment, wordId) == 1;
		}
	}

	public List<CommentInfo> findByWordId(long id, int page) throws SQLException {
		try (Connection c = DBConnection.getConnection()) {
			return SqlSupport.query(c,
					SELECT + "AND c.word_id=? ORDER BY c.created_at DESC,c.id DESC LIMIT 20 OFFSET ?", CommentDAO::map,
					id, (page - 1) * 20);
		}
	}

	public List<CommentInfo> findLatest(int page) throws SQLException {
		return list(false, page);
	}

	public List<CommentInfo> findUnchecked(int page) throws SQLException {
		return list(true, page);
	}

	private List<CommentInfo> list(boolean unchecked, int page) throws SQLException {
		try (Connection c = DBConnection.getConnection()) {
			return SqlSupport.query(c,
					SELECT + (unchecked ? "AND c.admin_checked=FALSE " : "")
							+ "ORDER BY c.admin_checked,c.created_at DESC,c.id DESC LIMIT 20 OFFSET ?",
					CommentDAO::map, (page - 1) * 20);
		}
	}

	public long countUnchecked() throws SQLException {
		try (Connection c = DBConnection.getConnection()) {
			return SqlSupport.query(c,
					"SELECT COUNT(*) FROM comments c JOIN words w ON w.id=c.word_id WHERE c.admin_checked=FALSE AND w.deleted_at IS NULL",
					rs -> rs.getLong(1)).get(0);
		}
	}

	public boolean markAsChecked(long id, long adminId) throws SQLException {
		try (Connection c = DBConnection.getConnection()) {
			// 最初に確認した管理者と日時を残し、再操作では上書きしない。
			return SqlSupport.update(c,
					"UPDATE comments c JOIN words w ON w.id=c.word_id SET c.admin_checked=TRUE,c.checked_at=CURRENT_TIMESTAMP,c.checked_by=? WHERE c.id=? AND c.admin_checked=FALSE AND w.deleted_at IS NULL",
					adminId, id) == 1;
		}
	}

	public boolean delete(long id) throws SQLException {
		try (Connection c = DBConnection.getConnection()) {
			return SqlSupport.update(c, "DELETE FROM comments WHERE id=?", id) == 1;
		}
	}
}

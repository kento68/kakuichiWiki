package model;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import dao.HistoryDAO;
import dao.SqlSupport;
import dao.TagDAO;
import dao.WordDAO;
import util.DBConnection;

/** 用語・タグ・関連用語・編集履歴を一括保存し、部分登録を防止する。 */
public class WordSaveLogic {
	public long save(WordInfo w, List<String> tags, List<Long> relations, String editComment, long userId)
			throws SQLException {
		try (Connection c = DBConnection.getConnection()) {
			c.setAutoCommit(false);
			try {
				WordDAO dao = new WordDAO();
				if (w.getId() > 0) {
					List<Long> versions = SqlSupport.query(c,
							"SELECT version FROM words WHERE id=? AND deleted_at IS NULL FOR UPDATE",
							rs -> rs.getLong(1), w.getId());
					if (versions.isEmpty())
						throw new IllegalArgumentException("用語が見つかりません。");
					if (versions.get(0) != w.getVersion())
						throw new IllegalArgumentException("他の利用者が更新しました。最新の内容を開き直してください。");
					new HistoryDAO().snapshot(c, w.getId(), userId, editComment);
					dao.updateOne(c, w, userId);
				} else
					w.setId(dao.insertOne(c, w, userId));
				new TagDAO().replace(c, w.getId(), tags);
				SqlSupport.update(c, "DELETE FROM word_relations WHERE word_id=?", w.getId());
				for (long related : relations) {
					if (related == w.getId())
						throw new IllegalArgumentException("自分自身は関連用語に指定できません。");
					// 関連先の削除と競合しないよう、存在確認中は共有ロックする。
					// 既存MariaDB 10.4とMySQL 8の両方で利用できる共有ロック構文を使用する。
					if (SqlSupport.query(c, "SELECT id FROM words WHERE id=? AND deleted_at IS NULL LOCK IN SHARE MODE",
							rs -> rs.getLong(1), related).isEmpty())
						throw new IllegalArgumentException("関連用語が削除されています。選択し直してください。");
					SqlSupport.update(c, "INSERT INTO word_relations(word_id,related_word_id) VALUES(?,?)", w.getId(),
							related);
				}
				c.commit();
				return w.getId();
			} catch (SQLException | RuntimeException e) {
				c.rollback();
				throw e;
			}
		}
	}
}

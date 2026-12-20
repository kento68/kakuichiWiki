package dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import model.CategoryInfo;
import util.DBConnection;

/** categoriesの表示・選択肢を取得するDAO。 */
public class CategoryDAO {
	/** カテゴリと公開用語を2回の検索で取得する。本文は読まず、削除済み用語は表示しない。 */
	public List<CategoryInfo> findNavigation() throws SQLException {
		try (Connection c = DBConnection.getConnection()) {
			List<CategoryInfo> categories = SqlSupport.query(c,
					"SELECT id,category_name FROM categories ORDER BY id", rs -> {
						CategoryInfo category = new CategoryInfo();
						category.setId(rs.getLong("id"));
						category.setCategoryName(rs.getString("category_name"));
						return category;
					});
			java.util.Map<Long, CategoryInfo> byId = new java.util.LinkedHashMap<>();
			for (CategoryInfo category : categories) byId.put(category.getId(), category);
			List<model.WordInfo> words = SqlSupport.query(c,
					"SELECT id,word,category_id FROM words WHERE deleted_at IS NULL ORDER BY reading,word,id", rs -> {
						model.WordInfo word = new model.WordInfo();
						word.setId(rs.getLong("id"));
						word.setWord(rs.getString("word"));
						word.setCategoryId(rs.getLong("category_id"));
						return word;
					});
			for (model.WordInfo word : words) {
				CategoryInfo category = byId.get(word.getCategoryId());
				if (category != null) category.getWords().add(word);
			}
			return categories;
		}
	}

	public List<CategoryInfo> findAll() throws SQLException {
		try (Connection c = DBConnection.getConnection()) {
			return SqlSupport.query(c, "SELECT id,category_name FROM categories ORDER BY id", rs -> {
				CategoryInfo x = new CategoryInfo();
				x.setId(rs.getLong("id"));
				x.setCategoryName(rs.getString("category_name"));
				return x;
			});
		}
	}
}

-- KakuichiWiki専用DB。既存の他業務DBには変更を加えない。
CREATE DATABASE IF NOT EXISTS kakuichiWiki CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE kakuichiWiki;

-- ユーザーは削除せず無効化し、過去の編集者・確認管理者を保持する。
CREATE TABLE users (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,
 login_id VARCHAR(40) NOT NULL UNIQUE,
 password VARCHAR(60) NOT NULL,
 user_name VARCHAR(80) NOT NULL,
 department VARCHAR(80) NOT NULL DEFAULT '',
 role ENUM('USER','ADMIN') NOT NULL DEFAULT 'USER',
 active BOOLEAN NOT NULL DEFAULT TRUE,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;
CREATE TABLE categories (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,
 category_name VARCHAR(80) NOT NULL UNIQUE
) ENGINE=InnoDB;
CREATE TABLE words (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,
 word VARCHAR(120) NOT NULL,
 reading VARCHAR(160) NOT NULL DEFAULT '',
 english_name VARCHAR(160) NOT NULL DEFAULT '',
 category_id BIGINT NOT NULL,
 summary VARCHAR(1000) NOT NULL,
 content TEXT NOT NULL,
 internal_usage TEXT NOT NULL,
 notes TEXT NOT NULL,
 created_by BIGINT NOT NULL,
 updated_by BIGINT NOT NULL,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 version BIGINT NOT NULL DEFAULT 1,
 deleted_at DATETIME NULL,
 deleted_by BIGINT NULL,
 FOREIGN KEY(category_id) REFERENCES categories(id),
 FOREIGN KEY(created_by) REFERENCES users(id),
 FOREIGN KEY(updated_by) REFERENCES users(id),
 FOREIGN KEY(deleted_by) REFERENCES users(id),
 INDEX ix_words_category(category_id,deleted_at,updated_at),
 INDEX ix_words_updated(deleted_at,updated_at)
) ENGINE=InnoDB;
CREATE TABLE tags (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,
 tag_name VARCHAR(40) NOT NULL UNIQUE
) ENGINE=InnoDB;
CREATE TABLE word_tags (
 word_id BIGINT NOT NULL,
 tag_id BIGINT NOT NULL,
 PRIMARY KEY(word_id,tag_id),
 FOREIGN KEY(word_id) REFERENCES words(id),
 FOREIGN KEY(tag_id) REFERENCES tags(id)
) ENGINE=InnoDB;
-- 関連元と関連先を別カラムとし、逆方向の行追加にも対応する。
CREATE TABLE word_relations (
 word_id BIGINT NOT NULL,
 related_word_id BIGINT NOT NULL,
 PRIMARY KEY(word_id,related_word_id),
 FOREIGN KEY(word_id) REFERENCES words(id),
 FOREIGN KEY(related_word_id) REFERENCES words(id),
 CHECK(word_id <> related_word_id)
) ENGINE=InnoDB;
CREATE TABLE comments (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,
 word_id BIGINT NOT NULL,
 user_id BIGINT NOT NULL,
 comment TEXT NOT NULL,
 admin_checked BOOLEAN NOT NULL DEFAULT FALSE,
 checked_at DATETIME NULL,
 checked_by BIGINT NULL,
 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 FOREIGN KEY(word_id) REFERENCES words(id),
 FOREIGN KEY(user_id) REFERENCES users(id),
 FOREIGN KEY(checked_by) REFERENCES users(id),
 INDEX ix_comments_word(word_id,created_at),
 INDEX ix_comments_unchecked(admin_checked,created_at),
 CHECK((admin_checked=FALSE AND checked_at IS NULL AND checked_by IS NULL)
    OR (admin_checked=TRUE AND checked_at IS NOT NULL AND checked_by IS NOT NULL))
) ENGINE=InnoDB;
-- 更新前のスナップショット。edited_by/edited_atは変更を実行した利用者・日時。
CREATE TABLE word_history (
 id BIGINT PRIMARY KEY AUTO_INCREMENT,
 word_id BIGINT NOT NULL,
 word VARCHAR(120) NOT NULL,
 reading VARCHAR(160) NOT NULL,
 english_name VARCHAR(160) NOT NULL,
 category_id BIGINT NOT NULL,
 summary VARCHAR(1000) NOT NULL,
 content TEXT NOT NULL,
 internal_usage TEXT NOT NULL,
 notes TEXT NOT NULL,
 version BIGINT NOT NULL,
 edited_by BIGINT NOT NULL,
 edit_comment VARCHAR(300) NOT NULL DEFAULT '',
 edited_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 FOREIGN KEY(word_id) REFERENCES words(id),
 FOREIGN KEY(category_id) REFERENCES categories(id),
 FOREIGN KEY(edited_by) REFERENCES users(id),
 UNIQUE(word_id,version)
) ENGINE=InnoDB;
CREATE TABLE word_history_tags (
 history_id BIGINT NOT NULL,
 tag_id BIGINT NOT NULL,
 tag_name VARCHAR(40) NOT NULL,
 PRIMARY KEY(history_id,tag_id),
 FOREIGN KEY(history_id) REFERENCES word_history(id),
 FOREIGN KEY(tag_id) REFERENCES tags(id)
) ENGINE=InnoDB;
CREATE TABLE word_history_relations (
 history_id BIGINT NOT NULL,
 related_word_id BIGINT NOT NULL,
 related_word_name VARCHAR(120) NOT NULL,
 PRIMARY KEY(history_id,related_word_id),
 FOREIGN KEY(history_id) REFERENCES word_history(id),
 FOREIGN KEY(related_word_id) REFERENCES words(id)
) ENGINE=InnoDB;

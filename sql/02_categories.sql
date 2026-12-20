-- 初期カテゴリだけを追加する。ユーザー・パスワードの固定初期値は配布しない。
USE kakuichiWiki;
INSERT INTO categories(category_name) VALUES
('生産管理'),('品質'),('成形'),('組立'),('設備'),('電気'),('PLC'),('システム'),('IT'),('安全'),('その他')
ON DUPLICATE KEY UPDATE category_name=VALUES(category_name);

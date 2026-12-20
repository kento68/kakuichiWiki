# Kakuichi Wiki

社内の用語・技術情報を共有するJava17 / Tomcat9 / JSP / Servlet / MySQLアプリケーション。

- 閲覧・検索・カテゴリ・タグ・関連記事・履歴・コメント閲覧はログイン不要。
- USERは用語登録・編集・コメント投稿が可能。
- ADMINはユーザー管理・用語削除・コメント確認・削除が可能。
- 未確認コメントは管理画面と共通ヘッダーへ表示し、確認者・確認日時を保存する。

## 導入

このPCでは既存環境へ組込み済み：[Kakuichi Wiki](http://localhost:8080/kakuichiWiki/)
初期ログイン情報の保存先・起動停止手順は[組込み記録](docs/runtime-integration.md)を参照。

[導入手順](docs/setup.md)を参照。SQL適用、初期管理者作成、TomcatのDataSource設定が必要。
既存の他プロジェクト・運用DBへの変更は行っていない。

## 資料

- [設計](docs/design.md)
- [作成ファイル一覧](docs/files.md)
- [他プロジェクトとの構成・記述の統一](docs/project-conventions.md)
- [検証結果](docs/verification.md)
- [依存ライブラリ](docs/third-party.md)

## ビルド・検証

プロジェクトルートで実行する。

```powershell
.\tools\build.ps1
.\tools\test.ps1
```

WAR出力先：build/kakuichiWiki.war

実行環境のパスが異なる場合はスクリプトの引数で指定する。
テストは独立したローカルMySQLを使用し、終了時に停止する。

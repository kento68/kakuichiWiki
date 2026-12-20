# KakuichiWiki 導入・動作確認手順

2026年10月7日に、このPCの既存Tomcat9・MariaDBへの組込みが完了しました。
現在の利用先・初期ログイン情報の保存先・復旧結果は [既存環境への組込み記録](runtime-integration.md) を参照してください。
以下の初期構築手順は新しい環境向けです。このPCでDB作成・初期管理者作成を再実行しないでください。

## 1. 実装構成
Java17 / Tomcat9 / Servlet 4.0 / JSP / JSTL 1.2 / MySQL 8系。
既存プロジェクトと同じ servlet・dao・model・util パッケージ、WEB-INF/view 配置。
DB名・Webコンテキストは kakuichiWiki、画面表示は Kakuichi Wiki。
公開閲覧、USERの登録編集コメント、ADMINの用語削除・ユーザー管理・コメント管理を実装した。
画像・PDF・Excel添付、リアルタイム通知はVer.2対象。

## 2. 保存場所
プロジェクトルート：.

- sql/01_schema.sql：テーブル・外部キー・索引
- sql/02_categories.sql：初期カテゴリ
- src/main/java/model：Model、LoginLogic、WordSaveLogic
- src/main/java/dao：JDBC処理。SqlSupportはPreparedStatementの共通処理
- src/main/java/servlet：公開・更新・管理画面のServlet
- src/main/java/filter：UTF-8、認証、ADMIN、CSRF、通知
- src/main/java/util：入力検証、JNDI、BCrypt、CSRF、初期管理者SQL生成
- src/main/webapp/WEB-INF/view：JSP
- src/main/webapp/WEB-INF/web.xml：URL・Filter・セッション設定
- src/main/webapp/css/style.css / js/form-validation.js：表示と入力補助
- config/context.xml.example：Tomcat用接続設定サンプル
- tools/build.ps1：Java・JSP検証、WAR作成
- tools/test.ps1 / tests/IntegrationCheck.java：独立MySQLとTomcatによるHTTP統合検証
- docs/verification.md：確認結果
- docs/third-party.md：使用ライブラリ
- docs/files.md：作成ファイル一覧

## 3. DB作成
MySQL 8.0.16以上を想定（CHECK制約を含む）。検証環境はMySQL 8.1.0。
新規DBに01_schema.sql、02_categories.sql、初期管理者SQLの順で適用する。
01_schema.sqlは既存テーブルを削除しない。テーブル作成済みなら再実行せず構造を確認する。

PowerShellでプロジェクトルートへ移動後、MySQLクライアントを起動する。
接続先・ポート・利用者は導入環境に合わせる。

    & '. Server 8.1\bin\mysql.exe' --default-character-set=utf8mb4 -u root -p

MySQLプロンプトで実行：

    SOURCE sql/01_schema.sql;
    SOURCE sql/02_categories.sql;

Wiki専用の接続ユーザーを作成し、アプリ実行時はkakuichiWiki.*にSELECT / INSERT / UPDATE / DELETEを付与する。
ユーザー作成・DDL用の管理者権限はアプリへ与えない。接続情報はTomcat側で管理する。

## 4. Eclipse・ビルド
既存 .project / .classpath / .settings は維持した。Eclipseでプロジェクトを更新（F5）し、Java17・Tomcat9を選択する。
必要なJARはWEB-INF/libへ配置済み。javax.servletはTomcatランタイムから参照する。

PowerShellから：

    .\tools\build.ps1

Java・Tomcat・Antの場所が異なる環境は -JavaHome / -TomcatHome / -AntHome を指定する。
AntはJSPの事前検証にのみ利用し、WARへ追加しない。
Java49ファイルとJSP16ファイルをコンパイルし、build/kakuichiWiki.warを生成する。

## 5. 初期管理者
固定パスワードは配布しない。通常のPowerShell端末から実行する。
Eclipseコンソール等System.console()を利用できない場所では実行しない。

    & '.' -cp 'build\classes;src\main\webapp\WEB-INF\lib\*' util.BootstrapAdmin 'sql/local-admin.sql'

ログインID・表示名・パスワード（2回）を対話入力する。
SQLにはBCryptハッシュのみを保存し、usersが空の場合だけ初期管理者を追加する。
MySQLから SOURCE sql/local-admin.sql; を実行後、ローカルSQLを安全に保管または削除する。
ログインIDは半角英数字、パスワードは12文字以上かつUTF-8で72バイト以内。パスワードの自動半角化はしない。

## 6. TomcatのDataSource
共通クラスローダーからJDBCドライバーを参照できるよう、WEB-INF/lib/mysql-connector-j-8.2.0.jarと同じ版をTomcatのlibへ配置する。
同じドライバーがある場合は重複追加しない。共通libへ追加した場合はTomcatを再起動する。

config/context.xml.exampleを参考に、使用するTomcatのconf/Catalina/localhost/kakuichiWiki.xmlへ設定する。
URL、username、passwordは利用環境へ置き換える。パスワード内のXML特殊文字はエスケープする。
JNDI名はjdbc/kakuichiWiki。接続先DB名の大文字小文字にも注意する。

Eclipse管理のTomcatでは、実際のCATALINA_BASEとServers側の設定を確認する。
Eclipseが管理するContextへ同じResourceを設定し、同一アプリのContextを二重登録しない。
HTTPS公開時はセッションCookieにSecureを設定し、TLS終端・プロキシ構成と合わせる。

## 7. 起動
EclipseでTomcat9へプロジェクトを追加するか、WARをTomcatへ配置する。
アクセス例：http://localhost:8080/kakuichiWiki/
閲覧にログインは不要。初期管理者でログインし、管理者ページから利用者を追加する。
一般利用者はUSER、管理者はADMIN。無効化は既存セッションの次回アクセスにも反映する。
最後の有効なADMINの無効化・USERへの変更は拒否する。

## 8. 入力・検索・保存の仕様
- 全角英数字・記号・空白を半角へ変換し、前後空白を除去する。
- 読み方はひらがなもカタカナへ変換し、半角カタカナへ統一する。
- 名前・部署名は日本語を許可し、空白は半角1つに整理する。
- 本文・コメントの改行は保持する。HTML入力は受け付けない。
- < > " ' バッククォート、バックスラッシュ、; & |、制御文字、補助平面文字（絵文字等）は拒否する。
- タグはカンマ区切りで20個まで。関連用語は選択して追加し、ID欄で30件まで指定する。
- 用語名・カテゴリ・概要・本文は必須。任意テキストの空欄は空文字で保存する。
- 検索は複数語AND、検索対象項目間OR。%と_も文字として検索し、空欄は全件一覧。
- 保存成功後はリダイレクト。エラー時はパスワード以外の入力を保持する。
- 編集前の記事・タグ・関連用語を同一トランザクションで履歴保存する。
- 版番号が古い編集は拒否する。入力内容を確認し、別タブ等で最新版を取得して再編集する。
- 用語削除は論理削除。検索・詳細・通知から除外するが、DBの履歴は残す。
- コメント削除は物理削除。画面に確認メッセージを表示する。
- 確認済み処理は最初の確認者・確認日時を保存する。
- 一覧・コメント・履歴は20件ずつ表示。コメント・履歴の件数が20の倍数だと次ページが空になることがある。
- 通知はページ表示時に取得する。ADMIN専用/admin/comment-countも用意している。
- ログイン失敗は同一セッション5回で1分待機。公開先の要件に応じてプロキシ側のレート制限も併用できる。

## 9. 統合検証
ビルド後に .\tools\test.ps1 を実行する。
検証専用MySQLを127.0.0.1:13376で起動し、毎回新しいbuild/integration-*へデータを作成する。
ポート使用中なら中断し、実行後は検証MySQLを停止する。
既存DB・既存Tomcat・他プロジェクトへのデータ変更は行わない。
ログと作業用データはbuild配下に保持する。運用用DBとして使わない。

## 10. 起動・表示失敗の確認箇所
- Tomcat9・Java17が選択されているか。
- web.xmlと@WebServletで同じURLを二重定義していないか。
- JSTL API・実装、jBCryptがWEB-INF/libにあるか。
- jdbc/kakuichiWikiが設定されているか。
- JDBCドライバーがTomcat共通libから参照できるか。
- SQL適用、接続先、DB権限、DB名の大文字小文字が正しいか。

DB停止・設定不足時は一般利用者へ内部SQLや接続情報を表示せず、Tomcatログへ詳細を記録する。

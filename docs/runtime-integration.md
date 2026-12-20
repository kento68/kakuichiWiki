# 既存環境への組込み・DB復旧結果

2026年10月7日、DB停止・全体バックアップ・修復反映・再起動の承認を受けて実施。

## 利用先

- URL：http://localhost:8080/kakuichiWiki/
- ログインID：admin
- 初期パスワード：config/local/initial-admin.txt（アクセス制限済み）
- Tomcat：既存EclipseランタイムのTomcat9.0.70 / Java17
- CATALINA_HOME：.
- CATALINA_BASE：.
- DB：既存XAMPP MariaDB 10.4.28、localhost:3307
- DB名：kakuichiWiki、JNDI名：jdbc/kakuichiWiki
- 専用接続ユーザー：kakuichiWiki_app（SELECT / INSERT / UPDATE / DELETEのみ）

Windows上の既存DBはlower_case_table_names=1のため、物理的なDB名はサーバー側で小文字化される。
プログラム・SQL・接続URLでは指定されたkakuichiWikiを維持。既存サーバー設定は変更していない。

## 復旧結果

1. mysql.dbの破損を確認し、元の3ファイルを保全。
2. コピー上で権限情報3件を保持した修復に成功。
3. 正常停止を要求。InnoDBは保存・終了したが、Ariaログエラーでプロセス終了処理が停止。
4. 接続受付停止を確認して全体退避し、225ファイルのSHA-256一致確認後、残存プロセスを終了。
5. 完全停止状態で再度DB全体とmy.iniをバックアップし、全ファイルのSHA-256を照合。
6. mysql.dbの3ファイルだけを修復済みコピーへ反映して再起動。
7. 復旧ファイルのAria識別情報をQUICK修復で現在のサーバーへ合わせた。
8. CHECK TABLE mysql.dbがOK、既存権限情報が3件あることを確認してWiki専用権限を追加。

他の業務テーブル・InnoDBデータ・Ariaログを削除・初期化していない。

## バックアップ

アクセス制限したconfig/local配下に保持。

- mysql-db-backup-20261007-085644：最初の修復前mysql.db
- mysql-db-recovery-copy：権限情報3件を復旧したコピー
- mariadb-full-backup-20261007-092241：正常終了処理が停止した時点の全体退避・ハッシュ確認
- mariadb-full-backup-20261007-092339：完全停止後の全体バックアップ・my.ini・sha256.txt
- server-backup-*：Tomcat設定変更前のserver.xml

古い共有権限の再反映を防ぐため、復旧スクリプトはrecovery.completedがあると再実行を拒否する。
通常運用に復旧スクリプトを使用しない。

## Tomcat登録と起動・停止

既存Contextを保持し、次の2ファイルへWikiのContextを1つずつ追加した。

- workspace/Servers/Tomcat9_Java17-config/server.xml
- workspace/.metadata/.plugins/org.eclipse.wst.server.core/tmp0/conf/server.xml

初回はWebルートsrc/main/webapp、クラスbuild/classesを直接参照した。
2026年10月7日、Eclipseのモジュール追加で同じパスのContextが重複したため、
tools/repair-wiki-tomcat-context.ps1でJNDI設定を保持して1つに統合した。
現在は他プロジェクトと同じ相対docBase=kakuichiWikiを使い、Eclipseがwtpwebappsへ公開する。
ソース変更後はEclipseで公開すること。旧手動登録スクリプトを再実行しない。
現在は起動スクリプトから起動したため、Eclipseが「停止中」と表示しても二重起動しない。
Eclipseから起動し直す場合は、他アプリの利用状況を確認して以下で共通Tomcatを停止し、8080番の解放後に操作する。

    .\tools\stop-existing-tomcat.ps1

同じ設定で起動する場合：

    .\tools\start-existing-tomcat.ps1

いずれも共通Tomcat全体が対象。Wikiだけの起動・停止ではない。
WikiはEclipseの「追加および除去」に登録済み。手動Contextを追加しない。
外部から設定ファイルを変更した場合はServersプロジェクトをF5で更新してから公開する。
設定同期時はContextが1つで、jdbc/kakuichiWikiが維持されていることを確認する。

## 実環境確認

tools/VerifyLiveWiki.javaで20項目成功。

- 専用ユーザーのDB接続、カテゴリ11件、初期管理者。
- MariaDB共有ロック、記事・タグ・履歴の保存更新と削除権限。
- 書込みテストのロールバック。テスト記事は残していない。
- トップ・一覧・検索・カテゴリ・CSS・JavaScriptのHTTP 200。
- 初期管理者ログイン。
- ダッシュボード・コメント管理・ユーザー管理・登録フォームのHTTP 200。
- 通知API、CSRF拒否、確認用セッションのログアウト。

## 残る別件のDBエラー

再起動ログには、今回の修復前から存在したInnoDBシステム領域のログシーケンス不整合が引き続き記録されている。
対象はspace=0、page=435。mysql.dbの修復とは別であり、その領域は今回変更していない。
Wikiの動作確認は成功しているが、既存DB全体の健全性を保証する結果ではない。
全体バックアップを保持し、既存業務DBについては別途整合性調査・復旧計画が必要。

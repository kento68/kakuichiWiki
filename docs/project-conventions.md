# 他プロジェクトとの構成・記述の統一

2026-10-07にuserMaster、dailyAssemblyWork、totalInventoryFlowManagementの実ファイルと比較した。

## 名前と階層

| 役割 | KakuichiWiki | 参考プロジェクトとの対応 |
| --- | --- | --- |
| Javaソース | src/main/java | 同じEclipse Dynamic Web Project構成 |
| 画面受付 | servlet/WordList.java、WordForm.java | UserList、UserForm、BaseWorkList、BaseWorkFormと同じ命名 |
| DB処理 | dao/WordDAO.java | UserDAO、BaseWorkDAOと同じDAO配置 |
| 画面・DB間の情報 | model/WordInfo.java | UserInfo、BaseWorkInfoと同じInfo命名 |
| 共通処理 | util/FormValueNormalizer.java、FormInputValidator.java | dailyAssemblyWorkの正規化・検証クラスと同じ名前・配置 |
| JSP | src/main/webapp/WEB-INF/view/wordlist.jsp、wordform.jsp | userlist.jsp、userform.jspと同じ小文字命名・配置 |
| ライブラリ | src/main/webapp/WEB-INF/lib | Webアプリ内に配置 |
| コンパイル出力 | build/classes | 参照先と同じEclipse出力先 |
| Eclipse設定 | .project、.classpath、.settings | Java17・Tomcat9の同じランタイム設定 |

既に一致しているファイル名と階層は移動していない。パッケージ、Modelのプロパティ名、JSPのrequest/session属性、SQLカラム名、既存URLの対応を維持した。

## コードの書き方

- Java49ファイルをEclipseのJava整形機能で整理。一行に連結していた文、getter/setter、try/catchなどを通常の複数行へ展開した。
- userMasterを参考に、タブ幅4のインデント、package/import後の空行、メソッド間の空行を統一した。
- ワイルドカードimportを使用型の明示importに変更し、java・javax・アプリ内クラスの順に整理した。
- ServletのHttpServletRequest/HttpServletResponse引数をrequest/responseへ統一。構文解析で該当引数の参照だけを変更した。
- 共通ServletのGET/POST処理、一覧検索、入力画面の属性受渡しについて、日本語コメントを補足した。既存コメントは保持した。
- `.settings/org.eclipse.jdt.core.prefs`へ整形設定を保存した。
- build.ps1とtest.ps1のTomcat既定パスを、実際にEclipseで使用するTomcat9へ揃えた。
- 実環境起動時、Eclipse生成のCATALINA_BASEにlogging.propertiesがなく設定エラーが出ることを確認。start-existing-tomcat.ps1で、専用設定がなければTomcat9標準のログ設定を使用するよう修正した。

## Wiki固有の既存構成

他プロジェクトの仕様をそのままコピーすると挙動が変わるため、次の既存構成は維持した。

- URLはweb.xmlで一元管理し、@WebServletとの二重登録を行わない。
- BaseServletのdoGet/doPostから画面ごとのget/postへ委譲する。CSRF検査・例外応答を共通化しているため、この継承関係を変更しない。
- filter配下に文字コード、ログイン、管理者権限、CSRF、通知の共通処理を置く。
- DB接続はWiki専用JNDIを使用。既存の別業務DBの接続先・認証方式へ変更しない。
- 記事・タグ・関連・編集履歴の保存はWordSaveLogicのトランザクションを維持する。
- トップ画面はTopとWEB-INF/view/top.jspで処理する。既存URLを変えるためだけのindex.jsp追加は行わない。

## 確認結果

- Java17：49ファイルのコンパイル成功。
- 実際のTomcat9.0.70：16 JSPの変換・生成Javaのコンパイル成功。
- WAR生成成功：build/kakuichiWiki.war。
- web.xmlの19 Servletクラスを照合し、URL重複なし。jakarta.servlet importおよび@WebServletとの二重定義なし。
- 実環境では停止していたTomcat9を既存設定で起動し、Excelから登録済みの62記事すべてでHTTP 200・タイトル・出典表示を確認した。
- 独立MySQL8.1・Tomcat9.0.70で統合テスト79項目成功。
- 検証ログ：build/integration-d8ed8170c6bd45cea5a11dae6aaf626f/integration.log。
- 重複ログインIDを拒否する試験では意図的なSQL例外ログが出る。テストの失敗ではない。
- 検証用Tomcat停止時のJDBC解除警告はTomcat自身が解除している。終了コードは0。

今回のコード整理でDBのスキーマや登録済み記事を変更していない。既存MariaDBの不整合調査・隔離再構築は別件であり、本番DBの修復完了を意味しない。

# KakuichiWiki 基本設計（既存プロジェクト準拠）

## 1. 今回の範囲

STEP1～STEP6で整理した構成・命名設計。2026年10月6日の追加依頼によりJava・JSP・SQLを実装済み。
導入手順はsetup.md、確認結果はverification.md、作成ファイルの一覧はfiles.mdを参照する。
ユーザーの「他のプロジェクト構成と同じにする」という指示に合わせ、初期案のパッケージ・クラス・JSP名を変更する。
プロジェクト名・Webアプリ名・DB名は `kakuichiWiki`、画面名は `Kakuichi Wiki` を維持する。

## 2. 確認した既存構成と採用方針

参照元は同じEclipseワークスペースの `userMaster`、`dailyAssemblyWork`、`totalInventoryFlowManagement`。

| 項目 | 既存構成 | KakuichiWikiで採用する構成 |
|---|---|---|
| Javaパッケージ | servlet / dao / model / util | 同じ直下パッケージ。権限制御用filterを追加 |
| Servlet名 | Login / Logout / UserList / UserForm | 接尾辞Servletを付けず、WordList / WordForm等 |
| データModel | UserInfo / BaseWorkInfo等 | WordInfo / CategoryInfo / CommentInfo等 |
| ログイン状態 | model.User、sessionのloginUser | 同じ。パスワード・ハッシュはsessionに保持しない |
| 処理クラス | model.LoginLogic | LoginLogic / WordSaveLogic |
| DAO | UserDAO等 | UserDAO / WordDAO等 |
| JSP | WEB-INF/view、userlist.jsp / userform.jsp | 同じ配置、小文字ファイル名 |
| 登録・編集 | UserFormで共通処理 | WordFormとwordform.jspで新規・編集を共通化 |
| 入力正規化 | util.FormValueNormalizer | 同名クラス。Wikiの項目ごとに処理を定義 |
| 入力検証 | util.FormInputValidator | 同名クラス |
| DB接続 | JNDI DataSource | Wiki専用DataSource。接続先はkakuichiWiki |
| Servlet API | javax.servlet | javax.servletを維持 |

元の `com.kakuichi.wiki` は今回の構成統一指示に従い、直下の `servlet` 等へ変更する。
参照先アプリのユーザーDB、PIN認証、共通ユーザーログインは流用しない。Wikiは専用usersとBCrypt認証を使用する。
URLは元のWiki要件の小文字パスを維持し、Javaクラス名との対応はweb.xmlで定義する。
URLマッピングはweb.xmlに統一し、同じServletに@WebServletを併記しない。

## 3. プログラムのつながり

```text
ブラウザ
  → EncodingFilter / LoginFilter / AdminFilter / CsrfFilter
  → Servlet
  → 必要なLogic（model）
  → DAO → JNDI DataSource → MySQL kakuichiWiki
  → request属性 → WEB-INF/viewのJSP → ブラウザ
```

一覧・詳細取得はServletからDAOを呼ぶ。
複数テーブル更新はWordSaveLogicでまとめ、同じConnectionをDAOへ渡してトランザクションを保証する。
Connectionはリクエスト間で共有しない。JSPからDAOを呼ばない。

## 4. 作成予定フォルダ・ファイル

```text
kakuichiWiki/
├─ docs/
│  ├─ design.md
│  └─ setup.md
├─ sql/
│  ├─ 01_schema.sql
│  └─ 02_categories.sql
├─ src/main/java/
│  ├─ servlet/
│  │  ├─ Top.java
│  │  ├─ WordList.java
│  │  ├─ WordDetail.java
│  │  ├─ WordForm.java
│  │  ├─ Search.java
│  │  ├─ CategoryList.java
│  │  ├─ TagList.java
│  │  ├─ Login.java
│  │  ├─ Logout.java
│  │  ├─ HistoryList.java
│  │  ├─ CommentForm.java
│  │  ├─ Admin.java
│  │  ├─ AdminCommentList.java
│  │  ├─ AdminCommentCheck.java
│  │  ├─ AdminCommentDelete.java
│  │  ├─ AdminCommentCount.java
│  │  ├─ WordDelete.java
│  │  ├─ UserList.java
│  │  └─ UserForm.java
│  ├─ model/
│  │  ├─ User.java
│  │  ├─ UserInfo.java
│  │  ├─ WordInfo.java
│  │  ├─ CategoryInfo.java
│  │  ├─ TagInfo.java
│  │  ├─ CommentInfo.java
│  │  ├─ WordHistoryInfo.java
│  │  ├─ LoginLogic.java
│  │  └─ WordSaveLogic.java
│  ├─ dao/
│  │  ├─ UserDAO.java
│  │  ├─ WordDAO.java
│  │  ├─ CategoryDAO.java
│  │  ├─ TagDAO.java
│  │  ├─ CommentDAO.java
│  │  └─ HistoryDAO.java
│  ├─ filter/
│  │  ├─ EncodingFilter.java
│  │  ├─ LoginFilter.java
│  │  ├─ AdminFilter.java
│  │  ├─ CsrfFilter.java
│  │  └─ HeaderNotificationFilter.java
│  └─ util/
│     ├─ DBConnection.java
│     ├─ FormValueNormalizer.java
│     ├─ FormInputValidator.java
│     ├─ PasswordUtil.java
│     └─ CsrfTokenUtil.java
└─ src/main/webapp/
   ├─ META-INF/MANIFEST.MF
   ├─ css/style.css
   ├─ js/form-validation.js
   └─ WEB-INF/
      ├─ web.xml
      ├─ lib/
      └─ view/
         ├─ top.jsp
         ├─ wordlist.jsp
         ├─ worddetail.jsp
         ├─ wordform.jsp
         ├─ searchresult.jsp
         ├─ categorylist.jsp
         ├─ taglist.jsp
         ├─ historylist.jsp
         ├─ login.jsp
         ├─ admin.jsp
         ├─ admincommentlist.jsp
         ├─ userlist.jsp
         ├─ userform.jsp
         ├─ header.jsp
         ├─ footer.jsp
         └─ error.jsp
```

実装ファイルの一覧はfiles.mdを参照。既存のEclipse設定とMANIFEST.MFは変更していない。
管理者Servletも既存アプリに合わせservletパッケージへ配置し、URLの/admin以下で権限制御する。
Wikiは公開閲覧を行うため、既存アプリのログイン用index.jspを入口にする方式は採用せず、Topで開始する。

## 5. 画面・URL・Servlet

URLはコンテキストルート `/kakuichiWiki` を除いた表記。

| URL | Servlet | JSP | 権限・処理 |
|---|---|---|---|
| / | Top | top.jsp | 全員、最近更新された用語・検索・カテゴリ |
| /words | WordList | wordlist.jsp | 全員、ページ分割一覧 |
| /word?id=10 | WordDetail | worddetail.jsp | 全員、記事・関連用語・コメント |
| /search?q=MRP | Search | searchresult.jsp | 全員、LIKE検索 |
| /category、/category?id=3 | CategoryList | categorylist.jsp | 全員、カテゴリ一覧・絞り込み |
| /tag?id=5 | TagList | taglist.jsp | 全員、タグ別一覧 |
| /login | Login | login.jsp | GET表示、POST認証 |
| /logout | Logout | なし | POST、session破棄 |
| /word/create | WordForm | wordform.jsp | USER・ADMIN、GET表示・POST登録 |
| /word/edit?id=10 | WordForm | wordform.jsp | USER・ADMIN、GET表示・POST更新 |
| /history?wordId=10 | HistoryList | historylist.jsp | 全員、変更前の内容・編集操作情報 |
| /comment | CommentForm | なし | USER・ADMIN、POST投稿 |
| /admin | Admin | admin.jsp | ADMIN、ダッシュボード |
| /admin/comments | AdminCommentList | admincommentlist.jsp | ADMIN、未確認優先一覧 |
| /admin/comment/check | AdminCommentCheck | なし | ADMIN、POST確認済み処理 |
| /admin/comment/delete | AdminCommentDelete | なし | ADMIN、POST削除 |
| /admin/comment-count | AdminCommentCount | JSON | ADMIN、GET未確認件数 |
| /admin/word/delete | WordDelete | なし | ADMIN、POST論理削除 |
| /admin/users | UserList | userlist.jsp | ADMIN、ユーザー一覧 |
| /admin/user/form | UserForm | userform.jsp | ADMIN、GETフォーム・POST登録更新 |

WordFormはServletパスから新規・編集を識別する。新規URLへIDを送っても編集操作に切り替えない。
トップはコンテキストルート用の空文字マッピングとし、静的ファイル配信を維持する。
LoginFilterは更新機能、AdminFilterは `/admin` と `/admin/*` を保護する。
未ログインの保護ページアクセスはログインへ、USERによる管理画面アクセスは403とする。

## 6. request・session・フォーム

既存の命名に合わせ、一覧はwordlist、入力用Modelはwordinfo、通知はmsg、エラーはerrを基本とする。
ログイン利用者はsession.loginUser、CSRFトークンはsession.csrfToken。
form actionはコンテキストルートを付け、上記URLに統一する。
GETは表示・検索、POSTは登録・更新・削除。成功後はリダイレクトする。
入力エラー時はパスワード以外を保持し、フォームへforwardする。

## 7. DB構成・整合性

元の要件にあるusers、words、categories、comments、word_history、tags、word_tags、word_relationsを使用する。
カラム名も元要件を維持し、JavaのWordInfo等の命名に合わせるためにDBカラムを改名しない。
ユーザー無効化用users.active、用語同時編集検出用words.version、論理削除用words.deleted_at/deleted_byを追加した。
変更前タグ・関連用語も履歴に残すため、word_history.versionとword_history_tags / word_history_relationsを追加した。
これらの追加理由は、過去の投稿者保持、更新競合防止、編集前の内容の完全な記録である。
詳細な型・長さ・索引・外部キーはsql/01_schema.sqlに定義した。

WordSaveLogicは変更前の記事・タグ・関連用語を履歴保存し、現在値の更新と同じトランザクションで確定する。
版番号不一致は競合エラーとし、後の編集で先の編集を上書きしない。
DAOの一般的なメソッド名はfindAll / findOne / findPage / insertOne / updateOne等に合わせる。
CommentDAOのみ元要件のinsert / findByWordId / findLatest / findUnchecked / countUnchecked / markAsChecked / deleteを維持する。

## 8. 管理者画面・通知

管理画面は未確認件数、未確認優先の最新コメント、コメント一覧・ユーザー管理へのリンクを表示する。
コメントには投稿者・用語・本文・投稿日時を表示し、確認済み操作・削除操作を付ける。
確認済みの行では確認者・確認日時も表示する。状態は色と文字の両方で識別する。

```text
ログイン利用者がコメント投稿
 → 入力・権限・CSRF・用語の存在確認
 → admin_checked=false、checked_at/checked_by=NULLで保存
 → ADMINの画面表示時に未確認件数を取得
 → header.jspとadmin.jspへ表示
 → 確認済みにする（POST）
 → ADMIN・CSRF確認
 → 未確認の行だけtrueへ更新し、確認日時・管理者IDを同時保存
 → 再表示して件数更新
```

確認済み行を再操作しても最初の確認者・日時を上書きしない。
HeaderNotificationFilterはADMINの画面表示のみ件数取得し、CSS・JavaScript等へのアクセスでDBを検索しない。
Ver.1はページ表示時に通知を更新し、定期fetchはVer.2とする。

## 9. 入力・認証・表示

FormValueNormalizerでtrim、全角英数字・記号・空白の半角化、項目に応じた空白整理を行う。
読み方は半角カタカナに統一する。本文・コメントの必要な改行は保持する。
FormInputValidatorで必須、長さ、数値ID、不正文字、制御文字等を検証する。
JavaScriptだけに依存せず、Servlet側でも保存前に検証する。
パスワードは自動trimや半角変換をせず、BCryptで検証する。平文やハッシュをセッション・画面・ログへ出さない。
ログイン成功時はセッションIDを更新し、CSRFトークンを再発行する。
SQLはPreparedStatementを使用し、HTMLはJSTLでエスケープする。
検索は用語名・読み方・英語名・概要・本文・タグに部分一致し、%と_は文字として検索できるようLIKEエスケープする。
空欄検索は一覧と同じ扱い。カテゴリ・タグIDは完全一致とし、キーワード条件とANDで組み合わせる。

## 10. 実装順序と確認

元のSTEP1～STEP21の順番を維持する。
設計 → SQL → Model → DAO → Servlet → JSP → CSS → ログイン → 検索 → 登録編集 → 履歴 → コメント → 管理画面 → 通知 → セキュリティ → 総合確認。
各STEPで新規作成ファイル、修正ファイル、絶対保存場所、変更理由、影響範囲、確認結果を示す。
Tomcat9・Java17でコンパイルし、JSPのコンパイル、URL重複、form action、権限、DBトランザクション、入力保持を確認する。
実装後にJava17・Tomcat9・独立したMySQLで検証した。結果と導入時の未設定項目はverification.mdに記録する。

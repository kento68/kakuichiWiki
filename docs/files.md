# 作成・変更ファイル一覧

保存先ルート：
.

## 既存ファイルの変更

- docs/design.md：既存プロジェクト準拠の設計に実装状況を反映。
- .project / .classpath / .settings / META-INF/MANIFEST.MF は変更なし。

## 新規ファイル

- README.md
- .gitignore
- docs/files.md
- docs/verification.md
- config/context.xml.example
- docs/setup.md
- docs/third-party.md
- sql/01_schema.sql
- sql/02_categories.sql
- src/main/java/dao/CategoryDAO.java
- src/main/java/dao/CommentDAO.java
- src/main/java/dao/HistoryDAO.java
- src/main/java/dao/SqlSupport.java
- src/main/java/dao/TagDAO.java
- src/main/java/dao/UserDAO.java
- src/main/java/dao/WordDAO.java
- src/main/java/filter/AdminFilter.java
- src/main/java/filter/CsrfFilter.java
- src/main/java/filter/EncodingFilter.java
- src/main/java/filter/HeaderNotificationFilter.java
- src/main/java/filter/LoginFilter.java
- src/main/java/model/CategoryInfo.java
- src/main/java/model/CommentInfo.java
- src/main/java/model/LoginLogic.java
- src/main/java/model/TagInfo.java
- src/main/java/model/User.java
- src/main/java/model/UserInfo.java
- src/main/java/model/WordHistoryInfo.java
- src/main/java/model/WordInfo.java
- src/main/java/model/WordSaveLogic.java
- src/main/java/servlet/Admin.java
- src/main/java/servlet/AdminCommentCheck.java
- src/main/java/servlet/AdminCommentCount.java
- src/main/java/servlet/AdminCommentDelete.java
- src/main/java/servlet/AdminCommentList.java
- src/main/java/servlet/BaseServlet.java
- src/main/java/servlet/CategoryList.java
- src/main/java/servlet/CommentForm.java
- src/main/java/servlet/HistoryList.java
- src/main/java/servlet/Login.java
- src/main/java/servlet/Logout.java
- src/main/java/servlet/Search.java
- src/main/java/servlet/TagList.java
- src/main/java/servlet/Top.java
- src/main/java/servlet/UserForm.java
- src/main/java/servlet/UserList.java
- src/main/java/servlet/WordDelete.java
- src/main/java/servlet/WordDetail.java
- src/main/java/servlet/WordForm.java
- src/main/java/servlet/WordList.java
- src/main/java/util/BootstrapAdmin.java
- src/main/java/util/CsrfTokenUtil.java
- src/main/java/util/DBConnection.java
- src/main/java/util/FormInputValidator.java
- src/main/java/util/FormValueNormalizer.java
- src/main/java/util/HttpError.java
- src/main/java/util/JdbcCleanupListener.java
- src/main/java/util/PasswordUtil.java
- src/main/webapp/css/style.css
- src/main/webapp/js/form-validation.js
- src/main/webapp/WEB-INF/lib/jbcrypt-0.4.jar
- src/main/webapp/WEB-INF/lib/jstl-api-1.2.jar
- src/main/webapp/WEB-INF/lib/jstl-impl-1.2.jar
- src/main/webapp/WEB-INF/lib/mysql-connector-j-8.2.0.jar
- src/main/webapp/WEB-INF/view/admin.jsp
- src/main/webapp/WEB-INF/view/admincommentlist.jsp
- src/main/webapp/WEB-INF/view/categorylist.jsp
- src/main/webapp/WEB-INF/view/error.jsp
- src/main/webapp/WEB-INF/view/footer.jsp
- src/main/webapp/WEB-INF/view/header.jsp
- src/main/webapp/WEB-INF/view/historylist.jsp
- src/main/webapp/WEB-INF/view/login.jsp
- src/main/webapp/WEB-INF/view/searchresult.jsp
- src/main/webapp/WEB-INF/view/taglist.jsp
- src/main/webapp/WEB-INF/view/top.jsp
- src/main/webapp/WEB-INF/view/userform.jsp
- src/main/webapp/WEB-INF/view/userlist.jsp
- src/main/webapp/WEB-INF/view/worddetail.jsp
- src/main/webapp/WEB-INF/view/wordform.jsp
- src/main/webapp/WEB-INF/view/wordlist.jsp
- src/main/webapp/WEB-INF/web.xml
- tests/IntegrationCheck.java
- tools/build.ps1
- tools/test.ps1

## 実装順と対象

| STEP | 主な新規ファイル・対象 |
|---|---|
| 7 SQL | sql/01_schema.sql、02_categories.sql |
| 8 Model | src/main/java/model/*Info.java、User.java |
| 9 DAO | src/main/java/dao/*.java、util/DBConnection.java |
| 10 Servlet | src/main/java/servlet/*.java、filter/*.java、WEB-INF/web.xml |
| 11 JSP | src/main/webapp/WEB-INF/view/*.jsp |
| 12 CSS | src/main/webapp/css/style.css |
| 13 ログイン | model/LoginLogic.java、servlet/Login.java・Logout.java、util/PasswordUtil.java |
| 14 検索 | dao/WordDAO.java、servlet/WordList.java・Search.java・CategoryList.java・TagList.java |
| 15 登録・編集 | servlet/WordForm.java、model/WordSaveLogic.java、util/FormValueNormalizer.java・FormInputValidator.java、js/form-validation.js |
| 16 履歴 | dao/HistoryDAO.java、servlet/HistoryList.java、view/historylist.jsp |
| 17 コメント | dao/CommentDAO.java、servlet/CommentForm.java、view/worddetail.jsp |
| 18 管理画面 | servlet/Admin*.java・UserList.java・UserForm.java・WordDelete.java、管理用JSP |
| 19 通知 | filter/HeaderNotificationFilter.java、servlet/AdminCommentCount.java、view/header.jsp |
| 20 セキュリティ | filter/*.java、util/CsrfTokenUtil.java、util/JdbcCleanupListener.java、入力検証 |
| 21 総合確認 | tests/IntegrationCheck.java、tools/build.ps1・test.ps1、docs/verification.md |

## 影響範囲

KakuichiWiki内の新規機能のみ。他プロジェクト・既存Tomcat設定・既存DBへの変更は行っていない。
build配下にはコンパイル結果、WAR、検証用DB・ログを作成。配布用WARに検証DBは含めない。

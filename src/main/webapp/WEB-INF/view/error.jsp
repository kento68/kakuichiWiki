<%@ page pageEncoding="UTF-8" %>
<%-- 各JSPの読込み文字コードを明示し、共通ヘッダーのinclude前に発生する文字化けを防ぐ。 --%>
<%@ include file="header.jsp" %>
<h1>処理を続けられませんでした</h1><c:if test="${empty err}"><p>アクセス権限、URL、画面の有効期限を確認してください。</p></c:if><p><a href="${ctx}/">トップへ戻る</a> ／ <a href="${ctx}/login">ログイン</a></p>
<%@ include file="footer.jsp" %>

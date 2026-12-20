<%@ page pageEncoding="UTF-8" %>
<%-- 各JSPの読込み文字コードを明示し、共通ヘッダーのinclude前に発生する文字化けを防ぐ。 --%>
<%@ include file="header.jsp" %>
<section class="login-panel"><p class="eyebrow">KAKUICHI WIKI</p><h1>ログイン</h1><p class="muted">用語の登録・編集・コメント投稿ができます。</p>
<%-- 認証用POST。パスワードは自動変換・再表示しない。 --%>
<form method="post" action="${ctx}/login"><input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>">
<label>ログインID<input name="loginId" required maxlength="40" pattern="[A-Za-z0-9]+" autocomplete="username" data-normalize value="<c:out value='${loginId}'/>"></label>
<label>パスワード<input type="password" name="password" required autocomplete="current-password"></label>
<button>ログイン</button></form><a href="${ctx}/">閲覧を続ける</a></section>
<%@ include file="footer.jsp" %>

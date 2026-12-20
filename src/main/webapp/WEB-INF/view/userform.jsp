<%@ page pageEncoding="UTF-8" %>
<%-- 各JSPの読込み文字コードを明示し、共通ヘッダーのinclude前に発生する文字化けを防ぐ。 --%>
<%@ include file="header.jsp" %>
<h1>ユーザー登録・編集</h1><form class="editor-form" method="post" action="${ctx}/admin/user/form" data-confirm="ユーザー情報を保存しますか？"><input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>">
<input type="hidden" name="id" value="<c:out value='${submitted ? param.id : (userinfo.id gt 0 ? userinfo.id : "")}'/>">
<label>ログインID <span class="required">必須</span><input name="loginId" maxlength="40" required pattern="[A-Za-z0-9]+" data-normalize value="<c:out value='${submitted ? param.loginId : userinfo.loginId}'/>"></label>
<label>名前 <span class="required">必須</span><input name="userName" maxlength="80" required  data-normalize value="<c:out value='${submitted ? param.userName : userinfo.userName}'/>"></label>
<label>部署<input name="department" maxlength="80"   data-normalize value="<c:out value='${submitted ? param.department : userinfo.department}'/>"></label>
<label>権限<select name="role" required><option value="USER" ${(submitted ? param.role : userinfo.role) eq 'USER' ? 'selected' : ''}>USER</option><option value="ADMIN" ${(submitted ? param.role : userinfo.role) eq 'ADMIN' ? 'selected' : ''}>ADMIN</option></select></label>
<label>状態<select name="active"><option value="true" ${(submitted ? param.active eq 'true' : userinfo.active) ? 'selected' : ''}>有効</option><option value="false" ${(submitted ? param.active eq 'false' : not userinfo.active) ? 'selected' : ''}>無効</option></select></label>
<label>パスワード<input type="password" name="password" autocomplete="new-password" minlength="12"></label><p class="muted">新規登録は必須。12文字以上、UTF-8で72バイト以内。編集時の空欄は変更なしです。</p>
<div class="actions"><button>保存する</button><a href="${ctx}/admin/users">一覧へ戻る</a></div></form>
<%@ include file="footer.jsp" %>

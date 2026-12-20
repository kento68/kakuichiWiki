<%@ page pageEncoding="UTF-8" %>
<%-- 各JSPの読込み文字コードを明示し、共通ヘッダーのinclude前に発生する文字化けを防ぐ。 --%>
<%@ include file="header.jsp" %>
<div class="section-heading"><h1>ユーザー管理</h1><a class="button" href="${ctx}/admin/user/form">ユーザーを登録</a></div>
<div class="table-scroll"><table><thead><tr><th>ログインID</th><th>名前</th><th>部署</th><th>権限</th><th>状態</th><th>操作</th></tr></thead><tbody>
<c:forEach var="x" items="${userlist}"><tr><td><c:out value="${x.loginId}"/></td><td><c:out value="${x.userName}"/></td><td><c:out value="${x.department}"/></td><td><c:out value="${x.role}"/></td><td>${x.active ? '有効' : '無効'}</td><td><a href="${ctx}/admin/user/form?id=${x.id}">編集</a></td></tr></c:forEach>
</tbody></table></div><p class="muted">退職などの場合は無効にします。過去の投稿・編集者情報は保持されます。</p>
<%@ include file="footer.jsp" %>

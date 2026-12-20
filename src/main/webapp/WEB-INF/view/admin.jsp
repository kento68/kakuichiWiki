<%@ page pageEncoding="UTF-8" %>
<%-- 各JSPの読込み文字コードを明示し、共通ヘッダーのinclude前に発生する文字化けを防ぐ。 --%>
<%@ include file="header.jsp" %>
<h1>管理者ダッシュボード</h1><section class="notification-panel"><p>未確認コメント</p><strong class="count"><c:out value="${uncheckedCount}"/>件</strong><a class="button" href="${ctx}/admin/comments?unchecked=true">コメントを確認</a></section>
<div class="actions"><a href="${ctx}/admin/comments">コメント一覧</a><a href="${ctx}/admin/users">ユーザー管理</a></div><h2>最新コメント</h2><c:if test="${empty commentlist}"><p class="empty">対象のコメントはありません。</p></c:if>
<c:forEach var="x" items="${commentlist}"><article class="comment">
<div class="section-heading"><span class="${x.adminChecked ? 'checked' : 'badge'}">${x.adminChecked ? '確認済み' : '未確認'}</span><small><fmt:formatDate value="${x.createdAt}" pattern="yyyy/MM/dd HH:mm"/></small></div>
<p>投稿者：<c:out value="${x.userName}"/> ／ 用語：<a href="${ctx}/word?id=${x.wordId}"><c:out value="${x.word}"/></a></p><p class="prose"><c:out value="${x.comment}"/></p>
<c:if test="${x.adminChecked}"><p class="muted">確認：<c:out value="${x.checkedByName}"/> ／ <fmt:formatDate value="${x.checkedAt}" pattern="yyyy/MM/dd HH:mm"/></p></c:if>
<div class="actions"><c:if test="${not x.adminChecked}"><form method="post" action="${ctx}/admin/comment/check"><input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>"><input type="hidden" name="id" value="${x.id}"><button>確認済みにする</button></form></c:if>
<form method="post" action="${ctx}/admin/comment/delete" data-confirm="このコメントを削除しますか？元に戻せません。"><input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>"><input type="hidden" name="id" value="${x.id}"><button class="danger">削除</button></form></div></article></c:forEach>
<%@ include file="footer.jsp" %>

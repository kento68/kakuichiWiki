<%@ page pageEncoding="UTF-8" %>
<%-- 各JSPの読込み文字コードを明示し、共通ヘッダーのinclude前に発生する文字化けを防ぐ。 --%>
<%@ include file="header.jsp" %>
<%-- 一覧・検索・カテゴリ・タグで同じ条件フォームとページングを利用する。 --%>
<h1><c:out value="${empty filterName ? '用語一覧・検索' : filterName}"/></h1>
<form class="filter-form" method="get" action="${ctx}/search">
<label>キーワード<input name="q" value="<c:out value='${q}'/>" maxlength="120" data-normalize></label>
<label>カテゴリ<select name="categoryId"><option value="">すべて</option><c:forEach var="x" items="${categorylist}"><option value="${x.id}" ${categoryId eq x.id ? 'selected' : ''}><c:out value="${x.categoryName}"/></option></c:forEach></select></label>
<label>タグ<select name="tagId"><option value="">すべて</option><c:forEach var="x" items="${taglist}"><option value="${x.id}" ${tagId eq x.id ? 'selected' : ''}><c:out value="${x.tagName}"/></option></c:forEach></select></label><button>検索</button></form>
<p class="muted"><c:out value="${totalCount}"/>件 ／ <c:out value="${currentPage}"/>ページ</p><c:choose><c:when test="${empty wordlist}"><p class="empty">該当する用語はありません。</p></c:when><c:otherwise>
<div class="word-grid"><c:forEach var="w" items="${wordlist}"><article class="word-card">
<span class="eyebrow"><c:out value="${w.categoryName}"/></span><h3><a href="${ctx}/word?id=${w.id}"><c:out value="${w.word}"/></a></h3>
<p><c:out value="${w.summary}"/></p><small>更新 <fmt:formatDate value="${w.updatedAt}" pattern="yyyy/MM/dd HH:mm"/></small>
</article></c:forEach></div></c:otherwise></c:choose>
<nav class="pagination" aria-label="用語一覧のページ切替">
<c:if test="${currentPage gt 1}"><c:url var="prev" value="/search"><c:param name="q" value="${q}"/><c:param name="page" value="${currentPage-1}"/><c:if test="${categoryId gt 0}"><c:param name="categoryId" value="${categoryId}"/></c:if><c:if test="${tagId gt 0}"><c:param name="tagId" value="${tagId}"/></c:if></c:url><a href="<c:out value='${prev}'/>">← 前へ</a></c:if>
<c:if test="${currentPage lt totalPages}"><c:url var="next" value="/search"><c:param name="q" value="${q}"/><c:param name="page" value="${currentPage+1}"/><c:if test="${categoryId gt 0}"><c:param name="categoryId" value="${categoryId}"/></c:if><c:if test="${tagId gt 0}"><c:param name="tagId" value="${tagId}"/></c:if></c:url><a href="<c:out value='${next}'/>">次へ →</a></c:if></nav>
<%@ include file="footer.jsp" %>

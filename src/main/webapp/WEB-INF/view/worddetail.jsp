<%@ page pageEncoding="UTF-8" %>
<%-- 各JSPの読込み文字コードを明示し、共通ヘッダーのinclude前に発生する文字化けを防ぐ。 --%>
<%@ include file="header.jsp" %>
<%-- 記事本文はプレーンテキストとしてエスケープ表示する。HTMLは実行しない。 --%>
<article class="article"><div class="section-heading"><a href="${ctx}/category?id=${wordinfo.categoryId}"><c:out value="${wordinfo.categoryName}"/></a>
<a href="${ctx}/history?wordId=${wordinfo.id}">編集履歴を見る</a></div>
<h1><c:out value="${wordinfo.word}"/></h1><p class="muted"><c:out value="${wordinfo.reading}"/> <c:out value="${wordinfo.englishName}"/></p>
<div class="chips"><c:forEach var="t" items="${wordinfo.tags}"><a class="chip" href="${ctx}/tag?id=${t.id}"><c:out value="${t.tagName}"/></a></c:forEach></div>
<h2>概要</h2><p class="prose lead"><c:out value="${wordinfo.summary}"/></p>
<h2>本文</h2><div class="prose"><c:out value="${wordinfo.content}"/></div>
<c:if test="${not empty wordinfo.internalUsage}"><h2>社内での使われ方</h2><div class="prose"><c:out value="${wordinfo.internalUsage}"/></div></c:if>
<c:if test="${not empty wordinfo.notes}"><section class="warning"><h2>注意事項</h2><div class="prose"><c:out value="${wordinfo.notes}"/></div></section></c:if>
<h2>関連用語</h2><div class="chips"><c:forEach var="related" items="${wordinfo.relations}"><a class="chip" href="${ctx}/word?id=${related.id}"><c:out value="${related.word}"/></a></c:forEach><c:if test="${empty wordinfo.relations}"><span class="muted">関連用語は未登録です。</span></c:if></div>
<p class="muted">最終更新：<fmt:formatDate value="${wordinfo.updatedAt}" pattern="yyyy/MM/dd HH:mm"/> ／ <c:out value="${wordinfo.updatedByName}"/> ／ 第<c:out value="${wordinfo.version}"/>版</p>
<div class="actions"><c:if test="${not empty sessionScope.loginUser}"><a class="button" href="${ctx}/word/edit?id=${wordinfo.id}">編集する</a></c:if>
<c:if test="${sessionScope.loginUser.admin}"><form method="post" action="${ctx}/admin/word/delete" data-confirm="この用語を削除しますか？検索・閲覧の対象から除外されます。"><input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>"><input type="hidden" name="id" value="${wordinfo.id}"><input type="hidden" name="version" value="${wordinfo.version}"><button class="danger">用語を削除</button></form></c:if></div>
</article>
<section id="comments"><h2>コメント</h2>
<c:if test="${empty commentlist}"><p class="empty">コメントはまだありません。</p></c:if>
<c:forEach var="comment" items="${commentlist}"><article class="comment"><strong><c:out value="${comment.userName}"/></strong><small><fmt:formatDate value="${comment.createdAt}" pattern="yyyy/MM/dd HH:mm"/></small><p class="prose"><c:out value="${comment.comment}"/></p></article></c:forEach>
<nav class="pagination"><c:if test="${currentPage gt 1}"><a href="${ctx}/word?id=${wordinfo.id}&amp;page=${currentPage-1}#comments">← 前へ</a></c:if><c:if test="${hasNext}"><a href="${ctx}/word?id=${wordinfo.id}&amp;page=${currentPage+1}#comments">次へ →</a></c:if></nav>
<c:if test="${not empty sessionScope.loginUser}"><form method="post" action="${ctx}/comment"><input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>"><input type="hidden" name="wordId" value="${wordinfo.id}">
<label>コメントを書く <span class="required">必須</span><textarea name="comment" required maxlength="3000" rows="4" data-normalize data-multiline><c:out value="${commentInput}"/></textarea></label><button>コメントを投稿</button></form></c:if>
</section>
<%@ include file="footer.jsp" %>

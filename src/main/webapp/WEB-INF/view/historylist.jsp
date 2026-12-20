<%@ page pageEncoding="UTF-8" %>
<%-- 各JSPの読込み文字コードを明示し、共通ヘッダーのinclude前に発生する文字化けを防ぐ。 --%>
<%@ include file="header.jsp" %>
<h1>編集履歴：<c:out value="${wordinfo.word}"/></h1><a href="${ctx}/word?id=${wordinfo.id}">現在の記事へ戻る</a>
<p class="muted">各履歴には、その編集で変更される前の内容を保存しています。</p>
<c:if test="${empty historylist}"><p class="empty">編集履歴はまだありません。</p></c:if>
<c:forEach var="h" items="${historylist}"><details class="history"><summary>第<c:out value="${h.version}"/>版からの変更 ／ <fmt:formatDate value="${h.editedAt}" pattern="yyyy/MM/dd HH:mm"/> ／ <c:out value="${h.editedByName}"/></summary>
<p>変更コメント：<c:out value="${h.editComment}"/></p><h2><c:out value="${h.word}"/></h2>
<p>読み方：<c:out value="${h.reading}"/> ／ 英語名：<c:out value="${h.englishName}"/></p><p>カテゴリ：<c:out value="${h.categoryName}"/></p>
<p>タグ：<c:out value="${h.tagsText}"/></p><h3>概要</h3><p class="prose"><c:out value="${h.summary}"/></p>
<h3>本文</h3><div class="prose"><c:out value="${h.content}"/></div><h3>社内での使われ方</h3><div class="prose"><c:out value="${h.internalUsage}"/></div>
<h3>注意事項</h3><div class="prose"><c:out value="${h.notes}"/></div><h3>関連用語</h3><p><c:out value="${h.relationsText}"/></p></details></c:forEach>
<nav class="pagination"><c:if test="${currentPage gt 1}"><a href="${ctx}/history?wordId=${wordinfo.id}&amp;page=${currentPage-1}">← 前へ</a></c:if><c:if test="${hasNext}"><a href="${ctx}/history?wordId=${wordinfo.id}&amp;page=${currentPage+1}">次へ →</a></c:if></nav>
<%@ include file="footer.jsp" %>

<%@ page pageEncoding="UTF-8" %>
<%-- 各JSPの読込み文字コードを明示し、共通ヘッダーのinclude前に発生する文字化けを防ぐ。 --%>
<%@ include file="header.jsp" %>
<%-- トップはログインなしで表示。検索条件qをSearchへGET送信する。 --%>
<section class="hero"><p class="eyebrow">INTERNAL KNOWLEDGE BASE</p><h1>知りたい言葉から、<br>仕事の理解を深める。</h1>
<p>社内の用語・技術・ノウハウを検索できます。</p>
<form class="search-bar" method="get" action="${ctx}/search"><label class="sr-only" for="q">用語を検索</label><input id="q" name="q" maxlength="120" data-normalize placeholder="用語・読み方・キーワードで検索"><button>検索</button></form></section>
<section><div class="section-heading"><h2>最近更新された用語</h2><a href="${ctx}/words">すべて見る →</a></div><c:choose><c:when test="${empty wordlist}"><p class="empty">該当する用語はありません。</p></c:when><c:otherwise>
<%-- 新着は1用語1行とし、名前・概要・更新日時を上から順に読み取れるようにする。 --%>
<ul class="recent-words"><c:forEach var="w" items="${wordlist}"><li>
<div><h3><a href="${ctx}/word?id=${w.id}"><c:out value="${w.word}"/></a></h3><p><c:out value="${w.summary}"/></p></div>
<div class="recent-meta"><span><c:out value="${w.categoryName}"/></span><small>更新 <fmt:formatDate value="${w.updatedAt}" pattern="yyyy/MM/dd HH:mm"/></small></div>
</li></c:forEach></ul></c:otherwise></c:choose></section>
<section><h2>カテゴリから探す</h2><div class="chips"><c:forEach var="category" items="${categorylist}"><a class="chip" href="${ctx}/category?id=${category.id}"><c:out value="${category.categoryName}"/></a></c:forEach></div></section>
<%@ include file="footer.jsp" %>

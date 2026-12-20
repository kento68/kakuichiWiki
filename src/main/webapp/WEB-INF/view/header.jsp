<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%-- 共通ヘッダー。session.loginUserには秘密情報を含まない認証済みUserのみを保存する。 --%>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html><html lang="ja"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>Kakuichi Wiki | Internal Knowledge Base</title>
<link rel="stylesheet" href="${ctx}/css/style.css"><script src="${ctx}/js/form-validation.js" defer></script></head>
<body><header class="site-header"><a class="brand" href="${ctx}/">Kakuichi <strong>Wiki</strong></a>
<nav aria-label="メインメニュー"><a href="${ctx}/">トップ</a><a href="${ctx}/words">用語一覧</a><a href="${ctx}/category">カテゴリ</a>
<c:if test="${not empty sessionScope.loginUser}"><a href="${ctx}/word/create">用語を登録</a></c:if>
<c:if test="${sessionScope.loginUser.admin}"><a href="${ctx}/admin">管理者ページ <c:if test="${uncheckedCount gt 0}"><span class="badge">未確認 <c:out value="${uncheckedCount}"/></span></c:if></a></c:if>
</nav><div class="account"><c:choose><c:when test="${not empty sessionScope.loginUser}">
<span><c:out value="${sessionScope.loginUser.userName}"/></span>
<form method="post" action="${ctx}/logout"><input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>"><button class="link-button">ログアウト</button></form>
</c:when><c:otherwise><a class="button secondary" href="${ctx}/login">ログイン</a></c:otherwise></c:choose></div></header>
<div class="wiki-layout">
<%-- カテゴリ→用語の階層。detailsによりキーボード・タッチ操作で開閉できる。 --%>
<aside class="category-sidebar" aria-label="カテゴリ別の用語">
<details class="category-menu" open><summary>カテゴリから探す</summary>
<nav class="category-tree" aria-label="カテゴリ階層">
<a class="all-words" href="${ctx}/words">すべての用語</a>
<c:forEach var="navCategory" items="${navigationCategories}">
<details class="category-branch" <c:if test="${wordinfo.categoryId eq navCategory.id}">open</c:if>>
<summary><c:out value="${navCategory.categoryName}"/> <span class="muted">(${fn:length(navCategory.words)})</span></summary>
<a class="category-index" href="${ctx}/category?id=${navCategory.id}">このカテゴリの一覧</a>
<ul><c:forEach var="navWord" items="${navCategory.words}"><li>
<a href="${ctx}/word?id=${navWord.id}" <c:if test="${wordinfo.id eq navWord.id}">aria-current="page"</c:if>><c:out value="${navWord.word}"/></a>
</li></c:forEach></ul>
<c:if test="${empty navCategory.words}"><p class="muted">用語は未登録です。</p></c:if>
</details></c:forEach>
<c:if test="${navigationUnavailable}"><p class="muted">カテゴリを取得できませんでした。</p></c:if>
</nav></details></aside>
<main class="container">
<c:if test="${not empty sessionScope.flash}"><p class="notice" role="status"><c:out value="${sessionScope.flash}"/></p><c:remove var="flash" scope="session"/></c:if>
<c:if test="${not empty err}"><div class="error" role="alert"><c:out value="${err}"/></div></c:if>

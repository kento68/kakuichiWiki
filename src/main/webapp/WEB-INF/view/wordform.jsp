<%@ page pageEncoding="UTF-8" %>
<%-- 各JSPの読込み文字コードを明示し、共通ヘッダーのinclude前に発生する文字化けを防ぐ。 --%>
<%@ include file="header.jsp" %>
<h1>${editing ? '用語を編集' : '用語を登録'}</h1><p class="muted">必須項目を入力してください。タグはカンマ区切りで複数指定できます。</p>
<%-- submitted時は送信パラメータを表示し、途中で検証失敗しても後続項目を消さない。 --%>
<form class="editor-form" method="post" action="${ctx}${editing ? '/word/edit' : '/word/create'}" data-confirm="入力内容を保存しますか？"><input type="hidden" name="csrfToken" value="<c:out value='${sessionScope.csrfToken}'/>">
<c:if test="${editing}"><input type="hidden" name="id" value="<c:out value='${submitted ? param.id : wordinfo.id}'/>"><input type="hidden" name="version" value="<c:out value='${submitted ? param.version : wordinfo.version}'/>"></c:if>
<label>用語名 <span class="required">必須</span><input name="word" required maxlength="120" data-normalize  value="<c:out value='${submitted ? param.word : wordinfo.word}'/>"></label>
<label>読み方 <input name="reading"  maxlength="160" data-normalize data-reading value="<c:out value='${submitted ? param.reading : wordinfo.reading}'/>"></label>
<label>英語名 <input name="englishName"  maxlength="160" data-normalize  value="<c:out value='${submitted ? param.englishName : wordinfo.englishName}'/>"></label>
<label>カテゴリ <span class="required">必須</span><select name="categoryId" required><option value="">選択してください</option><c:forEach var="x" items="${categorylist}"><option value="${x.id}" ${selectedCategoryId eq x.id ? 'selected' : ''}><c:out value="${x.categoryName}"/></option></c:forEach></select></label>
<label>タグ（カンマ区切り・20個まで）<input name="tags" maxlength="820" data-normalize value="<c:out value='${submitted ? param.tags : tagsText}'/>" placeholder="生産計画,在庫,発注"></label>
<label>概要 <span class="required">必須</span><textarea name="summary" rows="4" maxlength="1000" required data-normalize data-multiline><c:out value="${submitted ? param.summary : wordinfo.summary}"/></textarea></label>
<label>本文 <span class="required">必須</span><textarea name="content" rows="10" maxlength="10000" required data-normalize data-multiline><c:out value="${submitted ? param.content : wordinfo.content}"/></textarea></label>
<label>社内での使われ方 <textarea name="internalUsage" rows="4" maxlength="10000"  data-normalize data-multiline><c:out value="${submitted ? param.internalUsage : wordinfo.internalUsage}"/></textarea></label>
<label>注意事項 <textarea name="notes" rows="4" maxlength="10000"  data-normalize data-multiline><c:out value="${submitted ? param.notes : wordinfo.notes}"/></textarea></label>
<fieldset><legend>関連用語</legend><p class="muted">用語を選んで「追加」を押してください。解除する場合はID欄から対象の番号を削除します。</p>
<div class="actions"><select id="relatedChoice" aria-label="追加する関連用語"><option value="">用語を選択</option><c:forEach var="x" items="${relatedOptions}"><c:if test="${x.id ne editingWordId}"><option value="${x.id}"><c:out value="${x.word}"/>（ID:${x.id}）</option></c:if></c:forEach></select><button type="button" id="addRelated" class="secondary">追加</button></div>
<label>関連用語ID（カンマ区切り・30件まで）<input id="relations" name="relations" maxlength="1000" data-normalize value="<c:out value='${submitted ? param.relations : relationsText}'/>"></label></fieldset>
<c:if test="${editing}"><label>変更内容・コメント<input name="editComment" maxlength="300" data-normalize value="<c:out value='${param.editComment}'/>"></label></c:if>
<div class="actions"><button>保存する</button><a href="${ctx}/words">一覧へ戻る</a></div></form>
<%@ include file="footer.jsp" %>

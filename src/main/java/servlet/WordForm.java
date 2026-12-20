package servlet;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import dao.CategoryDAO;
import dao.WordDAO;
import model.TagInfo;
import model.User;
import model.WordInfo;
import model.WordSaveLogic;
import util.FormInputValidator;
import util.FormValueNormalizer;
import util.HttpError;

/** 新規登録・編集の共通フォーム。入力エラー時は送信内容を保持する。 */
public class WordForm extends BaseServlet {
	private static final long serialVersionUID = 1L;

	/** 初期表示と入力エラーの再表示で共通の選択肢・選択状態をJSPへ渡す。 */
	private void form(HttpServletRequest request, HttpServletResponse response) throws Exception {
		// 不正なID文字列をJSPで数値比較すると表示自体が失敗するため、選択表示用のIDを安全に用意する。
		WordInfo current = (WordInfo) request.getAttribute("wordinfo");
		long category = current == null ? 0 : current.getCategoryId();
		long editingId = current == null ? 0 : current.getId();
		if (Boolean.TRUE.equals(request.getAttribute("submitted"))) {
			try {
				category = FormInputValidator.id(request.getParameter("categoryId"), "カテゴリ");
			} catch (IllegalArgumentException ignored) {
				category = 0;
			}
			try {
				editingId = FormInputValidator.id(request.getParameter("id"), "用語ID");
			} catch (IllegalArgumentException ignored) {
				editingId = 0;
			}
		}
		request.setAttribute("selectedCategoryId", category);
		request.setAttribute("editingWordId", editingId);
		request.setAttribute("categorylist", new CategoryDAO().findAll());
		request.setAttribute("relatedOptions", new WordDAO().findAll());
		view(request, response, "wordform");
	}

	/** 新規登録または編集対象の記事を取得して、入力画面を表示する。 */
	@Override
	protected void get(HttpServletRequest request, HttpServletResponse response) throws Exception {
		user(request, false);
		boolean editing = request.getServletPath().equals("/word/edit");
		WordInfo w = editing ? new WordDAO().findOne(id(request, "id")) : new WordInfo();
		if (w == null)
			throw new HttpError(404, "用語が見つかりません。");
		request.setAttribute("wordinfo", w);
		request.setAttribute("editing", editing);
		request.setAttribute("tagsText",
				String.join(",", w.getTags().stream().map(TagInfo::getTagName).toArray(String[]::new)));
		request.setAttribute("relationsText",
				String.join(",", w.getRelations().stream().map(x -> Long.toString(x.getId())).toArray(String[]::new)));
		form(request, response);
	}

	/** フォームの値を再検証し、記事・タグ・関連を同一トランザクションで保存する。 */
	@Override
	protected void post(HttpServletRequest request, HttpServletResponse response) throws Exception {
		User u = user(request, false);
		boolean editing = request.getServletPath().equals("/word/edit");
		WordInfo w = new WordInfo();
		request.setAttribute("editing", editing);
		request.setAttribute("submitted", true);
		// 不正値もエスケープしたフォームへ戻し、入力をやり直せるようにする。
		try {
			if (editing) {
				w.setId(id(request, "id"));
				w.setVersion(id(request, "version"));
			}
			w.setWord(FormInputValidator.text(request.getParameter("word"), "用語名", 120, true, false));
			w.setReading(FormInputValidator.text(FormValueNormalizer.reading(request.getParameter("reading")), "読み方",
					160, false, false));
			w.setEnglishName(FormInputValidator.text(request.getParameter("englishName"), "英語名", 160, false, false));
			w.setCategoryId(id(request, "categoryId"));
			w.setSummary(FormInputValidator.text(request.getParameter("summary"), "概要", 1000, true, true));
			w.setContent(FormInputValidator.text(request.getParameter("content"), "本文", 10000, true, true));
			w.setInternalUsage(
					FormInputValidator.text(request.getParameter("internalUsage"), "社内での使われ方", 10000, false, true));
			w.setNotes(FormInputValidator.text(request.getParameter("notes"), "注意事項", 10000, false, true));
			String edit = FormInputValidator.text(request.getParameter("editComment"), "変更コメント", 300, false, false);
			String tagText = FormInputValidator.text(request.getParameter("tags"), "タグ", 820, false, false);
			List<String> tags = new ArrayList<>();
			if (!tagText.isEmpty())
				for (String t : tagText.split(",", -1))
					tags.add(FormInputValidator.text(t, "タグ", 40, true, false));
			tags = new ArrayList<>(new LinkedHashSet<>(tags));
			if (tags.size() > 20)
				throw new IllegalArgumentException("タグは20個までです。");
			String relationText = FormInputValidator.text(request.getParameter("relations"), "関連用語ID", 1000, false,
					false);
			List<Long> relations = new ArrayList<>();
			if (!relationText.isEmpty())
				for (String t : relationText.split(",", -1))
					relations.add(FormInputValidator.id(t, "関連用語ID"));
			relations = new ArrayList<>(new LinkedHashSet<>(relations));
			Collections.sort(relations);
			if (relations.size() > 30)
				throw new IllegalArgumentException("関連用語は30件までです。");
			long saved = new WordSaveLogic().save(w, tags, relations, edit, u.getId());
			redirect(request, response, "/word?id=" + saved);
		} catch (IllegalArgumentException e) {
			response.setStatus(400);
			request.setAttribute("err", e.getMessage());
			form(request, response);
		} catch (java.sql.SQLException e) {
			getServletContext().log("用語保存に失敗しました。", e);
			response.setStatus(500);
			request.setAttribute("err", sqlMessage(e));
			form(request, response);
		}
	}
}

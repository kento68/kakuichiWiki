package servlet;

import java.util.List;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import dao.CategoryDAO;
import dao.TagDAO;
import dao.WordDAO;
import model.CategoryInfo;
import model.TagInfo;
import util.FormInputValidator;
import util.HttpError;

/** 検索・カテゴリ・タグの共通一覧処理。絞り込みをページ移動でも保持する。 */
public class WordList extends BaseServlet {
	private static final long serialVersionUID = 1L;

	/** 一覧・検索・分類別のGET要求から検索条件を受け取り、一覧JSPへ渡す。 */
	@Override
	protected void get(HttpServletRequest request, HttpServletResponse response) throws Exception {
		// 全角英数字・前後空白を正規化し、空欄の検索条件は絞り込みなしとして扱う。
		String q = FormInputValidator.text(request.getParameter("q"), "検索条件", 120, false, false);
		long category = request.getParameter("categoryId") == null || request.getParameter("categoryId").isBlank() ? 0
				: id(request, "categoryId");
		long tag = request.getParameter("tagId") == null || request.getParameter("tagId").isBlank() ? 0
				: id(request, "tagId");
		String path = request.getServletPath();
		String screen = "wordlist";
		if (path.equals("/category")) {
			screen = "categorylist";
			category = request.getParameter("id") == null ? 0 : id(request, "id");
		} else if (path.equals("/tag")) {
			screen = "taglist";
			tag = id(request, "id");
		} else if (path.equals("/search"))
			screen = "searchresult";
		List<CategoryInfo> categories = new CategoryDAO().findAll();
		List<TagInfo> tags = new TagDAO().findAll();
		boolean categoryFound = category == 0, tagFound = tag == 0;
		for (CategoryInfo x : categories)
			if (x.getId() == category) {
				categoryFound = true;
				request.setAttribute("filterName", x.getCategoryName());
			}
		for (TagInfo x : tags)
			if (x.getId() == tag) {
				tagFound = true;
				request.setAttribute("filterName", x.getTagName());
			}
		if (!categoryFound || !tagFound)
			throw new HttpError(404, "分類が見つかりません。");
		// DAOとJSPで同じ検索条件を共有し、ページ移動時にも条件を保持する。
		WordDAO dao = new WordDAO();
		long count = dao.count(q, category, tag);
		int pages = (int) Math.max(1, (count + 19) / 20);
		int page = Math.min(page(request), pages);
		request.setAttribute("wordlist", dao.findPage(q, category, tag, page, 20));
		request.setAttribute("totalCount", count);
		request.setAttribute("currentPage", page);
		request.setAttribute("totalPages", pages);
		request.setAttribute("q", q);
		request.setAttribute("categoryId", category);
		request.setAttribute("tagId", tag);
		request.setAttribute("categorylist", categories);
		request.setAttribute("taglist", tags);
		view(request, response, screen);
	}
}

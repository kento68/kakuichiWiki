package servlet;

import java.util.List;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import dao.CommentDAO;
import dao.WordDAO;
import model.CommentInfo;
import model.WordInfo;
import util.HttpError;

/** 記事とページ分割したコメントを公開表示する。 */
public class WordDetail extends BaseServlet {
	private static final long serialVersionUID = 1L;

	@Override
	protected void get(HttpServletRequest request, HttpServletResponse response) throws Exception {
		WordInfo w = new WordDAO().findOne(id(request, "id"));
		if (w == null)
			throw new HttpError(404, "用語が見つかりません。");
		int page = page(request);
		List<CommentInfo> comments = new CommentDAO().findByWordId(w.getId(), page);
		request.setAttribute("wordinfo", w);
		request.setAttribute("commentlist", comments);
		request.setAttribute("currentPage", page);
		request.setAttribute("hasNext", comments.size() == 20);
		view(request, response, "worddetail");
	}
}

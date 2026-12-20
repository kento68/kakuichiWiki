package servlet;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import dao.CommentDAO;
import dao.WordDAO;
import model.User;
import model.WordInfo;
import util.FormInputValidator;
import util.HttpError;

/** 用語へのコメント投稿。エラー時は記事内の入力欄へ戻す。 */
public class CommentForm extends BaseServlet {
	private static final long serialVersionUID = 1L;

	@Override
	protected void post(HttpServletRequest request, HttpServletResponse response) throws Exception {
		User u = user(request, false);
		long wordId = id(request, "wordId");
		WordInfo w = new WordDAO().findOne(wordId);
		if (w == null)
			throw new HttpError(404, "用語が見つかりません。");
		try {
			String text = FormInputValidator.text(request.getParameter("comment"), "コメント", 3000, true, true);
			if (!new CommentDAO().insert(wordId, u.getId(), text))
				throw new HttpError(404, "用語が見つかりません。");
			redirect(request, response, "/word?id=" + wordId);
		} catch (IllegalArgumentException | java.sql.SQLException e) {
			if (e instanceof java.sql.SQLException)
				getServletContext().log("コメント投稿に失敗しました。", e);
			response.setStatus(e instanceof IllegalArgumentException ? 400 : 500);
			request.setAttribute("err",
					e instanceof IllegalArgumentException ? e.getMessage() : "投稿できませんでした。管理者へ連絡してください。");
			request.setAttribute("wordinfo", w);
			request.setAttribute("commentlist", new CommentDAO().findByWordId(wordId, 1));
			request.setAttribute("currentPage", 1);
			request.setAttribute("commentInput", request.getParameter("comment"));
			view(request, response, "worddetail");
		}
	}
}

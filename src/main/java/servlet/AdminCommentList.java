package servlet;

import java.util.List;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import dao.CommentDAO;
import model.CommentInfo;

/** 管理者コメント一覧。未確認または全件をページ分割する。 */
public class AdminCommentList extends BaseServlet {
	private static final long serialVersionUID = 1L;

	@Override
	protected void get(HttpServletRequest request, HttpServletResponse response) throws Exception {
		user(request, true);
		int page = page(request);
		boolean unchecked = "true".equals(request.getParameter("unchecked"));
		List<CommentInfo> list = unchecked ? new CommentDAO().findUnchecked(page) : new CommentDAO().findLatest(page);
		request.setAttribute("commentlist", list);
		request.setAttribute("currentPage", page);
		request.setAttribute("hasNext", list.size() == 20);
		request.setAttribute("unchecked", unchecked);
		view(request, response, "admincommentlist");
	}
}

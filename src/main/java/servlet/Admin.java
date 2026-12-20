package servlet;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import dao.CommentDAO;

/** 管理者ダッシュボード。未確認件数と最新コメントを表示する。 */
public class Admin extends BaseServlet {
	private static final long serialVersionUID = 1L;

	@Override
	protected void get(HttpServletRequest request, HttpServletResponse response) throws Exception {
		user(request, true);
		request.setAttribute("uncheckedCount", new CommentDAO().countUnchecked());
		request.setAttribute("commentlist", new CommentDAO().findLatest(1));
		view(request, response, "admin");
	}
}

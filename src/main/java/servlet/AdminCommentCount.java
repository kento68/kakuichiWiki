package servlet;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import dao.CommentDAO;

/** ADMIN専用の未確認件数JSON。将来の自動更新にも使用できる。 */
public class AdminCommentCount extends BaseServlet {
	private static final long serialVersionUID = 1L;

	@Override
	protected void get(HttpServletRequest request, HttpServletResponse response) throws Exception {
		user(request, true);
		response.setContentType("application/json;charset=UTF-8");
		response.getWriter().write("{\"count\":" + new CommentDAO().countUnchecked() + "}");
	}
}

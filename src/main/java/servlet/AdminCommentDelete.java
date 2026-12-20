package servlet;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import dao.CommentDAO;
import model.User;

/** 管理者のPOST操作。対象IDを検証し、結果を再表示する。 */
public class AdminCommentDelete extends BaseServlet {
	private static final long serialVersionUID = 1L;

	@Override
	protected void post(HttpServletRequest request, HttpServletResponse response) throws Exception {
		User u = user(request, true);
		boolean changed = new CommentDAO().delete(id(request, "id"));
		request.getSession().setAttribute("flash", changed ? "コメントを削除しました。" : "対象は既に削除されています。");
		redirect(request, response, "/admin/comments");
	}
}

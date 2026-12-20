package servlet;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import dao.UserDAO;

/** 管理者向けユーザー一覧。パスワードは画面へ渡さない。 */
public class UserList extends BaseServlet {
	private static final long serialVersionUID = 1L;

	@Override
	protected void get(HttpServletRequest request, HttpServletResponse response) throws Exception {
		user(request, true);
		request.setAttribute("userlist", new UserDAO().findAll());
		view(request, response, "userlist");
	}
}

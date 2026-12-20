package servlet;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/** POSTでログアウトし、セッションを破棄する。 */
public class Logout extends BaseServlet {
	private static final long serialVersionUID = 1L;

	@Override
	protected void post(HttpServletRequest request, HttpServletResponse response) throws Exception {
		user(request, false);
		request.getSession().invalidate();
		redirect(request, response, "/");
	}
}

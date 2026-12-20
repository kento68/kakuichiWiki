package servlet;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import model.LoginLogic;
import model.User;
import util.CsrfTokenUtil;
import util.FormInputValidator;

/** ログイン画面とBCrypt認証。成功時はセッションを新しくする。 */
public class Login extends BaseServlet {
	private static final long serialVersionUID = 1L;

	@Override
	protected void get(HttpServletRequest request, HttpServletResponse response) throws Exception {
		view(request, response, "login");
	}

	@Override
	protected void post(HttpServletRequest request, HttpServletResponse response) throws Exception {
		HttpSession session = request.getSession();
		Long locked = (Long) session.getAttribute("loginLockedUntil");
		if (locked != null && locked > System.currentTimeMillis()) {
			response.setStatus(429);
			request.setAttribute("err", "しばらく待ってから再試行してください。");
			view(request, response, "login");
			return;
		}
		try {
			String loginId = FormInputValidator.loginId(request.getParameter("loginId"));
			request.setAttribute("loginId", loginId);
			User u = new LoginLogic().authenticate(loginId, request.getParameter("password"));
			if (u == null) {
				Integer attempts = (Integer) session.getAttribute("loginAttempts");
				int count = attempts == null ? 1 : attempts + 1;
				session.setAttribute("loginAttempts", count);
				if (count >= 5) {
					session.setAttribute("loginLockedUntil", System.currentTimeMillis() + 60000);
					session.setAttribute("loginAttempts", 0);
				}
				response.setStatus(401);
				request.setAttribute("err", "ログインIDまたはパスワードが正しくありません。");
				view(request, response, "login");
				return;
			}
			session.invalidate();
			session = request.getSession(true);
			session.setAttribute("loginUser", u);
			CsrfTokenUtil.renew(session);
			redirect(request, response, "/");
		} catch (IllegalArgumentException e) {
			response.setStatus(400);
			request.setAttribute("err", e.getMessage());
			view(request, response, "login");
		}
	}
}

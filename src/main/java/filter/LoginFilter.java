package filter;

import java.io.IOException;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import dao.UserDAO;
import model.LoginLogic;
import model.User;
import model.UserInfo;

/** ログイン状態をDBと照合し、無効化・権限変更を既存セッションへ反映する。 */
public class LoginFilter implements Filter {
	@Override
	public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
			throws IOException, ServletException {
		HttpServletRequest r = (HttpServletRequest) request;
		HttpServletResponse s = (HttpServletResponse) response;
		String path = r.getServletPath();
		if (path.startsWith("/css/") || path.startsWith("/js/")) {
			chain.doFilter(r, s);
			return;
		}
		HttpSession session = r.getSession(false);
		User u = session == null ? null : (User) session.getAttribute("loginUser");
		if (u != null)
			try {
				UserInfo info = new UserDAO().findOne(u.getId());
				if (info == null || !info.isActive()) {
					session.invalidate();
					u = null;
				} else {
					u = LoginLogic.sessionUser(info);
					session.setAttribute("loginUser", u);
				}
			} catch (java.sql.SQLException e) {
				throw new ServletException(e);
			}
		boolean protectedPath = path.equals("/word/create") || path.equals("/word/edit") || path.equals("/comment")
				|| path.equals("/logout");
		if (protectedPath && u == null) {
			s.sendRedirect(r.getContextPath() + "/login");
			return;
		}
		chain.doFilter(r, s);
	}
}

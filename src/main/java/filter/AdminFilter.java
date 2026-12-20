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

import model.User;

/** /adminと/admin/*を保護。JSPの表示制御だけに依存しない。 */
public class AdminFilter implements Filter {
	@Override
	public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
			throws IOException, ServletException {
		HttpServletRequest r = (HttpServletRequest) request;
		HttpServletResponse s = (HttpServletResponse) response;
		HttpSession session = r.getSession(false);
		User u = session == null ? null : (User) session.getAttribute("loginUser");
		if (u == null) {
			s.sendRedirect(r.getContextPath() + "/login");
			return;
		}
		if (!u.isAdmin()) {
			s.sendError(403);
			return;
		}
		chain.doFilter(r, s);
	}
}

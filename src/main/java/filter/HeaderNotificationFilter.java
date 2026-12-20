package filter;

import java.io.IOException;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

import dao.CommentDAO;
import model.User;

/** 管理者のページ表示時だけ未確認件数を取得する。通知JSON自身には重複取得しない。 */
public class HeaderNotificationFilter implements Filter {
	@Override
	public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
			throws IOException, ServletException {
		HttpServletRequest r = (HttpServletRequest) request;
		HttpSession session = r.getSession(false);
		User u = session == null ? null : (User) session.getAttribute("loginUser");
		String path = r.getServletPath();
		if (u != null && u.isAdmin() && "GET".equals(r.getMethod()) && !path.startsWith("/css/")
				&& !path.startsWith("/js/") && !path.equals("/admin/comment-count"))
			try {
				r.setAttribute("uncheckedCount", new CommentDAO().countUnchecked());
			} catch (java.sql.SQLException e) {
				throw new ServletException(e);
			}
		chain.doFilter(request, response);
	}
}

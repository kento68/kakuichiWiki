package filter;

import java.io.IOException;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import util.CsrfTokenUtil;

/** ログインを含むすべてのPOSTでCSRFを確認し、GET表示時にトークンを用意する。 */
public class CsrfFilter implements Filter {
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
		if ("POST".equals(r.getMethod()) && !CsrfTokenUtil.valid(r)) {
			s.sendError(403);
			return;
		}
		CsrfTokenUtil.ensure(r.getSession());
		chain.doFilter(r, s);
	}
}

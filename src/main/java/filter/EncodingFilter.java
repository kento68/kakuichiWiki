package filter;

import java.io.IOException;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/** UTF-8と共通レスポンスヘッダーを設定し、例外の詳細を画面へ出さない。 */
public class EncodingFilter implements Filter {
	@Override
	public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
			throws IOException, ServletException {
		HttpServletRequest r = (HttpServletRequest) request;
		HttpServletResponse s = (HttpServletResponse) response;
		r.setCharacterEncoding("UTF-8");
		s.setCharacterEncoding("UTF-8");
		s.setHeader("X-Content-Type-Options", "nosniff");
		s.setHeader("X-Frame-Options", "DENY");
		s.setHeader("Referrer-Policy", "same-origin");
		s.setHeader("Content-Security-Policy",
				"default-src 'self'; script-src 'self'; style-src 'self'; img-src 'self'; form-action 'self'; frame-ancestors 'none'; base-uri 'self'");
		s.setHeader("Cache-Control", "no-store");
		if (r.getContentLengthLong() > 262144) {
			s.sendError(413);
			return;
		}
		try {
			chain.doFilter(r, s);
		} catch (Exception e) {
			r.getServletContext().log("Wiki共通処理でエラーが発生しました。", e);
			if (s.isCommitted())
				throw new ServletException(e);
			s.resetBuffer();
			s.setStatus(500);
			r.setAttribute("err", "処理を完了できませんでした。DB接続設定などを管理者に確認してください。");
			r.getRequestDispatcher("/WEB-INF/view/error.jsp").forward(r, s);
		}
	}
}

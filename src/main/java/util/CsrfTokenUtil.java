package util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

/** セッションごとの推測困難なトークンで第三者サイトからの更新要求を拒否する。 */
public final class CsrfTokenUtil {
	private static final SecureRandom RANDOM = new SecureRandom();

	private CsrfTokenUtil() {
	}

	public static String renew(HttpSession session) {
		byte[] bytes = new byte[32];
		RANDOM.nextBytes(bytes);
		String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
		session.setAttribute("csrfToken", token);
		return token;
	}

	public static String ensure(HttpSession session) {
		String token = (String) session.getAttribute("csrfToken");
		return token == null ? renew(session) : token;
	}

	public static boolean valid(HttpServletRequest request) {
		HttpSession session = request.getSession(false);
		String expected = session == null ? null : (String) session.getAttribute("csrfToken");
		String actual = request.getParameter("csrfToken");
		return expected != null && actual != null && MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
				actual.getBytes(StandardCharsets.UTF_8));
	}
}

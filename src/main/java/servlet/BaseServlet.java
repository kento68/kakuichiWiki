package servlet;

import java.io.IOException;
import java.sql.SQLException;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import model.User;
import util.CsrfTokenUtil;
import util.FormInputValidator;
import util.HttpError;

/**
 * 共通の画面遷移・エラー処理。個別Servletにも認証確認を置く。
 * Tomcat9のdoGet/doPostから個別画面のget/postへ委譲し、例外時の応答を統一する。
 * 共通処理を維持するため、各画面ではdoGet/doPost自体を上書きしない。
 */
public abstract class BaseServlet extends HttpServlet {
	private static final long serialVersionUID = 1L;

	protected void get(HttpServletRequest request, HttpServletResponse response) throws Exception {
		response.sendError(405);
	}

	protected void post(HttpServletRequest request, HttpServletResponse response) throws Exception {
		response.sendError(405);
	}

	/** GETによる画面表示を、個別Servletのget処理へ渡す。 */
	@Override
	protected final void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		dispatch(request, response, false);
	}

	/** POSTによる登録・更新要求を、CSRF確認を経て個別Servletのpost処理へ渡す。 */
	@Override
	protected final void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		dispatch(request, response, true);
	}

	private void dispatch(HttpServletRequest request, HttpServletResponse response, boolean post)
			throws ServletException, IOException {
		try {
			if (post && !CsrfTokenUtil.valid(request))
				throw new HttpError(403, "画面の有効期限が切れました。再表示してください。");
			if (post)
				post(request, response);
			else
				get(request, response);
		} catch (HttpError e) {
			error(request, response, e.status, e.getMessage());
		} catch (IllegalArgumentException e) {
			error(request, response, 400, e.getMessage());
		} catch (Exception e) {
			getServletContext().log("Wikiリクエストの処理に失敗しました。", e);
			error(request, response, 500, "処理を完了できませんでした。管理者へ連絡してください。");
		}
	}

	/** request属性を維持したまま、WEB-INF/viewのJSPへ画面表示を委譲する。 */
	protected void view(HttpServletRequest request, HttpServletResponse response, String name)
			throws ServletException, IOException {
		// HTML画面だけでカテゴリ階層を取得する。DB障害時もエラー画面自体は表示できるようにする。
		try {
			request.setAttribute("navigationCategories", new dao.CategoryDAO().findNavigation());
		} catch (SQLException e) {
			getServletContext().log("カテゴリメニューの取得に失敗しました。", e);
			request.setAttribute("navigationUnavailable", true);
		}
		request.getRequestDispatcher("/WEB-INF/view/" + name + ".jsp").forward(request, response);
	}

	protected void redirect(HttpServletRequest request, HttpServletResponse response, String path) throws IOException {
		response.sendRedirect(request.getContextPath() + path);
	}

	/** 既存セッションのloginUserを取得し、必要な場合は管理者権限も確認する。 */
	protected User user(HttpServletRequest request, boolean admin) {
		HttpSession session = request.getSession(false);
		User u = session == null ? null : (User) session.getAttribute("loginUser");
		if (u == null)
			throw new HttpError(401, "ログインしてください。");
		if (admin && !u.isAdmin())
			throw new HttpError(403, "管理者のみ利用できます。");
		return u;
	}

	protected long id(HttpServletRequest request, String name) {
		return FormInputValidator.id(request.getParameter(name), name);
	}

	protected int page(HttpServletRequest request) {
		if (request.getParameter("page") == null)
			return 1;
		long n = id(request, "page");
		if (n > 1000000)
			throw new IllegalArgumentException("ページ番号が不正です。");
		return (int) n;
	}

	protected void error(HttpServletRequest request, HttpServletResponse response, int code, String message)
			throws ServletException, IOException {
		response.setStatus(code);
		request.setAttribute("err", message);
		view(request, response, "error");
	}

	protected String sqlMessage(SQLException e) {
		return e.getSQLState() != null && e.getSQLState().startsWith("23") ? "登録内容が重複しているか、選択した情報が存在しません。"
				: "保存できませんでした。入力内容を保持しています。管理者へ連絡してください。";
	}
}

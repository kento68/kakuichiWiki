package servlet;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import dao.UserDAO;
import model.User;
import model.UserInfo;
import util.FormInputValidator;
import util.HttpError;
import util.PasswordUtil;

/** 管理者によるユーザー登録・更新。パスワード空欄は更新時のみ変更なし。 */
public class UserForm extends BaseServlet {
	private static final long serialVersionUID = 1L;

	@Override
	protected void get(HttpServletRequest request, HttpServletResponse response) throws Exception {
		user(request, true);
		UserInfo info = request.getParameter("id") == null ? new UserInfo() : new UserDAO().findOne(id(request, "id"));
		if (info == null)
			throw new HttpError(404, "ユーザーが見つかりません。");
		info.setPassword("");
		if (info.getId() == 0) {
			info.setActive(true);
			info.setRole("USER");
		}
		request.setAttribute("userinfo", info);
		view(request, response, "userform");
	}

	@Override
	protected void post(HttpServletRequest request, HttpServletResponse response) throws Exception {
		User actor = user(request, true);
		UserInfo info = new UserInfo();
		request.setAttribute("submitted", true);
		try {
			if (request.getParameter("id") != null && !request.getParameter("id").isBlank())
				info.setId(id(request, "id"));
			info.setLoginId(FormInputValidator.loginId(request.getParameter("loginId")));
			info.setUserName(FormInputValidator.text(request.getParameter("userName"), "名前", 80, true, false));
			info.setDepartment(FormInputValidator.text(request.getParameter("department"), "部署", 80, false, false));
			String role = request.getParameter("role");
			if (!"USER".equals(role) && !"ADMIN".equals(role))
				throw new IllegalArgumentException("権限を選択してください。");
			info.setRole(role);
			info.setActive("true".equals(request.getParameter("active")));
			String password = request.getParameter("password");
			if (info.getId() == 0 || (password != null && !password.isEmpty()))
				info.setPassword(PasswordUtil.hash(password));
			new UserDAO().save(info);
			request.getSession().setAttribute("flash", "ユーザー情報を保存しました。");
			redirect(request, response, "/admin/users");
		} catch (IllegalArgumentException e) {
			response.setStatus(400);
			request.setAttribute("err", e.getMessage());
			view(request, response, "userform");
		} catch (java.sql.SQLException e) {
			getServletContext().log("ユーザー保存に失敗しました。", e);
			response.setStatus(500);
			request.setAttribute("err", sqlMessage(e));
			view(request, response, "userform");
		}
	}
}

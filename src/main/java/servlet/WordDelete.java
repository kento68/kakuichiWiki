package servlet;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import dao.WordDAO;
import model.User;
import util.HttpError;

/** 管理者による用語の論理削除。表示時の版番号と照合する。 */
public class WordDelete extends BaseServlet {
	private static final long serialVersionUID = 1L;

	@Override
	protected void post(HttpServletRequest request, HttpServletResponse response) throws Exception {
		User u = user(request, true);
		if (!new WordDAO().deleteOne(id(request, "id"), id(request, "version"), u.getId()))
			throw new HttpError(409, "用語が更新または削除されています。再表示してください。");
		request.getSession().setAttribute("flash", "用語を削除しました。");
		redirect(request, response, "/words");
	}
}

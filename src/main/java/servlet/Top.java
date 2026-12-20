package servlet;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import dao.CategoryDAO;
import dao.WordDAO;

/** 公開トップ。新着記事とカテゴリをrequestへ渡す。 */
public class Top extends BaseServlet {
	private static final long serialVersionUID = 1L;

	@Override
	protected void get(HttpServletRequest request, HttpServletResponse response) throws Exception {
		request.setAttribute("wordlist", new WordDAO().findPage("", 0, 0, 1, 8));
		request.setAttribute("categorylist", new CategoryDAO().findAll());
		view(request, response, "top");
	}
}

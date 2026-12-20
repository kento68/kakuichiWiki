package servlet;

import java.util.List;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import dao.HistoryDAO;
import dao.WordDAO;
import model.WordHistoryInfo;
import model.WordInfo;
import util.HttpError;

/** 更新前の記事内容と編集操作の履歴を表示する。 */
public class HistoryList extends BaseServlet {
	private static final long serialVersionUID = 1L;

	@Override
	protected void get(HttpServletRequest request, HttpServletResponse response) throws Exception {
		long id = id(request, "wordId");
		WordInfo w = new WordDAO().findOne(id);
		if (w == null)
			throw new HttpError(404, "用語が見つかりません。");
		int page = page(request);
		List<WordHistoryInfo> list = new HistoryDAO().findPage(id, page);
		request.setAttribute("wordinfo", w);
		request.setAttribute("historylist", list);
		request.setAttribute("currentPage", page);
		request.setAttribute("hasNext", list.size() == 20);
		view(request, response, "historylist");
	}
}

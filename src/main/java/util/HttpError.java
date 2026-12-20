package util;

/** 不正URL・権限不足・対象なしをHTTPステータスへ変換する。 */
public class HttpError extends RuntimeException {
	private static final long serialVersionUID = 1L;
	public final int status;

	public HttpError(int status, String message) {
		super(message);
		this.status = status;
	}
}

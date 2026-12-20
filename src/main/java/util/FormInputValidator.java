package util;

import java.nio.charset.StandardCharsets;

/** DB保存前の必須・形式・長さチェック。JSを経由しない送信も検証する。 */
public final class FormInputValidator {
	private FormInputValidator() {
	}

	public static String text(String value, String label, int max, boolean required, boolean multiline) {
		String s = multiline ? FormValueNormalizer.multiline(value) : FormValueNormalizer.normalize(value);
		if (required && s.isEmpty())
			throw new IllegalArgumentException(label + "を入力してください。");
		if (s.codePointCount(0, s.length()) > max)
			throw new IllegalArgumentException(label + "は" + max + "文字以内です。");
		s.codePoints().forEach(cp -> {
			if ("<>\"'`\\;&|".indexOf(cp) >= 0 || (Character.isISOControl(cp) && !(multiline && cp == 10))
					|| Character.getType(cp) == Character.FORMAT || Character.getType(cp) == Character.LINE_SEPARATOR
					|| Character.getType(cp) == Character.PARAGRAPH_SEPARATOR || cp > 0xffff
					|| (cp >= 0xd800 && cp <= 0xdfff))
				throw new IllegalArgumentException(label + "に使用できない文字が含まれています。");
		});
		return s;
	}

	public static long id(String value, String label) {
		String s = FormValueNormalizer.normalize(value);
		if (!s.matches("[0-9]{1,18}"))
			throw new IllegalArgumentException(label + "が不正です。");
		long n = Long.parseLong(s);
		if (n < 1)
			throw new IllegalArgumentException(label + "が不正です。");
		return n;
	}

	public static String loginId(String value) {
		String s = text(value, "ログインID", 40, true, false);
		if (!s.matches("[A-Za-z0-9]+"))
			throw new IllegalArgumentException("ログインIDは半角英数字で入力してください。");
		return s;
	}

	/** BCryptの72バイト制限内で検証し、入力された秘密文字列を変換しない。 */
	public static String password(String value) {
		if (value == null || value.length() < 12 || value.getBytes(StandardCharsets.UTF_8).length > 72
				|| value.codePoints().anyMatch(cp -> Character.isISOControl(cp)))
			throw new IllegalArgumentException("パスワードは12文字以上、UTF-8で72バイト以内にしてください。");
		return value;
	}
}

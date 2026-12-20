package util;

import java.text.Normalizer;

/** 表記ゆれを防ぐ入力正規化。パスワードには使用しない。 */
public final class FormValueNormalizer {
	private FormValueNormalizer() {
	}

	// 全角英数字・記号・空白のみを半角化し、通常の日本語は保持する。
	public static String normalize(String value) {
		if (value == null)
			return "";
		StringBuilder out = new StringBuilder();
		// 全角スペース以外の空白文字（NBSP等）も半角へ統一し、名前の見えない表記差を防ぐ。
		value.codePoints().forEach(cp -> out.appendCodePoint(Character.getType(cp) == Character.SPACE_SEPARATOR ? 32
				: cp >= 0xff01 && cp <= 0xff5e ? cp - 0xfee0 : cp));
		return out.toString().trim().replaceAll(" +", " ");
	}

	/** 複数行の説明文では改行を保持し、各行の前後空白を整理する。 */
	public static String multiline(String value) {
		String normalized = normalize(value == null ? "" : value.replace("\r\n", "\n").replace('\r', '\n'));
		return String.join("\n", normalized.lines().map(FormValueNormalizer::normalize).toArray(String[]::new));
	}

	/** 読み方はひらがなもカタカナへ変換し、濁点を含む半角カタカナに統一する。 */
	public static String reading(String value) {
		String normalized = normalize(value);
		StringBuilder out = new StringBuilder();
		normalized.codePoints().forEach(cp -> {
			int katakana = cp >= 0x3041 && cp <= 0x3096 ? cp + 0x60 : cp;
			String full = new String(Character.toChars(katakana));
			String match = null;
			for (char half = 0xff61; half <= 0xff9f && match == null; half++) {
				String h = String.valueOf(half);
				if (Normalizer.normalize(h, Normalizer.Form.NFKC).equals(full))
					match = h;
				for (char mark : new char[] { 0xff9e, 0xff9f })
					if (Normalizer.normalize(h + mark, Normalizer.Form.NFKC).equals(full))
						match = h + mark;
			}
			out.append(match == null ? full : match);
		});
		return out.toString();
	}
}

package util;

import java.io.Console;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;

/** 初期管理者のINSERT SQLを作成するCLI。固定パスワードや平文をファイルへ残さない。 */
public final class BootstrapAdmin {
	private BootstrapAdmin() {
	}

	public static void main(String[] args) throws Exception {
		if (args.length != 1)
			throw new IllegalArgumentException("出力するSQLのパスを1つ指定してください。");
		Console console = System.console();
		if (console == null)
			throw new IllegalStateException("通常の端末から実行してください。パスワードを引数で指定しないでください。");
		String id = FormInputValidator.loginId(console.readLine("ログインID（半角英数字）: "));
		String name = FormInputValidator.text(console.readLine("表示名: "), "表示名", 80, true, false);
		char[] password = console.readPassword("初期パスワード（12文字以上）: ");
		char[] confirmation = console.readPassword("初期パスワード（再入力）: ");
		try {
			if (password == null || confirmation == null || !Arrays.equals(password, confirmation))
				throw new IllegalArgumentException("パスワードが一致しません。");
			String hash = PasswordUtil.hash(new String(password));
			String sql = "USE kakuichiWiki;\n-- usersが空のときだけ初期管理者を登録する。\nINSERT INTO users(login_id,password,user_name,role,active) SELECT '"
					+ id + "','" + hash + "','" + name + "','ADMIN',TRUE WHERE NOT EXISTS(SELECT 1 FROM users);\n";
			Files.writeString(Path.of(args[0]), sql, StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW);
			console.printf("SQLを作成しました。DBへ適用後は安全に保管または削除してください。%n");
		} finally {
			if (password != null)
				Arrays.fill(password, '\0');
			if (confirmation != null)
				Arrays.fill(confirmation, '\0');
		}
	}
}

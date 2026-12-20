package util;

import org.mindrot.jbcrypt.BCrypt;

/** パスワードのBCryptハッシュ化・照合を一箇所で扱う。 */
public final class PasswordUtil {
	private PasswordUtil() {
	}

	public static String hash(String password) {
		return BCrypt.hashpw(FormInputValidator.password(password), BCrypt.gensalt(12));
	}

	public static boolean verify(String password, String hash) {
		if (password == null || password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72 || hash == null)
			return false;
		try {
			return BCrypt.checkpw(password, hash);
		} catch (IllegalArgumentException e) {
			return false;
		}
	}
}

package dev.hiconic.platescript;

/** Rejects the retired prefix-call spelling at the template boundary. The semantic resolver may
 * still use its compact prefix notation as an internal lowering representation. */
public final class PlateScriptSurfaceValidator {
	private PlateScriptSurfaceValidator() {}

	public static boolean hasRetiredPrefixCall(String source) {
		char quote = 0;
		for (int i = 0; i < source.length(); i++) {
			char c = source.charAt(i);
			if (quote != 0) {
				if (c == quote && (i == 0 || source.charAt(i - 1) != '\\')) quote = 0;
				continue;
			}
			if (c == '"' || c == '\'') { quote = c; continue; }
			if (c != '(') continue;
			int start = i + 1;
			while (start < source.length() && Character.isWhitespace(source.charAt(start))) start++;
			if (start >= source.length() || !Character.isJavaIdentifierStart(source.charAt(start))) continue;
			int end = start + 1;
			while (end < source.length() && (Character.isJavaIdentifierPart(source.charAt(end))
					|| source.charAt(end) == '-' || source.charAt(end) == '.')) end++;
			if (end >= source.length() || !Character.isWhitespace(source.charAt(end))) continue;
			int next = end;
			while (next < source.length() && Character.isWhitespace(source.charAt(next))) next++;
			if (next >= source.length()) continue;
			char following = source.charAt(next);
			// Parenthesized infix expressions and calls are ordinary PlateScript.
			if ("+-*/%<>=!&|?:,.)[".indexOf(following) >= 0) continue;
			if ((source.startsWith("const", start) || source.startsWith("let", start))
					&& source.substring(0, i).stripTrailing().matches("(?s).*\\bforeach")) continue;
			return true;
		}
		return false;
	}
}

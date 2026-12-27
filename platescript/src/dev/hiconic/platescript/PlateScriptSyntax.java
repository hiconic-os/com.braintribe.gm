package dev.hiconic.platescript;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


/** Structural recognition of PlateScript expressions before model binding. */
public final class PlateScriptSyntax {
	public record Infix(PlateScriptOperatorForm operator, int position, String left, String right) {}
	public record Conditional(String condition, String thenBranch, String elseBranch) {}
	public record Binding(String keyword, String name, String typeName, String value) {}
	public record Control(String keyword, String argument, String body) {}
	public record Iteration(boolean mutable, String name, String valueName, String collection) {}
	public record SwitchClause(String name, String match, String body) {}
	public record RepeatArguments(String count, String indexName) {}
	private static final Pattern BINDING = Pattern.compile("^(let|const)\\s+([A-Za-z_][A-Za-z0-9_]*)(?:\\s*:\\s*([A-Za-z_][A-Za-z0-9_.,<>\\s]*?))?\\s*=\\s*(.+)$", Pattern.DOTALL);
	private static final Pattern ITERATION = Pattern.compile("^(?:(let|const)\\s+)?([A-Za-z_][A-Za-z0-9_]*)\\s+of\\s+(.+)$", Pattern.DOTALL);
	private static final Pattern MAP_ITERATION = Pattern.compile("^(let|const)\\s+([A-Za-z_][A-Za-z0-9_]*)\\s*,\\s*\\1\\s+([A-Za-z_][A-Za-z0-9_]*)\\s+of\\s+(.+)$", Pattern.DOTALL);
	private static final List<List<PlateScriptOperatorForm>> BINARY = java.util.stream.IntStream.rangeClosed(1, 6)
			.mapToObj(precedence -> PlateScriptOperatorForms.all().stream()
					.filter(form -> form.arity() == PlateScriptOperatorForm.Arity.BINARY && form.precedence() == precedence)
					.toList()).toList();

	private PlateScriptSyntax() {}

	public static boolean hasTopLevelSequence(String expression) {
		return topLevel(expression, ";", false) >= 0;
	}

	public static String blockBody(String source) {
		return source.startsWith("{") && matching(source, 0, '{', '}') == source.length() - 1
				? source.substring(1, source.length() - 1) : null;
	}

	public static List<String> statements(String body) {
		return split(body, ';').stream().filter(statement -> !statement.isBlank()).toList();
	}

	public static Binding binding(String source) {
		Matcher matcher = BINDING.matcher(source);
		return matcher.matches() ? new Binding(matcher.group(1), matcher.group(2),
				matcher.group(3) == null ? null : matcher.group(3).replaceAll("\\s+", ""), matcher.group(4).trim()) : null;
	}

	public static Control controlParts(String source) {
		for (String keyword : List.of("foreach", "while", "repeat", "if", "switch")) {
			if (!source.startsWith(keyword)) continue;
			int open = keyword.length();
			while (open < source.length() && Character.isWhitespace(source.charAt(open))) open++;
			if (open >= source.length() || source.charAt(open) != '(') continue;
			int close = matching(source, open, '(', ')');
			if (close < 0) continue;
			String tail = source.substring(close + 1).trim();
			if (!tail.isEmpty()) return new Control(keyword, source.substring(open + 1, close).trim(), tail);
		}
		return null;
	}

	public static Iteration iteration(String source) {
		Matcher pair = MAP_ITERATION.matcher(source);
		if (pair.matches())
			return pair.group(2).equals(pair.group(3)) ? null
					: new Iteration("let".equals(pair.group(1)), pair.group(2), pair.group(3), pair.group(4).trim());
		Matcher matcher = ITERATION.matcher(source);
		return matcher.matches() ? new Iteration("let".equals(matcher.group(1)), matcher.group(2), null, matcher.group(3).trim()) : null;
	}

	public static String controlBody(String source) {
		String body = source.trim();
		return blockBody(body) == null ? "{" + body + "}" : body;
	}

	public static int elsePosition(String source) { return suffixElse(source); }

	public static List<SwitchClause> switchClauses(String source) {
		String body = blockBody(source);
		if (body == null) return null;
		List<SwitchClause> clauses = new ArrayList<>();
		for (String clause : statements(body)) {
			int colon = topLevel(clause, ":", false);
			if (colon < 0) return null;
			String head = clause.substring(0, colon).trim();
			String result = clause.substring(colon + 1).trim();
			if (head.startsWith("case ")) clauses.add(new SwitchClause("case", head.substring(5).trim(), controlBody(result)));
			else if (head.startsWith("when ")) clauses.add(new SwitchClause("when", head.substring(5).trim(), controlBody(result)));
			else if (head.equals("default")) clauses.add(new SwitchClause("default", null, controlBody(result)));
			else return null;
		}
		return clauses;
	}

	public static RepeatArguments repeatArguments(String source) {
		List<String> arguments = split(source, ',');
		if (arguments.size() == 1) return new RepeatArguments(arguments.getFirst(), null);
		if (arguments.size() != 2) return null;
		String name = arguments.get(1).trim().replaceFirst("^index\\s*:\\s*", "");
		return name.matches("[A-Za-z_][A-Za-z0-9_]*")
				? new RepeatArguments(arguments.getFirst(), name) : null;
	}

	public static Conditional conditional(String source) {
		int question = topLevel(source, "?", false);
		if (question <= 0) return null;
		int colon = pairedColon(source, question + 1);
		if (colon < 0) return null;
		return new Conditional(source.substring(0, question).trim(),
				source.substring(question + 1, colon).trim(), source.substring(colon + 1).trim());
	}

	public static Infix infix(String source) {
		for (List<PlateScriptOperatorForm> level : BINARY) {
			int index = -1;
			PlateScriptOperatorForm operator = null;
			for (PlateScriptOperatorForm candidate : level) {
				int found = topLevel(source, candidate.symbol(), true);
				if (found > index) { index = found; operator = candidate; }
			}
			if (index > 0) return new Infix(operator, index, source.substring(0, index).trim(),
					source.substring(index + operator.symbol().length()).trim());
		}
		return null;
	}

	private static int suffixElse(String source) {
		if (!source.startsWith("{")) return -1;
		int close = matching(source, 0, '{', '}');
		if (close < 0) return -1;
		int cursor = close + 1;
		while (cursor < source.length() && Character.isWhitespace(source.charAt(cursor))) cursor++;
		return source.startsWith("else", cursor) ? cursor : -1;
	}

	private static int pairedColon(String source, int start) {
		int nested = 0, parentheses = 0, braces = 0, brackets = 0;
		char quote = 0;
		for (int index = start; index < source.length(); index++) {
			char ch = source.charAt(index);
			if (quote != 0) { if (ch == quote && (index == 0 || source.charAt(index - 1) != '\\')) quote = 0; continue; }
			if (ch == '\'' || ch == '"') { quote = ch; continue; }
			if (ch == '(') { parentheses++; continue; }
			if (ch == ')') { parentheses--; continue; }
			if (ch == '{') { braces++; continue; }
			if (ch == '}') { braces--; continue; }
			if (ch == '[') { brackets++; continue; }
			if (ch == ']') { brackets--; continue; }
			if (parentheses != 0 || braces != 0 || brackets != 0) continue;
			if (ch == '?') nested++;
			else if (ch == ':' && nested-- == 0) return index;
		}
		return -1;
	}

	private static List<String> split(String source, char separator) {
		List<String> result = new ArrayList<>();
		int start = 0;
		for (int index = 0; index < source.length(); index++) {
			if (source.charAt(index) == separator && topLevel(source.substring(start, index + 1), String.valueOf(separator), true) == index - start) {
				result.add(source.substring(start, index).trim());
				start = index + 1;
			}
		}
		result.add(source.substring(start).trim());
		return result;
	}

	private static int topLevel(String source, String target, boolean rightmost) {
		int found = -1, parentheses = 0, braces = 0, brackets = 0;
		char quote = 0;
		for (int index = 0; index <= source.length() - target.length(); index++) {
			char ch = source.charAt(index);
			if (quote != 0) { if (ch == quote && (index == 0 || source.charAt(index - 1) != '\\')) quote = 0; continue; }
			if (ch == '\'' || ch == '"') { quote = ch; continue; }
			if (ch == '(') { parentheses++; continue; }
			if (ch == ')') { parentheses--; continue; }
			if (ch == '{') { braces++; continue; }
			if (ch == '}') { braces--; continue; }
			if (ch == '[') { brackets++; continue; }
			if (ch == ']') { brackets--; continue; }
			if (parentheses != 0 || braces != 0 || brackets != 0 || !source.startsWith(target, index)) continue;
			if ((target.equals("|") && (index > 0 && source.charAt(index - 1) == '|' || index + 1 < source.length() && source.charAt(index + 1) == '|'))
					|| (target.equals("<") && index + 1 < source.length() && source.charAt(index + 1) == '=')
					|| (target.equals(">") && index + 1 < source.length() && source.charAt(index + 1) == '=')
					|| (target.equals("-") && (index == 0 || "+-*/<>=!&|?:,(".indexOf(source.charAt(index - 1)) >= 0))
					|| (target.equals("=") && (index > 0 && "=!<>".indexOf(source.charAt(index - 1)) >= 0 || index + 1 < source.length() && source.charAt(index + 1) == '='))) continue;
			found = index;
			if (!rightmost) break;
			index += target.length() - 1;
		}
		return found;
	}

	private static int matching(String source, int open, char opening, char closing) {
		int depth = 0;
		char quote = 0;
		for (int index = open; index < source.length(); index++) {
			char ch = source.charAt(index);
			if (quote != 0) { if (ch == quote && (index == 0 || source.charAt(index - 1) != '\\')) quote = 0; continue; }
			if (ch == '\'' || ch == '"') { quote = ch; continue; }
			if (ch == opening) depth++;
			if (ch == closing && --depth == 0) return index;
		}
		return -1;
	}
}

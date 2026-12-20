package dev.hiconic.template.impl.parser;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import dev.hiconic.template.api.OperatorForm;
import dev.hiconic.template.api.StandardOperatorForms;

/**
 * Lowers only the modern surface grammar to existing modeled expression forms.
 * The classic parser and all expression experts remain the semantic authority.
 */
final class ModernExpressionSyntax {
	private static final Pattern BINDING = Pattern.compile("^(let|const)\\s+([A-Za-z_][A-Za-z0-9_]*)(?:\\s*:\\s*([A-Za-z_][A-Za-z0-9_.,<>\\s]*?))?\\s*=\\s*(.+)$", Pattern.DOTALL);
	private static final Pattern ITERATION = Pattern.compile("^(?:(let|const)\\s+)?([A-Za-z_][A-Za-z0-9_]*)\\s+of\\s+(.+)$", Pattern.DOTALL);
	private static final List<List<OperatorForm>> BINARY = java.util.stream.IntStream.rangeClosed(1, 6)
			.mapToObj(precedence -> StandardOperatorForms.all().stream()
					.filter(form -> form.arity() == OperatorForm.Arity.BINARY && form.precedence() == precedence)
					.toList()).toList();

	private ModernExpressionSyntax() {}

	static boolean hasTopLevelSequence(String expression) {
		return topLevel(expression, ";", false) >= 0;
	}

	/** Returns null when the expression already belongs to the classic-compatible subset. */
	static String lower(String expression) {
		String source = expression.trim();
		if (source.isEmpty()) return null;
		if (source.startsWith("function ") || source.startsWith("operator "))
			return "(" + source + ")";
		// Angle brackets in typed collection literals belong to the type, not to comparisons.
		if (source.startsWith("list<") || source.startsWith("set<") || source.startsWith("map<")) return null;
		if (source.startsWith("{") && matching(source, 0, '{', '}') == source.length() - 1)
			return block(source.substring(1, source.length() - 1));
		Matcher binding = BINDING.matcher(source);
		if (binding.matches())
			return "(" + binding.group(1) + " " + binding.group(2)
					+ (binding.group(3) == null ? "" : " :" + binding.group(3).replaceAll("\\s+", ""))
					+ " " + value(binding.group(4)) + ")";
		String control = control(source);
		if (control != null) return control;
		// Assignment owns its complete right-hand expression; lower operators only after resolving the target.
		if (assignment(source)) return null;
		int question = topLevel(source, "?", false);
		if (question > 0) {
			int colon = pairedColon(source, question + 1);
			if (colon < 0) return source; // Let the resolver report the malformed expression.
			return "(if " + value(source.substring(0, question)) + " "
					+ value(source.substring(question + 1, colon)) + " " + value(source.substring(colon + 1)) + ")";
		}
		for (List<OperatorForm> level : BINARY) {
			int index = -1;
			OperatorForm operator = null;
			for (OperatorForm candidate : level) {
				int found = topLevel(source, candidate.symbol(), true);
				if (found > index) { index = found; operator = candidate; }
			}
			if (index <= 0) continue;
			String left = value(source.substring(0, index));
			String right = value(source.substring(index + operator.symbol().length()));
			return switch (operator.lowering()) {
				case SHORT_CIRCUIT_OR -> "(if " + left + " true " + right + ")";
				case SHORT_CIRCUIT_AND -> "(if " + left + " " + right + " false)";
				case DIRECT -> function(operator, left, right);
				case NEGATE -> throw new IllegalStateException("Unary operator in binary precedence table");
			};
		}
		if (source.startsWith("!") && !source.startsWith("!="))
			return StandardOperatorForms.bySymbol("!").function() + "("
					+ StandardOperatorForms.bySymbol("!").operands().getFirst() + ": "
					+ value(source.substring(1)) + ")";
		if (source.startsWith("-") && source.length() > 1 && !Character.isDigit(source.charAt(1))) {
			OperatorForm negate = StandardOperatorForms.bySymbol("-", OperatorForm.Arity.UNARY);
			return negate.function() + "(0, " + value(source.substring(1)) + ")";
		}
		if (source.startsWith("(") && matching(source, 0, '(', ')') == source.length() - 1) {
			String inside = source.substring(1, source.length() - 1).trim();
			if (assignment(inside)) return inside;
			String lowered = lower(inside);
			if (lowered != null) return lowered;
			if (!inside.contains(" ")) return inside;
		}
		return null;
	}

	private static String function(OperatorForm operator, String left, String right) {
		return operator.function() + "(" + left + ", " + right + ")";
	}

	private static String value(String source) {
		String trimmed = source.trim();
		if (trimmed.startsWith("function ") || trimmed.startsWith("operator "))
			return "(" + trimmed + ")";
		if (assignment(trimmed)) return "(" + trimmed + ")";
		// A structured value is resolved from its expected model type by the semantic parser.
		if (trimmed.startsWith("{") && (trimmed.equals("{}") || trimmed.matches("(?s)^\\{\\s*(?:[A-Za-z_][A-Za-z0-9_]*|\"[^\"]+\"|'[^']+')\\s*:.*")))
			return trimmed;
		String lowered = lower(trimmed);
		return lowered == null ? trimmed : lowered;
	}

	private static boolean indexAssignment(String source) {
		return assignment(source) && source.substring(0, topLevel(source, "=", false)).trim().endsWith("]");
	}

	private static boolean assignment(String source) {
		if (source.startsWith("let ") || source.startsWith("const ")) return false;
		int equals = topLevel(source, "=", false);
		return equals > 0
				&& (equals == 0 || "=!<>".indexOf(source.charAt(equals - 1)) < 0)
				&& (equals + 1 == source.length() || source.charAt(equals + 1) != '=');
	}

	private static String block(String body) {
		List<String> statements = split(body, ';');
		StringBuilder result = new StringBuilder("(block");
		for (String statement : statements) {
			if (!statement.isBlank()) result.append(' ').append(value(statement));
		}
		return result.append(')').toString();
	}

	private static String control(String source) {
		for (String keyword : List.of("foreach", "while", "repeat", "if", "switch")) {
			if (!source.startsWith(keyword)) continue;
			int open = keyword.length();
			while (open < source.length() && Character.isWhitespace(source.charAt(open))) open++;
			if (open >= source.length() || source.charAt(open) != '(') continue;
			int close = matching(source, open, '(', ')');
			if (close < 0) return source;
			String argument = source.substring(open + 1, close).trim();
			String tail = source.substring(close + 1).trim();
			if (keyword.equals("switch")) return switchControl(argument, tail);
			if (tail.isEmpty()) return null; // An ordinary function call.
			if (keyword.equals("if")) {
				int elseAt = suffixElse(tail);
				String yes = elseAt < 0 ? tail : tail.substring(0, elseAt).trim();
				String no = elseAt < 0 ? "{}" : tail.substring(elseAt + 4).trim();
				return "ifStatement(" + value(argument) + ", " + neutralBody(yes) + ", " + neutralBody(no) + ")";
			}
			if (keyword.equals("while")) return "(while " + value(argument) + " " + neutralBody(tail) + ")";
			if (keyword.equals("repeat")) return "(repeat " + value(argument) + " " + neutralBody(tail) + ")";
			Matcher iteration = ITERATION.matcher(argument);
			if (iteration.matches())
				return "(for-each " + value(iteration.group(3)) + " "
						+ (iteration.group(1) == null ? "" : iteration.group(1) + " ")
						+ iteration.group(2) + " " + neutralBody(tail) + ")";
			return source;
		}
		return null;
	}

	private static String switchControl(String selector, String tail) {
		if (!tail.startsWith("{") || matching(tail, 0, '{', '}') != tail.length() - 1) return tail.isEmpty() ? null : tail;
		StringBuilder result = new StringBuilder("(switch ").append(value(selector));
		for (String clause : split(tail.substring(1, tail.length() - 1), ';')) {
			if (clause.isBlank()) continue;
			String item = clause.trim();
			int colon = topLevel(item, ":", false);
			if (colon < 0) return item;
			String head = item.substring(0, colon).trim();
			String body = item.substring(colon + 1).trim();
			if (head.startsWith("case ")) result.append(" (case ").append(value(head.substring(5))).append(' ').append(neutralBody(body)).append(')');
			else if (head.equals("default")) result.append(" (default ").append(neutralBody(body)).append(')');
			else return item;
		}
		return result.append(')').toString();
	}

	private static String neutralBody(String source) {
		String body = source.trim();
		if (body.startsWith("{") && matching(body, 0, '{', '}') == body.length() - 1)
			return block(body.substring(1, body.length() - 1) + "; (emit null)");
		return block(body + "; (emit null)");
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

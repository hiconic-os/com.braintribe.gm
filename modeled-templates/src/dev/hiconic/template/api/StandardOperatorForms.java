package dev.hiconic.template.api;

import java.util.List;

import dev.hiconic.template.api.OperatorForm.Arity;

/** The modern dialect's operator vocabulary, shared by parsing and syntax exploration. */
public final class StandardOperatorForms {
	private static final List<OperatorForm> FORMS = List.of(
			binary("or", "||", 1, "left", "right", OperatorForm.Lowering.SHORT_CIRCUIT_OR),
			binary("and", "&&", 2, "left", "right", OperatorForm.Lowering.SHORT_CIRCUIT_AND),
			binary("eq", "==", 3, "left", "right"),
			binary("ne", "!=", 3, "left", "right"),
			binary("le", "<=", 4, "left", "right"),
			binary("ge", ">=", 4, "left", "right"),
			binary("lt", "<", 4, "left", "right"),
			binary("gt", ">", 4, "left", "right"),
			binary("add", "+", 5, "left", "right"),
			binary("subtract", "-", 5, "left", "right"),
			binary("multiply", "*", 6, "left", "right"),
			binary("divide", "/", 6, "left", "right"),
			new OperatorForm("not", "!", Arity.UNARY, 7, List.of("operand"), OperatorForm.Lowering.DIRECT),
			new OperatorForm("subtract", "-", Arity.UNARY, 7, List.of("right"), OperatorForm.Lowering.NEGATE),
			new OperatorForm("if", "?:", Arity.TERNARY, 0,
					List.of("condition", "thenValue", "elseValue"), OperatorForm.Lowering.DIRECT));

	private StandardOperatorForms() {}

	public static List<OperatorForm> all() { return FORMS; }

	public static OperatorForm byFunction(String function) {
		return FORMS.stream().filter(form -> form.function().equals(function)).findFirst().orElse(null);
	}

	public static OperatorForm bySymbol(String symbol) {
		return FORMS.stream().filter(form -> form.symbol().equals(symbol)).findFirst().orElse(null);
	}

	public static OperatorForm bySymbol(String symbol, Arity arity) {
		return FORMS.stream().filter(form -> form.symbol().equals(symbol) && form.arity() == arity)
				.findFirst().orElse(null);
	}

	private static OperatorForm binary(String function, String symbol, int precedence, String left, String right) {
		return binary(function, symbol, precedence, left, right, OperatorForm.Lowering.DIRECT);
	}

	private static OperatorForm binary(String function, String symbol, int precedence, String left, String right,
			OperatorForm.Lowering lowering) {
		return new OperatorForm(function, symbol, Arity.BINARY, precedence, List.of(left, right), lowering);
	}
}

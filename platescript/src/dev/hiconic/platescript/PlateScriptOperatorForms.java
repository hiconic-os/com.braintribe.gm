package dev.hiconic.platescript;

import java.util.List;

import dev.hiconic.platescript.PlateScriptOperatorForm.Arity;

/** PlateScript's operator vocabulary, shared by parsing and syntax exploration. */
public final class PlateScriptOperatorForms {
	private static final List<PlateScriptOperatorForm> FORMS = List.of(
			binary("or", "||", 1, "left", "right", PlateScriptOperatorForm.Lowering.SHORT_CIRCUIT_OR),
			binary("and", "&&", 2, "left", "right", PlateScriptOperatorForm.Lowering.SHORT_CIRCUIT_AND),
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
			binary("modulo", "%", 6, "left", "right"),
			new PlateScriptOperatorForm("not", "!", Arity.UNARY, 7, List.of("operand"), PlateScriptOperatorForm.Lowering.DIRECT),
			new PlateScriptOperatorForm("subtract", "-", Arity.UNARY, 7, List.of("right"), PlateScriptOperatorForm.Lowering.NEGATE),
			new PlateScriptOperatorForm("if", "?:", Arity.TERNARY, 0,
					List.of("condition", "thenValue", "elseValue"), PlateScriptOperatorForm.Lowering.DIRECT));

	private PlateScriptOperatorForms() {}

	public static List<PlateScriptOperatorForm> all() { return FORMS; }

	public static PlateScriptOperatorForm byFunction(String function) {
		return FORMS.stream().filter(form -> form.function().equals(function)).findFirst().orElse(null);
	}

	public static PlateScriptOperatorForm bySymbol(String symbol) {
		return FORMS.stream().filter(form -> form.symbol().equals(symbol)).findFirst().orElse(null);
	}

	public static PlateScriptOperatorForm bySymbol(String symbol, Arity arity) {
		return FORMS.stream().filter(form -> form.symbol().equals(symbol) && form.arity() == arity)
				.findFirst().orElse(null);
	}

	private static PlateScriptOperatorForm binary(String function, String symbol, int precedence, String left, String right) {
		return binary(function, symbol, precedence, left, right, PlateScriptOperatorForm.Lowering.DIRECT);
	}

	private static PlateScriptOperatorForm binary(String function, String symbol, int precedence, String left, String right,
			PlateScriptOperatorForm.Lowering lowering) {
		return new PlateScriptOperatorForm(function, symbol, Arity.BINARY, precedence, List.of(left, right), lowering);
	}
}

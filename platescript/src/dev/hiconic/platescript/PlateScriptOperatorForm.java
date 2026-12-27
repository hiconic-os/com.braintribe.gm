package dev.hiconic.platescript;

import java.util.List;

/** Surface syntax for an operator. Direct forms bind operand names to the concrete descriptor's properties. */
public record PlateScriptOperatorForm(String function, String symbol, Arity arity, int precedence,
		List<String> operands, Lowering lowering) {
	public enum Arity { UNARY, BINARY, TERNARY }
	public enum Lowering { DIRECT, SHORT_CIRCUIT_AND, SHORT_CIRCUIT_OR, NEGATE }

	public PlateScriptOperatorForm {
		operands = List.copyOf(operands);
		if (operands.size() != arity.ordinal() + 1)
			throw new IllegalArgumentException("Operand count does not match " + arity + ": " + function);
		if (operands.stream().anyMatch(name -> name == null || name.isBlank())
				|| operands.stream().distinct().count() != operands.size())
			throw new IllegalArgumentException("Invalid operand names for " + function);
		if ((lowering == Lowering.SHORT_CIRCUIT_AND || lowering == Lowering.SHORT_CIRCUIT_OR)
				&& arity != Arity.BINARY || lowering == Lowering.NEGATE && arity != Arity.UNARY)
			throw new IllegalArgumentException("Lowering does not match operator arity: " + function);
	}
}

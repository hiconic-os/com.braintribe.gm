package dev.hiconic.platescript;

/** Host-specific leaf operations. The language engine owns scopes and control flow. */
@FunctionalInterface
public interface ExpressionExpert {
	Object evaluate(Object expression, EvaluationContext context);

	interface EvaluationContext {
		Object variable(String name);
		Object evaluate(Object expression);
	}
}

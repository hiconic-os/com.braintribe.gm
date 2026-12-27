package dev.hiconic.template.api;

import com.braintribe.gm.model.reason.Maybe;
import com.braintribe.model.generic.reflection.GenericModelType;

import dev.hiconic.template.model.core.ExpressionFormDefinition;

/** Parses one modeled expression form from its PlateScript call syntax. The parser supplies syntax;
 * the expert supplies meaning. */
@FunctionalInterface
public interface ExpressionFormExpert {
	Maybe<Result> parse(String source, Context context);

	record Result(Object value, GenericModelType type) {}

	interface Context {
		Maybe<Result> parseValue(String source);
		void enterScope(ExpressionFormDefinition definition);
		void exitScope();
	}
}

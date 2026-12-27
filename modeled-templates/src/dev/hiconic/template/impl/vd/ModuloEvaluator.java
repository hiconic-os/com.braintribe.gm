package dev.hiconic.template.impl.vd;

import com.braintribe.gm.model.reason.Maybe;
import com.braintribe.gm.model.reason.essential.InvalidArgument;

import dev.hiconic.template.api.TemplateEvaluationContext;
import dev.hiconic.template.model.core.vd.Modulo;

public class ModuloEvaluator extends AbstractArithmeticEvaluator<Modulo> {
	@Override
	public Maybe<Number> transform(TemplateEvaluationContext context, Modulo modulo) {
		try {
			return Maybe.complete(NumericOperations.modulo(modulo.getLeft(), modulo.getRight()));
		} catch (ArithmeticException e) {
			return Maybe.empty(InvalidArgument.create(e.getMessage()));
		}
	}
}

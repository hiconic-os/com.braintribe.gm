package dev.hiconic.template.impl.vd;

import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import com.braintribe.gm.model.reason.Maybe;

import dev.hiconic.template.api.TemplateEvaluationContext;
import dev.hiconic.template.api.VdEvaluator;
import dev.hiconic.template.impl.TemplateValues;
import dev.hiconic.template.model.core.vd.ExpressionBlock;

public class ExpressionBlockEvaluator implements VdEvaluator<ExpressionBlock, Object> {
	@Override
	public Maybe<Object> transform(TemplateEvaluationContext context, ExpressionBlock block) {
		AtomicReference<Object> result = new AtomicReference<>();
		context.withVariables(Map.of(), () -> {
			for (Object expression : block.getExpressions())
				result.set(TemplateValues.evaluate(context, expression));
		});
		return Maybe.complete(result.get());
	}
}

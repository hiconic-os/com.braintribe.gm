package dev.hiconic.template.impl.vd;

import com.braintribe.gm.model.reason.Maybe;

import dev.hiconic.template.api.TemplateEvaluationContext;
import dev.hiconic.template.api.VdEvaluator;
import dev.hiconic.template.model.core.output.Neutral;
import dev.hiconic.template.model.core.vd.EmitValue;

public class EmitValueEvaluator implements VdEvaluator<EmitValue, Neutral> {
	@Override
	public Maybe<Neutral> transform(TemplateEvaluationContext context, EmitValue emit) {
		context.evaluate(emit.getOutput());
		return Maybe.complete(Neutral.T.create());
	}
}

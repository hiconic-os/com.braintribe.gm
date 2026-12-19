package dev.hiconic.template.impl.vd;

import com.braintribe.gm.model.reason.Maybe;

import dev.hiconic.template.api.TemplateEvaluationContext;
import dev.hiconic.template.api.VdEvaluator;
import dev.hiconic.template.model.core.decl.FunctionDefinition;
import dev.hiconic.template.model.core.output.Neutral;

/** Definitions are bound statically to calls and do not emit template output. */
public class FunctionDefinitionEvaluator implements VdEvaluator<FunctionDefinition, Neutral> {
	@Override
	public Maybe<Neutral> transform(TemplateEvaluationContext context, FunctionDefinition definition) {
		return Maybe.complete(Neutral.T.create());
	}
}

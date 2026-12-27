package dev.hiconic.template.impl.vd;

import com.braintribe.gm.model.reason.Maybe;
import com.braintribe.model.generic.value.ValueDescriptor;

import dev.hiconic.template.api.TemplateEvaluationContext;
import dev.hiconic.template.api.VdEvaluator;
import dev.hiconic.template.impl.TemplateValues;
import dev.hiconic.template.model.core.output.Neutral;
import dev.hiconic.template.model.core.vd.DiscardOutput;

public class DiscardOutputEvaluator implements VdEvaluator<DiscardOutput, Neutral> {
	@Override
	public Maybe<Neutral> transform(TemplateEvaluationContext context, DiscardOutput discard) {
		ValueDescriptor descriptor = DiscardOutput.value.property().getVdDirect(discard);
		TemplateValues.evaluate(context, descriptor == null ? discard.getValue() : descriptor);
		return Maybe.complete(Neutral.T.create());
	}
}

package dev.hiconic.template.impl.vd;

import com.braintribe.gm.model.reason.Maybe;
import com.braintribe.model.generic.value.ValueDescriptor;

import dev.hiconic.template.api.TemplateEvaluationContext;
import dev.hiconic.template.api.VdEvaluator;
import dev.hiconic.template.impl.TemplateValues;
import dev.hiconic.template.model.core.vd.Bind;

public class BindEvaluator implements VdEvaluator<Bind, Object> {
	@Override
	public Maybe<Object> transform(TemplateEvaluationContext context, Bind bind) {
		ValueDescriptor descriptor = Bind.value.property().getVdDirect(bind);
		Object value = descriptor == null ? bind.getValue() : context.evaluate(descriptor);
		value = TemplateValues.evaluate(context, value);
		context.declareVariable(bind.getSymbol(), value);
		return Maybe.complete(value);
	}
}

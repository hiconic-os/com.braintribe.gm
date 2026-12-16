package dev.hiconic.template.impl.vd;

import java.util.Objects;

import com.braintribe.gm.model.reason.Maybe;
import com.braintribe.gm.model.reason.essential.InvalidArgument;
import com.braintribe.model.generic.reflection.Property;
import com.braintribe.model.generic.value.ValueDescriptor;

import dev.hiconic.template.api.TemplateEvaluationContext;
import dev.hiconic.template.api.VdEvaluator;
import dev.hiconic.template.impl.TemplateValues;
import dev.hiconic.template.model.core.vd.SwitchChoice;
import dev.hiconic.template.model.core.vd.SwitchChoiceKind;
import dev.hiconic.template.model.core.vd.SwitchValue;

public class SwitchValueEvaluator implements VdEvaluator<SwitchValue, Object> {
	@Override
	public Maybe<Object> transform(TemplateEvaluationContext context, SwitchValue expression) {
		Object selector = value(context, expression, SwitchValue.selector.property());
		SwitchChoice fallback = null;
		for (SwitchChoice choice : expression.getChoices()) {
			if (choice.getKind() == SwitchChoiceKind.DEFAULT) {
				fallback = choice;
				continue;
			}
			Object match = value(context, choice, SwitchChoice.match.property());
			if (choice.getKind() == SwitchChoiceKind.CASE ? Objects.equals(selector, match)
					: Boolean.TRUE.equals(match))
				return Maybe.complete(value(context, choice, SwitchChoice.result.property()));
		}
		return fallback == null
				? Maybe.empty(InvalidArgument.create("switch has no default branch"))
				: Maybe.complete(value(context, fallback, SwitchChoice.result.property()));
	}

	private static Object value(TemplateEvaluationContext context,
			com.braintribe.model.generic.GenericEntity entity, Property property) {
		ValueDescriptor descriptor = property.getVdDirect(entity);
		return TemplateValues.evaluate(context, descriptor == null ? property.getDirect(entity) : descriptor);
	}
}

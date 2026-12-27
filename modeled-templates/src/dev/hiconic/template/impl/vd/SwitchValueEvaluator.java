package dev.hiconic.template.impl.vd;

import java.util.Objects;

import com.braintribe.gm.model.reason.Maybe;
import com.braintribe.model.generic.reflection.Property;
import com.braintribe.model.generic.value.ValueDescriptor;

import dev.hiconic.template.api.TemplateEvaluationContext;
import dev.hiconic.template.api.VdEvaluator;
import dev.hiconic.template.impl.TemplateValues;
import dev.hiconic.template.model.core.Unit;
import dev.hiconic.template.model.core.vd.SwitchChoice;
import dev.hiconic.template.model.core.vd.SwitchChoiceKind;
import dev.hiconic.template.model.core.vd.SwitchValue;

public class SwitchValueEvaluator implements VdEvaluator<SwitchValue, Unit> {
	@Override
	public Maybe<Unit> transform(TemplateEvaluationContext context, SwitchValue expression) {
		Object selector = value(context, expression, SwitchValue.selector.property());
		SwitchChoice fallback = null;
		for (SwitchChoice choice : expression.getChoices()) {
			if (choice.getKind() == SwitchChoiceKind.DEFAULT) {
				fallback = choice;
				continue;
			}
			Object match = value(context, choice, SwitchChoice.match.property());
			if (choice.getKind() == SwitchChoiceKind.CASE ? Objects.equals(selector, match)
					: Boolean.TRUE.equals(match)) {
				value(context, choice, SwitchChoice.result.property());
				return Maybe.complete(Unit.T.create());
			}
		}
		if (fallback != null) value(context, fallback, SwitchChoice.result.property());
		return Maybe.complete(Unit.T.create());
	}

	private static Object value(TemplateEvaluationContext context,
			com.braintribe.model.generic.GenericEntity entity, Property property) {
		ValueDescriptor descriptor = property.getVdDirect(entity);
		return TemplateValues.evaluate(context, descriptor == null ? property.getDirect(entity) : descriptor);
	}
}

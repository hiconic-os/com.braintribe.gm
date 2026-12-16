package dev.hiconic.template.impl.vd;

import com.braintribe.gm.model.reason.Maybe;
import com.braintribe.gm.model.reason.Reason;
import com.braintribe.gm.model.reason.essential.InvalidArgument;
import com.braintribe.model.generic.reflection.GenericModelType;
import com.braintribe.model.generic.reflection.Property;
import com.braintribe.model.generic.reflection.SimpleTypes;
import com.braintribe.model.generic.value.ValueDescriptor;

import dev.hiconic.template.api.TemplateEvaluationContext;
import dev.hiconic.template.api.ValidationContext;
import dev.hiconic.template.api.VdEvaluator;
import dev.hiconic.template.impl.TemplateValues;
import dev.hiconic.template.model.core.output.Neutral;
import dev.hiconic.template.model.core.vd.If;

public class IfEvaluator implements VdEvaluator<If, Neutral> {
	@Override
	public GenericModelType expectedArgumentType(ValidationContext context, If node, Property property) {
		return property == If.condition.property() ? SimpleTypes.TYPE_BOOLEAN : null;
	}

	@Override
	public Reason complete(ValidationContext context, If node) {
		if (context.getType(node, If.thenBody) != Neutral.T
				|| context.getType(node, If.elseBody) != Neutral.T)
			return InvalidArgument.create("if statement branches must be neutral blocks");
		node.setTypeSignature(Neutral.T.getTypeSignature());
		return null;
	}

	@Override
	public Maybe<Neutral> transform(TemplateEvaluationContext context, If node) {
		ValueDescriptor condition = If.condition.property().getVdDirect(node);
		boolean selected = condition == null ? node.getCondition() : Boolean.TRUE.equals(context.evaluate(condition));
		Property branch = selected ? If.thenBody.property() : If.elseBody.property();
		ValueDescriptor descriptor = branch.getVdDirect(node);
		TemplateValues.evaluate(context, descriptor == null ? branch.getDirect(node) : descriptor);
		return Maybe.complete(Neutral.T.create());
	}
}

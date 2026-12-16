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
import dev.hiconic.template.model.core.vd.TernaryConditional;

public class TernaryConditionalEvaluator implements VdEvaluator<TernaryConditional, Object> {
	@Override
	public GenericModelType expectedArgumentType(ValidationContext context, TernaryConditional node, Property property) {
		return property == TernaryConditional.condition.property() ? SimpleTypes.TYPE_BOOLEAN : null;
	}

	@Override
	public Reason complete(ValidationContext context, TernaryConditional node) {
		GenericModelType yes = context.getType(node, TernaryConditional.thenValue);
		GenericModelType no = context.getType(node, TernaryConditional.elseValue);
		if (yes == null || no == null)
			return InvalidArgument.create("Both if branches need statically known types");
		GenericModelType common = yes.isAssignableFrom(no) ? yes : no.isAssignableFrom(yes) ? no : null;
		if (common == null)
			return InvalidArgument.create("Incompatible if branch types: " + yes.getTypeSignature() + " and " + no.getTypeSignature());
		node.setTypeSignature(common.getTypeSignature());
		return null;
	}

	@Override
	public Maybe<Object> transform(TemplateEvaluationContext context, TernaryConditional node) {
		ValueDescriptor condition = TernaryConditional.condition.property().getVdDirect(node);
		boolean selected = condition == null ? node.getCondition() : Boolean.TRUE.equals(context.evaluate(condition));
		Property branch = selected ? TernaryConditional.thenValue.property() : TernaryConditional.elseValue.property();
		ValueDescriptor descriptor = branch.getVdDirect(node);
		return Maybe.complete(TemplateValues.evaluate(context, descriptor == null ? branch.getDirect(node) : descriptor));
	}
}

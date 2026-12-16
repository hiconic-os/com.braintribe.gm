package dev.hiconic.template.impl.vd;

import com.braintribe.gm.model.reason.Maybe;
import com.braintribe.model.generic.value.ValueDescriptor;

import dev.hiconic.template.api.TemplateEvaluationContext;
import dev.hiconic.template.api.VdEvaluator;
import dev.hiconic.template.impl.TemplateValues;
import dev.hiconic.template.model.core.vd.Assign;
import dev.hiconic.template.model.core.instr.VariableAssignmentTarget;
import dev.hiconic.template.model.core.instr.PropertyAssignmentTarget;

public class AssignEvaluator implements VdEvaluator<Assign, Object> {
	@Override
	public Maybe<Object> transform(TemplateEvaluationContext context, Assign assignment) {
		ValueDescriptor descriptor = Assign.value.property().getVdDirect(assignment);
		Object value = TemplateValues.evaluate(context,
				descriptor == null ? assignment.getValue() : descriptor);
		if (assignment.getTarget() instanceof VariableAssignmentTarget target)
			context.setVariable(target.getSymbol(), value);
		else if (assignment.getTarget() instanceof PropertyAssignmentTarget target)
			context.setProperty(target.getPath(), value);
		else
			context.setVariable(assignment.getSymbol(), value);
		return Maybe.complete(value);
	}
}

package dev.hiconic.template.impl.node;

import com.braintribe.model.generic.value.ValueDescriptor;

import dev.hiconic.template.api.TemplateEvaluationContext;
import dev.hiconic.template.api.TemplateNodeEvaluator;
import dev.hiconic.template.impl.TemplateValues;
import dev.hiconic.template.model.core.instr.EvaluateExpression;

public class EvaluateExpressionEvaluator implements TemplateNodeEvaluator<EvaluateExpression> {
	@Override
	public void evaluate(TemplateEvaluationContext context, EvaluateExpression node) {
		ValueDescriptor descriptor = EvaluateExpression.expression.property().getVdDirect(node);
		TemplateValues.evaluate(context, descriptor == null ? node.getExpression() : descriptor);
	}
}

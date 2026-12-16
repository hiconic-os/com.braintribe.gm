package dev.hiconic.template.impl.vd;

import com.braintribe.gm.model.reason.Maybe;

import dev.hiconic.template.api.TemplateEvaluationContext;
import dev.hiconic.template.api.VdEvaluator;
import dev.hiconic.template.impl.node.FlowControlSignal;
import dev.hiconic.template.model.core.vd.ControlFlowExpression;
import dev.hiconic.template.model.core.vd.LoopBreak;

public class LoopControlEvaluator<N extends ControlFlowExpression> implements VdEvaluator<N, Object> {
	@Override
	public Maybe<Object> transform(TemplateEvaluationContext context, N expression) {
		throw expression instanceof LoopBreak
				? FlowControlSignal.breakSignal() : FlowControlSignal.continueSignal();
	}
}

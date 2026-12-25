package dev.hiconic.template.model.core.vd;

import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import dev.hiconic.template.model.core.SignalDefinition;

/** Suspends until a matching, type-checked external input is supplied. */
public interface WaitPoint extends ControlFlowExpression {
	EntityType<WaitPoint> T = EntityTypes.T(WaitPoint.class);
	SignalDefinition getSignal();
	void setSignal(SignalDefinition signal);
}

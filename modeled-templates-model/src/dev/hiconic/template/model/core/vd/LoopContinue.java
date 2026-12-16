package dev.hiconic.template.model.core.vd;

import com.braintribe.model.generic.annotation.meta.Alias;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;

/** Starts the next iteration of the innermost expression loop. */
@Alias("continue")
public interface LoopContinue extends ControlFlowExpression {
	EntityType<LoopContinue> T = EntityTypes.T(LoopContinue.class);
}

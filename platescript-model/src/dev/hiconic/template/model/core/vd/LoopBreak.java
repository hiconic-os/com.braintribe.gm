package dev.hiconic.template.model.core.vd;

import com.braintribe.model.generic.annotation.meta.Alias;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;

/** Leaves the innermost expression loop. */
@Alias("break")
public interface LoopBreak extends ControlFlowExpression {
	EntityType<LoopBreak> T = EntityTypes.T(LoopBreak.class);
}

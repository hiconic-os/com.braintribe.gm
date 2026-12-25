package dev.hiconic.template.model.core.vd;

import com.braintribe.model.generic.annotation.Abstract;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;

/** Value-producing expression whose evaluation controls order or lexical scope. */
@Abstract
public interface ControlFlowExpression extends ExplicitlyTypedDescriptor {
	EntityType<ControlFlowExpression> T = EntityTypes.T(ControlFlowExpression.class);
}

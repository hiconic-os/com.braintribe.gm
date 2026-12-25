package dev.hiconic.template.model.core.vd;

import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.generic.reflection.PropertyLiteral;

/** A resumable boundary in a PlateScript program. */
public interface YieldPoint extends ControlFlowExpression {
	EntityType<YieldPoint> T = EntityTypes.T(YieldPoint.class);
	PropertyLiteral value = PropertyLiteral.of(T, "value");
	Object getValue();
	void setValue(Object value);
}

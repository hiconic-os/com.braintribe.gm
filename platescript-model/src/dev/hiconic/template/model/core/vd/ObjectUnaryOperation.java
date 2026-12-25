package dev.hiconic.template.model.core.vd;

import com.braintribe.model.generic.annotation.Abstract;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.generic.reflection.PropertyLiteral;

/** Unary operation whose source type is intentionally open. */
@Abstract
public interface ObjectUnaryOperation extends UnaryOperation {
	EntityType<ObjectUnaryOperation> T = EntityTypes.T(ObjectUnaryOperation.class);
	PropertyLiteral operand = PropertyLiteral.of(T, "operand");
	Object getOperand();
	void setOperand(Object operand);
}

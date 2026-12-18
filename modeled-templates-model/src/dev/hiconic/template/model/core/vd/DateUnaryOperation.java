package dev.hiconic.template.model.core.vd;

import com.braintribe.model.generic.annotation.Abstract;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.generic.reflection.PropertyLiteral;

/** Unary operation consuming a raw or modeled temporal value. */
@Abstract
public interface DateUnaryOperation extends UnaryOperation {
	EntityType<DateUnaryOperation> T = EntityTypes.T(DateUnaryOperation.class);
	PropertyLiteral operand = PropertyLiteral.of(T, "operand");
	Object getOperand();
	void setOperand(Object operand);
}

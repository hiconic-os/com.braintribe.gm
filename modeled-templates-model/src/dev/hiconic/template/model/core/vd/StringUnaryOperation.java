package dev.hiconic.template.model.core.vd;

import com.braintribe.model.generic.annotation.Abstract;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.generic.reflection.PropertyLiteral;

/** Unary operation consuming text. */
@Abstract
public interface StringUnaryOperation extends UnaryOperation {
	EntityType<StringUnaryOperation> T = EntityTypes.T(StringUnaryOperation.class);
	PropertyLiteral operand = PropertyLiteral.of(T, "operand");
	String getOperand();
	void setOperand(String operand);
}

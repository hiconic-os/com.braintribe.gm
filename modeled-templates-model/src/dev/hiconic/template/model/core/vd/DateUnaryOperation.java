package dev.hiconic.template.model.core.vd;

import java.util.Date;

import com.braintribe.model.generic.annotation.Abstract;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.generic.reflection.PropertyLiteral;

/** Unary operation consuming a date. */
@Abstract
public interface DateUnaryOperation extends UnaryOperation {
	EntityType<DateUnaryOperation> T = EntityTypes.T(DateUnaryOperation.class);
	PropertyLiteral operand = PropertyLiteral.of(T, "operand");
	Date getOperand();
	void setOperand(Date operand);
}

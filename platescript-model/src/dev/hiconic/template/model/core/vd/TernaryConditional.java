package dev.hiconic.template.model.core.vd;

import com.braintribe.model.generic.annotation.meta.PositionalArguments;
import com.braintribe.model.generic.annotation.meta.Alias;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.generic.reflection.PropertyLiteral;

@Alias("if")
@PositionalArguments({"condition", "thenValue", "elseValue"})
public interface TernaryConditional extends ControlFlowExpression {
	EntityType<TernaryConditional> T = EntityTypes.T(TernaryConditional.class);
	PropertyLiteral condition = PropertyLiteral.of(T, "condition");
	PropertyLiteral thenValue = PropertyLiteral.of(T, "thenValue");
	PropertyLiteral elseValue = PropertyLiteral.of(T, "elseValue");

	boolean getCondition();
	void setCondition(boolean condition);
	Object getThenValue();
	void setThenValue(Object thenValue);
	Object getElseValue();
	void setElseValue(Object elseValue);
}

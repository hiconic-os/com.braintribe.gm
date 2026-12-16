package dev.hiconic.template.model.core.instr;

import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.generic.reflection.PropertyLiteral;

/** Template boundary for an expression whose result is intentionally discarded. */
public interface EvaluateExpression extends StatementInstructionNode {
	EntityType<EvaluateExpression> T = EntityTypes.T(EvaluateExpression.class);
	PropertyLiteral expression = PropertyLiteral.of(T, "expression");

	Object getExpression();
	void setExpression(Object expression);
}

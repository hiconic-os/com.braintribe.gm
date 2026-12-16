package dev.hiconic.template.model.core.vd;

import com.braintribe.model.generic.annotation.meta.Alias;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.generic.reflection.PropertyLiteral;

/** Repeatedly evaluates a body expression and returns its values as a list. */
@Alias("while")
public interface WhileValue extends ControlFlowExpression {
	EntityType<WhileValue> T = EntityTypes.T(WhileValue.class);
	PropertyLiteral condition = PropertyLiteral.of(T, "condition");
	PropertyLiteral body = PropertyLiteral.of(T, "body");

	Object getCondition();
	void setCondition(Object condition);
	Object getBody();
	void setBody(Object body);
}

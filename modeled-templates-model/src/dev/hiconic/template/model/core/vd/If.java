package dev.hiconic.template.model.core.vd;

import com.braintribe.model.generic.annotation.meta.Alias;
import com.braintribe.model.generic.annotation.meta.PositionalArguments;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.generic.reflection.PropertyLiteral;

/** Conditional language statement. Both branches are neutral blocks; the statement has no value. */
@Alias("if-statement")
@PositionalArguments({"condition", "thenBody", "elseBody"})
public interface If extends ExplicitlyTypedDescriptor {
	EntityType<If> T = EntityTypes.T(If.class);
	PropertyLiteral condition = PropertyLiteral.of(T, "condition");
	PropertyLiteral thenBody = PropertyLiteral.of(T, "thenBody");
	PropertyLiteral elseBody = PropertyLiteral.of(T, "elseBody");

	boolean getCondition();
	void setCondition(boolean condition);
	Object getThenBody();
	void setThenBody(Object thenBody);
	Object getElseBody();
	void setElseBody(Object elseBody);
}

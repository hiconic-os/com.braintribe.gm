package dev.hiconic.template.model.core.vd;

import com.braintribe.model.generic.annotation.meta.Alias;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.generic.reflection.PropertyLiteral;

import dev.hiconic.template.model.core.Symbol;

/** Evaluates one body expression for each collection element in its own scope. */
@Alias("foreach")
public interface Each extends ControlFlowExpression {
	EntityType<Each> T = EntityTypes.T(Each.class);
	PropertyLiteral iterable = PropertyLiteral.of(T, "iterable");
	PropertyLiteral variable = PropertyLiteral.of(T, "variable");
	PropertyLiteral valueVariable = PropertyLiteral.of(T, "valueVariable");
	PropertyLiteral body = PropertyLiteral.of(T, "body");
	PropertyLiteral mutable = PropertyLiteral.of(T, "mutable");

	Object getIterable();
	void setIterable(Object iterable);
	Symbol getVariable();
	void setVariable(Symbol variable);
	/** Present for map iteration; {@code variable} then receives the key. */
	Symbol getValueVariable();
	void setValueVariable(Symbol valueVariable);
	Object getBody();
	void setBody(Object body);
	boolean getMutable();
	void setMutable(boolean mutable);
}

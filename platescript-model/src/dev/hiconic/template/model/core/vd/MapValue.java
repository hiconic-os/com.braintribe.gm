package dev.hiconic.template.model.core.vd;

import com.braintribe.model.generic.annotation.meta.Alias;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.generic.reflection.PropertyLiteral;

import dev.hiconic.template.model.core.Symbol;

/** Collects one body result per collection element. */
@Alias("map")
public interface MapValue extends ControlFlowExpression {
	EntityType<MapValue> T = EntityTypes.T(MapValue.class);
	PropertyLiteral iterable = PropertyLiteral.of(T, "iterable");
	PropertyLiteral variable = PropertyLiteral.of(T, "variable");
	PropertyLiteral body = PropertyLiteral.of(T, "body");
	PropertyLiteral mutable = PropertyLiteral.of(T, "mutable");

	Object getIterable();
	void setIterable(Object iterable);
	Symbol getVariable();
	void setVariable(Symbol variable);
	Object getBody();
	void setBody(Object body);
	boolean getMutable();
	void setMutable(boolean mutable);
}

package dev.hiconic.template.model.core.vd;

import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.generic.reflection.PropertyLiteral;
import com.braintribe.model.generic.annotation.meta.Alias;

import dev.hiconic.template.model.core.Symbol;

/** Defines a mutable variable in the current expression block. */
@Alias("let")
public interface Bind extends ControlFlowExpression {
	EntityType<Bind> T = EntityTypes.T(Bind.class);
	PropertyLiteral symbol = PropertyLiteral.of(T, "symbol");
	PropertyLiteral value = PropertyLiteral.of(T, "value");

	Symbol getSymbol();
	void setSymbol(Symbol symbol);
	Object getValue();
	void setValue(Object value);
	/** A constant binding cannot be reassigned in its lexical scope. */
	boolean getConstant();
	void setConstant(boolean constant);
}

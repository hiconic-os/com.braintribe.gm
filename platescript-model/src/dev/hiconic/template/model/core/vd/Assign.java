package dev.hiconic.template.model.core.vd;

import com.braintribe.model.generic.annotation.meta.Alias;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.generic.reflection.PropertyLiteral;

import dev.hiconic.template.model.core.Symbol;
import dev.hiconic.template.model.core.instr.AssignmentTarget;

/** Assigns an existing mutable variable and returns the assigned value. */
@Alias("set")
public interface Assign extends ControlFlowExpression {
	EntityType<Assign> T = EntityTypes.T(Assign.class);
	PropertyLiteral symbol = PropertyLiteral.of(T, "symbol");
	PropertyLiteral target = PropertyLiteral.of(T, "target");
	PropertyLiteral value = PropertyLiteral.of(T, "value");

	Symbol getSymbol();
	void setSymbol(Symbol symbol);
	AssignmentTarget getTarget();
	void setTarget(AssignmentTarget target);
	Object getValue();
	void setValue(Object value);
}

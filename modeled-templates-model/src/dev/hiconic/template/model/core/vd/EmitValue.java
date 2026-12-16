package dev.hiconic.template.model.core.vd;

import com.braintribe.model.generic.annotation.meta.Alias;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.generic.reflection.PropertyLiteral;

import dev.hiconic.template.model.core.OutputNode;

/** Emits an expression through the active template sink and returns Neutral. */
@Alias("emit")
public interface EmitValue extends ControlFlowExpression {
	EntityType<EmitValue> T = EntityTypes.T(EmitValue.class);
	PropertyLiteral output = PropertyLiteral.of(T, "output");

	OutputNode getOutput();
	void setOutput(OutputNode output);
}

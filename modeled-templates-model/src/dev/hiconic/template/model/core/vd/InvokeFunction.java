package dev.hiconic.template.model.core.vd;

import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.generic.reflection.PropertyLiteral;

import dev.hiconic.template.model.core.decl.FunctionDefinition;
import dev.hiconic.template.model.core.decl.RuntimeArguments;

/** A call bound to its declaration during parsing. */
public interface InvokeFunction extends ControlFlowExpression {
	EntityType<InvokeFunction> T = EntityTypes.T(InvokeFunction.class);
	PropertyLiteral definition = PropertyLiteral.of(T, "definition");
	PropertyLiteral arguments = PropertyLiteral.of(T, "arguments");

	FunctionDefinition getDefinition();
	void setDefinition(FunctionDefinition definition);
	RuntimeArguments getArguments();
	void setArguments(RuntimeArguments arguments);
}

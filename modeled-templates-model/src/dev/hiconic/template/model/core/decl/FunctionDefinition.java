package dev.hiconic.template.model.core.decl;

import com.braintribe.model.generic.annotation.meta.Alias;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.generic.reflection.PropertyLiteral;

import dev.hiconic.template.model.core.vd.ControlFlowExpression;

/** A lexical PlateScript function with a virtual, modeled argument signature. */
@Alias("function")
public interface FunctionDefinition extends ControlFlowExpression {
	EntityType<FunctionDefinition> T = EntityTypes.T(FunctionDefinition.class);
	PropertyLiteral name = PropertyLiteral.of(T, "name");
	PropertyLiteral argumentType = PropertyLiteral.of(T, "argumentType");
	PropertyLiteral body = PropertyLiteral.of(T, "body");
	PropertyLiteral receiverType = PropertyLiteral.of(T, "receiverType");
	PropertyLiteral operator = PropertyLiteral.of(T, "operator");
	PropertyLiteral resultType = PropertyLiteral.of(T, "resultType");

	String getName();
	void setName(String name);
	RuntimeTypeSpecification getArgumentType();
	void setArgumentType(RuntimeTypeSpecification argumentType);
	Object getBody();
	void setBody(Object body);
	String getReceiverType();
	void setReceiverType(String receiverType);
	String getOperator();
	void setOperator(String operator);
	String getResultType();
	void setResultType(String resultType);
}

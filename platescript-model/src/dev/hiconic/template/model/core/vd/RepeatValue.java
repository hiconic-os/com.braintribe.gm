package dev.hiconic.template.model.core.vd;

import com.braintribe.model.generic.annotation.meta.Alias;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.generic.reflection.PropertyLiteral;
import dev.hiconic.template.model.core.Symbol;

/** Evaluates a body expression a fixed number of times. */
@Alias("repeat")
public interface RepeatValue extends ControlFlowExpression {
	EntityType<RepeatValue> T = EntityTypes.T(RepeatValue.class);
	PropertyLiteral count = PropertyLiteral.of(T, "count");
	PropertyLiteral indexVariable = PropertyLiteral.of(T, "indexVariable");
	PropertyLiteral body = PropertyLiteral.of(T, "body");

	Object getCount();
	void setCount(Object count);
	Symbol getIndexVariable();
	void setIndexVariable(Symbol indexVariable);
	Object getBody();
	void setBody(Object body);
}

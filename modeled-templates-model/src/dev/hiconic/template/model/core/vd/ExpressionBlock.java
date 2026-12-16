package dev.hiconic.template.model.core.vd;

import java.util.List;

import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.generic.reflection.PropertyLiteral;
import com.braintribe.model.generic.annotation.meta.Alias;

/** A lexical scope whose value is the value of its last expression. */
@Alias("block")
public interface ExpressionBlock extends ControlFlowExpression {
	EntityType<ExpressionBlock> T = EntityTypes.T(ExpressionBlock.class);
	PropertyLiteral expressions = PropertyLiteral.of(T, "expressions");

	List<Object> getExpressions();
	void setExpressions(List<Object> expressions);
}

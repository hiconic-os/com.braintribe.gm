package dev.hiconic.template.model.runtime;

import com.braintribe.model.generic.GenericEntity;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import dev.hiconic.template.model.core.Symbol;

/** One variable bound in a frame's lexical scope. */
public interface ExecutionBinding extends GenericEntity {
	EntityType<ExecutionBinding> T = EntityTypes.T(ExecutionBinding.class);
	Symbol getSymbol();
	void setSymbol(Symbol symbol);
	Object getValue();
	void setValue(Object value);
	boolean getConstant();
	void setConstant(boolean constant);
}

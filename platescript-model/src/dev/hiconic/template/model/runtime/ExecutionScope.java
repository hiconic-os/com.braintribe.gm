package dev.hiconic.template.model.runtime;

import java.util.List;
import com.braintribe.model.generic.GenericEntity;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;

/** Scope belonging to one execution frame. */
public interface ExecutionScope extends GenericEntity {
	EntityType<ExecutionScope> T = EntityTypes.T(ExecutionScope.class);
	List<ExecutionBinding> getBindings();
	void setBindings(List<ExecutionBinding> bindings);
}

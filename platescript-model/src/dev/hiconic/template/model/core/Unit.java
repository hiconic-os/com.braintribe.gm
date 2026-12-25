package dev.hiconic.template.model.core;

import com.braintribe.model.generic.GenericEntity;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;

/** Result of a completed operation that carries no data. */
public interface Unit extends GenericEntity {
	EntityType<Unit> T = EntityTypes.T(Unit.class);
}

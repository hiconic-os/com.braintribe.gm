package dev.hiconic.template.model.core;

import com.braintribe.model.generic.GenericEntity;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;

/** A named, model-resolved location that an execution controller may target. */
public interface CheckpointDefinition extends GenericEntity {
	EntityType<CheckpointDefinition> T = EntityTypes.T(CheckpointDefinition.class);
	/** Stable identifier within the compiled program's checkpoint catalog. */
	String getKey();
	void setKey(String key);
}

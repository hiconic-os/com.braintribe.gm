package dev.hiconic.template.model.core;

import com.braintribe.model.generic.GenericEntity;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;

/** A modeled external input. Null payloadType denotes a signal without payload. */
public interface SignalDefinition extends GenericEntity {
	EntityType<SignalDefinition> T = EntityTypes.T(SignalDefinition.class);
	String getKey();
	void setKey(String key);
	TypeReference getPayloadType();
	void setPayloadType(TypeReference payloadType);
}

package dev.hiconic.template.model.core;

import com.braintribe.model.generic.GenericEntity;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;

public interface MemberFunctionParameter extends GenericEntity {
	EntityType<MemberFunctionParameter> T = EntityTypes.T(MemberFunctionParameter.class);

	String getName();
	void setName(String name);
	String getPropertyName();
	void setPropertyName(String propertyName);
	MemberTypePattern getType();
	void setType(MemberTypePattern type);
	boolean getOptional();
	void setOptional(boolean optional);
}

package dev.hiconic.template.model.core;

import java.util.List;

import com.braintribe.model.generic.GenericEntity;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;

/** Type pattern for a member receiver, parameter, or result. Variables bind to reflected GM types. */
public interface MemberTypePattern extends GenericEntity {
	EntityType<MemberTypePattern> T = EntityTypes.T(MemberTypePattern.class);

	/** exact, variable, list, set, map, or number. */
	String getKind();
	void setKind(String kind);
	/** Exact type signature or variable name, according to kind. */
	String getName();
	void setName(String name);
	List<MemberTypePattern> getArguments();
	void setArguments(List<MemberTypePattern> arguments);
}

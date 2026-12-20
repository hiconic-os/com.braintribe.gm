package dev.hiconic.template.model.meta;

import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.meta.data.EntityTypeMetaData;

import dev.hiconic.template.model.core.MemberFunctionDefinition;

/** Portable implementation of an invocation type in the template expert model. */
public interface PlateScriptDefinition extends EntityTypeMetaData {
	EntityType<PlateScriptDefinition> T = EntityTypes.T(PlateScriptDefinition.class);

	/** Required portable source evaluated with the invocation as input. */
	String getSource();
	void setSource(String source);

	/** Optional resolved value or template model used by Java; source remains required for portable clients. */
	Object getContent();
	void setContent(Object content);

	/** Optional member binding; absent for a global function or instruction. */
	MemberFunctionDefinition getMember();
	void setMember(MemberFunctionDefinition member);
}

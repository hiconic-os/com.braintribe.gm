package dev.hiconic.template.model.core;

import com.braintribe.model.generic.GenericEntity;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;

/** Argument positions and lifetime of a name introduced by a language form. */
public interface ExpressionBindingDefinition extends GenericEntity {
	EntityType<ExpressionBindingDefinition> T = EntityTypes.T(ExpressionBindingDefinition.class);

	Integer getNameArgument();
	void setNameArgument(Integer nameArgument);
	Integer getSourceArgument();
	void setSourceArgument(Integer sourceArgument);
	Integer getBodyArgument();
	void setBodyArgument(Integer bodyArgument);
	/** "value", "element", or "integer". */
	String getTypeProjection();
	void setTypeProjection(String typeProjection);
	/** "body" or "remainder". */
	String getLifetime();
	void setLifetime(String lifetime);
}

package dev.hiconic.template.model.core;

import com.braintribe.model.generic.GenericEntity;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;

/** Structure and lexical binding of a template directive, independent of marker syntax. */
public interface DirectiveFormDefinition extends GenericEntity {
	EntityType<DirectiveFormDefinition> T = EntityTypes.T(DirectiveFormDefinition.class);

	String getName();
	void setName(String name);
	String getDescriptorType();
	void setDescriptorType(String descriptorType);
	boolean getBlockStart();
	void setBlockStart(boolean blockStart);
	boolean getBlockMarker();
	void setBlockMarker(boolean blockMarker);
	boolean getEndsBlock();
	void setEndsBlock(boolean endsBlock);
	boolean getPredeclare();
	void setPredeclare(boolean predeclare);
	ExpressionBindingDefinition getBinding();
	void setBinding(ExpressionBindingDefinition binding);
}

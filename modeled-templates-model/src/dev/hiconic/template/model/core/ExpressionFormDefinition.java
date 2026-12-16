package dev.hiconic.template.model.core;

import com.braintribe.model.generic.GenericEntity;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;

/** Parse-time semantics of a language form, independent of its surface syntax. */
public interface ExpressionFormDefinition extends GenericEntity {
	EntityType<ExpressionFormDefinition> T = EntityTypes.T(ExpressionFormDefinition.class);

	String getName();
	void setName(String name);
	String getDescriptorType();
	void setDescriptorType(String descriptorType);

	boolean getOpensScope();
	void setOpensScope(boolean opensScope);
	boolean getAllowsDeclarations();
	void setAllowsDeclarations(boolean allowsDeclarations);
	boolean getAllowsBreak();
	void setAllowsBreak(boolean allowsBreak);
	boolean getAllowsContinue();
	void setAllowsContinue(boolean allowsContinue);

	/** Optional relationship used by editors to track a bound name. */
	ExpressionBindingDefinition getBinding();
	void setBinding(ExpressionBindingDefinition binding);
}

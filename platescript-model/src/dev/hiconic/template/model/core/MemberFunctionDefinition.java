package dev.hiconic.template.model.core;

import java.util.List;

import com.braintribe.model.generic.GenericEntity;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;

/** A typed, named operation on a receiver. Type variables in the patterns are bound by the receiver. */
public interface MemberFunctionDefinition extends GenericEntity {
	EntityType<MemberFunctionDefinition> T = EntityTypes.T(MemberFunctionDefinition.class);

	String getFunctionId();
	void setFunctionId(String functionId);
	String getName();
	void setName(String name);
	String getInvocationType();
	void setInvocationType(String invocationType);
	String getReceiverProperty();
	void setReceiverProperty(String receiverProperty);
	/** Property names receiving operands of the bracket operator, in source order. */
	List<String> getOperatorProperties();
	void setOperatorProperties(List<String> operatorProperties);
	MemberTypePattern getReceiverType();
	void setReceiverType(MemberTypePattern receiverType);
	List<MemberFunctionParameter> getParameters();
	void setParameters(List<MemberFunctionParameter> parameters);
	MemberTypePattern getResultType();
	void setResultType(MemberTypePattern resultType);
	String getOperator();
	void setOperator(String operator);
	boolean getWritesReceiver();
	void setWritesReceiver(boolean writesReceiver);
	/** May be selected implicitly when converting the receiver to the result type. */
	boolean getDefaultConversion();
	void setDefaultConversion(boolean defaultConversion);
	String getDescription();
	void setDescription(String description);
	/** PlateScript expression evaluated with the modeled invocation bound as {@code input}. */
	String getSource();
	void setSource(String source);
	/** Already resolved PlateScript value model; takes precedence over {@code source}. */
	Object getContent();
	void setContent(Object content);
}

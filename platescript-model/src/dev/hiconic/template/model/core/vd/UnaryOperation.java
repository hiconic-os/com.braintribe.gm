package dev.hiconic.template.model.core.vd;

import com.braintribe.model.generic.annotation.Abstract;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import dev.hiconic.template.model.core.TypeReference;

/** An ordinary unary value descriptor. Concrete branches declare the operand's modeled type. */
@Abstract
public interface UnaryOperation extends ExplicitlyTypedDescriptor {
	EntityType<UnaryOperation> T = EntityTypes.T(UnaryOperation.class);
	TypeReference getInputType();
	void setInputType(TypeReference inputType);
}

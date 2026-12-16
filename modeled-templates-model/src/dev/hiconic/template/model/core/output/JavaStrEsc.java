package dev.hiconic.template.model.core.output;

import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;

import com.braintribe.model.generic.annotation.meta.PositionalArguments;
import dev.hiconic.template.model.core.vd.StringUnaryOperation;

@PositionalArguments("operand")
public interface JavaStrEsc extends StringUnaryOperation {
	EntityType<JavaStrEsc> T = EntityTypes.T(JavaStrEsc.class);
}

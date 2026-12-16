package dev.hiconic.template.model.core.output;

import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;

import com.braintribe.model.generic.annotation.meta.PositionalArguments;
import dev.hiconic.template.model.core.vd.StringUnaryOperation;

@PositionalArguments("operand")
public interface CssEsc extends StringUnaryOperation {
	EntityType<CssEsc> T = EntityTypes.T(CssEsc.class);
}

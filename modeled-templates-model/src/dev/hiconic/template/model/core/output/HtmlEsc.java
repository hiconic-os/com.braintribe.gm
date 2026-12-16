package dev.hiconic.template.model.core.output;

import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;

import com.braintribe.model.generic.annotation.meta.PositionalArguments;
import dev.hiconic.template.model.core.vd.StringUnaryOperation;

@PositionalArguments("operand")
public interface HtmlEsc extends StringUnaryOperation {
	EntityType<HtmlEsc> T = EntityTypes.T(HtmlEsc.class);
}

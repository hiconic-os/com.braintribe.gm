package dev.hiconic.template.model.core.vd;

import com.braintribe.model.generic.annotation.meta.PositionalArguments;
import com.braintribe.model.generic.annotation.meta.Alias;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;

@Alias(">")
@PositionalArguments({"left", "right"})
public interface Gt extends BinaryBooleanOperator {
	EntityType<Gt> T = EntityTypes.T(Gt.class);
}

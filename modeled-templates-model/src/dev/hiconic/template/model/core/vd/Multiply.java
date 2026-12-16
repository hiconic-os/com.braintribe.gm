package dev.hiconic.template.model.core.vd;

import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.generic.annotation.meta.PositionalArguments;
import com.braintribe.model.generic.annotation.meta.Alias;

@Alias("*")
@PositionalArguments({"left", "right"})
public interface Multiply extends ArithmeticOperation {
	EntityType<Multiply> T = EntityTypes.T(Multiply.class);
}

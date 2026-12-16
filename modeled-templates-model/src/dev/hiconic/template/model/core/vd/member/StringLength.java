package dev.hiconic.template.model.core.vd.member;

import com.braintribe.model.generic.annotation.meta.PositionalArguments;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.generic.reflection.PropertyLiteral;

/** Modeled invocation of the StringLength member operation. */
@PositionalArguments({"receiver"})
public interface StringLength extends StringMemberCall {
    EntityType<StringLength> T = EntityTypes.T(StringLength.class);
}

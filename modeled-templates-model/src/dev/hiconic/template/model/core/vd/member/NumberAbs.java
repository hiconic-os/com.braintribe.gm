package dev.hiconic.template.model.core.vd.member;

import com.braintribe.model.generic.annotation.meta.PositionalArguments;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.generic.reflection.PropertyLiteral;

/** Modeled invocation of the NumberAbs member operation. */
@PositionalArguments({"receiver"})
public interface NumberAbs extends NumberMemberCall {
    EntityType<NumberAbs> T = EntityTypes.T(NumberAbs.class);
}

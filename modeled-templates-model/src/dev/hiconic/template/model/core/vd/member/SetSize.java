package dev.hiconic.template.model.core.vd.member;

import com.braintribe.model.generic.annotation.meta.PositionalArguments;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.generic.reflection.PropertyLiteral;

/** Modeled invocation of the SetSize member operation. */
@PositionalArguments({"receiver"})
public interface SetSize extends CollectionMemberCall {
    EntityType<SetSize> T = EntityTypes.T(SetSize.class);
}

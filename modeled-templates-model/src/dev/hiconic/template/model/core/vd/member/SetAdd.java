package dev.hiconic.template.model.core.vd.member;

import com.braintribe.model.generic.annotation.meta.PositionalArguments;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.generic.reflection.PropertyLiteral;

/** Modeled invocation of the SetAdd member operation. */
@PositionalArguments({"receiver", "value"})
public interface SetAdd extends CollectionMemberCall {
    EntityType<SetAdd> T = EntityTypes.T(SetAdd.class);
    PropertyLiteral value = PropertyLiteral.of(T, "value");
    Object getValue();
    void setValue(Object value);
}

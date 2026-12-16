package dev.hiconic.template.model.core.vd.member;

import com.braintribe.model.generic.annotation.meta.PositionalArguments;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.generic.reflection.PropertyLiteral;

/** Modeled invocation of the ListAdd member operation. */
@PositionalArguments({"receiver", "value"})
public interface ListAdd extends CollectionMemberCall {
    EntityType<ListAdd> T = EntityTypes.T(ListAdd.class);
    PropertyLiteral value = PropertyLiteral.of(T, "value");
    Object getValue();
    void setValue(Object value);
}

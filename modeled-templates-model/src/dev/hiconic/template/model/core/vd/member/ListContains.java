package dev.hiconic.template.model.core.vd.member;

import com.braintribe.model.generic.annotation.meta.PositionalArguments;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.generic.reflection.PropertyLiteral;

/** Modeled invocation of the ListContains member operation. */
@PositionalArguments({"receiver", "value"})
public interface ListContains extends CollectionMemberCall {
    EntityType<ListContains> T = EntityTypes.T(ListContains.class);
    PropertyLiteral value = PropertyLiteral.of(T, "value");
    Object getValue();
    void setValue(Object value);
}

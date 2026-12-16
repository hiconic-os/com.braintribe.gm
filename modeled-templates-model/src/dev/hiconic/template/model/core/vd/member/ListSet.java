package dev.hiconic.template.model.core.vd.member;

import com.braintribe.model.generic.annotation.meta.PositionalArguments;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.generic.reflection.PropertyLiteral;

/** Modeled invocation of the ListSet member operation. */
@PositionalArguments({"receiver", "index", "value"})
public interface ListSet extends CollectionMemberCall {
    EntityType<ListSet> T = EntityTypes.T(ListSet.class);
    PropertyLiteral index = PropertyLiteral.of(T, "index");
    Integer getIndex();
    void setIndex(Integer index);
    PropertyLiteral value = PropertyLiteral.of(T, "value");
    Object getValue();
    void setValue(Object value);
}

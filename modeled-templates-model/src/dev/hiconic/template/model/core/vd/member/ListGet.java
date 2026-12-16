package dev.hiconic.template.model.core.vd.member;

import com.braintribe.model.generic.annotation.meta.PositionalArguments;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.generic.reflection.PropertyLiteral;

/** Modeled invocation of the ListGet member operation. */
@PositionalArguments({"receiver", "index"})
public interface ListGet extends CollectionMemberCall {
    EntityType<ListGet> T = EntityTypes.T(ListGet.class);
    PropertyLiteral index = PropertyLiteral.of(T, "index");
    Integer getIndex();
    void setIndex(Integer index);
}

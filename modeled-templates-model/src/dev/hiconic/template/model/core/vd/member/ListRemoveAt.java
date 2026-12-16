package dev.hiconic.template.model.core.vd.member;

import com.braintribe.model.generic.annotation.meta.PositionalArguments;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.generic.reflection.PropertyLiteral;

/** Modeled invocation of the ListRemoveAt member operation. */
@PositionalArguments({"receiver", "index"})
public interface ListRemoveAt extends CollectionMemberCall {
    EntityType<ListRemoveAt> T = EntityTypes.T(ListRemoveAt.class);
    PropertyLiteral index = PropertyLiteral.of(T, "index");
    Integer getIndex();
    void setIndex(Integer index);
}

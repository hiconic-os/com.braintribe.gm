package dev.hiconic.template.model.core.vd.member;

import com.braintribe.model.generic.annotation.meta.PositionalArguments;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.generic.reflection.PropertyLiteral;

/** Modeled invocation of the MapRemove member operation. */
@PositionalArguments({"receiver", "key"})
public interface MapRemove extends CollectionMemberCall {
    EntityType<MapRemove> T = EntityTypes.T(MapRemove.class);
    PropertyLiteral key = PropertyLiteral.of(T, "key");
    Object getKey();
    void setKey(Object key);
}

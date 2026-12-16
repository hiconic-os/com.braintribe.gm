package dev.hiconic.template.model.core.vd.member;

import com.braintribe.model.generic.annotation.meta.PositionalArguments;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.generic.reflection.PropertyLiteral;

/** Modeled invocation of the MapGet member operation. */
@PositionalArguments({"receiver", "key"})
public interface MapGet extends CollectionMemberCall {
    EntityType<MapGet> T = EntityTypes.T(MapGet.class);
    PropertyLiteral key = PropertyLiteral.of(T, "key");
    Object getKey();
    void setKey(Object key);
}

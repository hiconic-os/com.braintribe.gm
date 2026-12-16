package dev.hiconic.template.model.core.vd.member;

import com.braintribe.model.generic.annotation.meta.PositionalArguments;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.generic.reflection.PropertyLiteral;

/** Modeled invocation of the MapPut member operation. */
@PositionalArguments({"receiver", "key", "value"})
public interface MapPut extends CollectionMemberCall {
    EntityType<MapPut> T = EntityTypes.T(MapPut.class);
    PropertyLiteral key = PropertyLiteral.of(T, "key");
    Object getKey();
    void setKey(Object key);
    PropertyLiteral value = PropertyLiteral.of(T, "value");
    Object getValue();
    void setValue(Object value);
}

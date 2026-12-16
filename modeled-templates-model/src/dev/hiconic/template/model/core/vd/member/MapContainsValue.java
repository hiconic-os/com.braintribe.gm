package dev.hiconic.template.model.core.vd.member;

import com.braintribe.model.generic.annotation.meta.PositionalArguments;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.generic.reflection.PropertyLiteral;

/** Modeled invocation of the MapContainsValue member operation. */
@PositionalArguments({"receiver", "value"})
public interface MapContainsValue extends CollectionMemberCall {
    EntityType<MapContainsValue> T = EntityTypes.T(MapContainsValue.class);
    PropertyLiteral value = PropertyLiteral.of(T, "value");
    Object getValue();
    void setValue(Object value);
}

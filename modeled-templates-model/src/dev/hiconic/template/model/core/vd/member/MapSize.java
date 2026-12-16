package dev.hiconic.template.model.core.vd.member;

import com.braintribe.model.generic.annotation.meta.PositionalArguments;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.generic.reflection.PropertyLiteral;

/** Modeled invocation of the MapSize member operation. */
@PositionalArguments({"receiver"})
public interface MapSize extends CollectionMemberCall {
    EntityType<MapSize> T = EntityTypes.T(MapSize.class);
}

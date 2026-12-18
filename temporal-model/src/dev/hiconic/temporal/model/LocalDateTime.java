package dev.hiconic.temporal.model;

import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;

/** Date and time encoded without a zone. */
public interface LocalDateTime extends TemporalValue {
    EntityType<LocalDateTime> T = EntityTypes.T(LocalDateTime.class);
}

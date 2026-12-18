package dev.hiconic.temporal.model;

import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;

/** Wall-clock time encoded without a zone. */
public interface LocalTime extends TemporalValue {
    EntityType<LocalTime> T = EntityTypes.T(LocalTime.class);
}

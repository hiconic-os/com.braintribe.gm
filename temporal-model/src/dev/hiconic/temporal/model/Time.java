package dev.hiconic.temporal.model;

import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;

/** Wall-clock time interpreted in the value's zone. */
public interface Time extends TemporalValue {
    EntityType<Time> T = EntityTypes.T(Time.class);
}

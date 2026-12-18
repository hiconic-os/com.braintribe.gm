package dev.hiconic.temporal.model;

import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;

/** Date and time interpreted in the value's zone. */
public interface DateTime extends TemporalValue {
    EntityType<DateTime> T = EntityTypes.T(DateTime.class);
}

package dev.hiconic.temporal.model;

import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;

/** Calendar date interpreted in the value's zone. */
public interface Date extends TemporalValue {
    EntityType<Date> T = EntityTypes.T(Date.class);
}

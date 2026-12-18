package dev.hiconic.temporal.model;

import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;

/** Calendar date encoded without a zone. */
public interface LocalDate extends TemporalValue {
    EntityType<LocalDate> T = EntityTypes.T(LocalDate.class);
}

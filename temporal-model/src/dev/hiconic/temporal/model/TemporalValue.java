package dev.hiconic.temporal.model;

import com.braintribe.model.generic.GenericEntity;
import com.braintribe.model.generic.annotation.Abstract;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;

/** A temporal value adapted from a persisted java.util.Date. */
@Abstract
public interface TemporalValue extends GenericEntity {
    EntityType<TemporalValue> T = EntityTypes.T(TemporalValue.class);
    java.util.Date getValue();
    void setValue(java.util.Date value);

    /** Interpretation zone for non-local values; absent for local values. */
    String getZoneId();
    void setZoneId(String zoneId);
}

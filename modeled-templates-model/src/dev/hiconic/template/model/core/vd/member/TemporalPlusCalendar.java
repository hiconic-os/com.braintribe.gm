package dev.hiconic.template.model.core.vd.member;

import com.braintribe.model.generic.annotation.meta.PositionalArguments;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;

@PositionalArguments({"receiver", "offset"})
public interface TemporalPlusCalendar extends TemporalCalendarCall {
    EntityType<TemporalPlusCalendar> T = EntityTypes.T(TemporalPlusCalendar.class);
}

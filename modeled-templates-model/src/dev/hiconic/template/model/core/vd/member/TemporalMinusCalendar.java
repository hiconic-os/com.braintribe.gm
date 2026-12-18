package dev.hiconic.template.model.core.vd.member;

import com.braintribe.model.generic.annotation.meta.PositionalArguments;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;

@PositionalArguments({"receiver", "offset"})
public interface TemporalMinusCalendar extends TemporalCalendarCall {
    EntityType<TemporalMinusCalendar> T = EntityTypes.T(TemporalMinusCalendar.class);
}

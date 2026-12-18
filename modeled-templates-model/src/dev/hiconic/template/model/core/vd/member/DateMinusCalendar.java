package dev.hiconic.template.model.core.vd.member;

import com.braintribe.model.generic.annotation.meta.PositionalArguments;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.generic.reflection.PropertyLiteral;
import com.braintribe.model.time.DateOffset;

@PositionalArguments({"receiver", "offset", "zone"})
public interface DateMinusCalendar extends DateMemberCall {
    EntityType<DateMinusCalendar> T = EntityTypes.T(DateMinusCalendar.class);
    PropertyLiteral offset = PropertyLiteral.of(T, "offset");
    PropertyLiteral zone = PropertyLiteral.of(T, "zone");

    DateOffset getOffset();
    void setOffset(DateOffset offset);
    String getZone();
    void setZone(String zone);
}

package dev.hiconic.template.model.core.vd.member;

import com.braintribe.model.generic.annotation.meta.PositionalArguments;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.generic.reflection.PropertyLiteral;
import com.braintribe.model.time.TimeSpan;

@PositionalArguments({"receiver", "span"})
public interface DatePlusSpan extends DateMemberCall {
    EntityType<DatePlusSpan> T = EntityTypes.T(DatePlusSpan.class);
    PropertyLiteral span = PropertyLiteral.of(T, "span");

    TimeSpan getSpan();
    void setSpan(TimeSpan span);
}

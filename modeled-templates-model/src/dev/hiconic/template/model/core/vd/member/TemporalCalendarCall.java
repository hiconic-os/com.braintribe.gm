package dev.hiconic.template.model.core.vd.member;

import com.braintribe.model.generic.annotation.Abstract;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.time.DateOffset;
import dev.hiconic.temporal.model.TemporalValue;
import dev.hiconic.template.model.core.vd.MemberCall;

@Abstract
public interface TemporalCalendarCall extends MemberCall {
    EntityType<TemporalCalendarCall> T = EntityTypes.T(TemporalCalendarCall.class);
    TemporalValue getReceiver();
    void setReceiver(TemporalValue receiver);
    DateOffset getOffset();
    void setOffset(DateOffset offset);
}

package dev.hiconic.template.model.core.vd.member;

import com.braintribe.model.generic.annotation.Abstract;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.time.TimeSpan;
import dev.hiconic.temporal.model.TemporalValue;
import dev.hiconic.template.model.core.vd.MemberCall;

@Abstract
public interface TemporalSpanCall extends MemberCall {
    EntityType<TemporalSpanCall> T = EntityTypes.T(TemporalSpanCall.class);
    TemporalValue getReceiver();
    void setReceiver(TemporalValue receiver);
    TimeSpan getSpan();
    void setSpan(TimeSpan span);
}

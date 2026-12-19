package dev.hiconic.template.model.core.vd.member;

import com.braintribe.model.generic.annotation.meta.PositionalArguments;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import dev.hiconic.temporal.model.TemporalValue;
import dev.hiconic.template.model.core.vd.MemberCall;

/** Explicit formatting of a typed temporal value. */
@PositionalArguments({"receiver", "pattern"})
public interface TemporalFormat extends MemberCall {
    EntityType<TemporalFormat> T = EntityTypes.T(TemporalFormat.class);
    TemporalValue getReceiver();
    void setReceiver(TemporalValue receiver);
    String getPattern();
    void setPattern(String pattern);
    String getLocale();
    void setLocale(String locale);
}

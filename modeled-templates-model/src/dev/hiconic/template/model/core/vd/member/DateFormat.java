package dev.hiconic.template.model.core.vd.member;

import com.braintribe.model.generic.annotation.meta.PositionalArguments;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;

/** Explicit formatting of a raw Date, with locale and zone overrides. */
@PositionalArguments({"receiver", "pattern"})
public interface DateFormat extends DateMemberCall {
    EntityType<DateFormat> T = EntityTypes.T(DateFormat.class);
    String getPattern();
    void setPattern(String pattern);
    String getLocale();
    void setLocale(String locale);
    String getZone();
    void setZone(String zone);
    String getZoneId();
    void setZoneId(String zoneId);
    String getTemporal();
    void setTemporal(String temporal);
}

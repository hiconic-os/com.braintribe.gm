package dev.hiconic.template.model.core.vd.member;

import com.braintribe.model.generic.annotation.meta.PositionalArguments;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;

/** Format a number with an optional pattern; absent means the configured default. */
@PositionalArguments({"receiver", "pattern"})
public interface NumberFormat extends NumberMemberCall {
    EntityType<NumberFormat> T = EntityTypes.T(NumberFormat.class);

    String getPattern();
    void setPattern(String pattern);
    String getLocale();
    void setLocale(String locale);
}

package dev.hiconic.template.model.core.vd.member;

import java.util.Date;

import com.braintribe.model.generic.annotation.meta.PositionalArguments;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.generic.reflection.PropertyLiteral;

@PositionalArguments({"receiver", "other"})
public interface DateDifference extends DateMemberCall {
    EntityType<DateDifference> T = EntityTypes.T(DateDifference.class);
    PropertyLiteral other = PropertyLiteral.of(T, "other");

    Date getOther();
    void setOther(Date other);
}

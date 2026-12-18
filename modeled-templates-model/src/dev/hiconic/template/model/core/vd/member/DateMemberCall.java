package dev.hiconic.template.model.core.vd.member;

import java.util.Date;

import com.braintribe.model.generic.annotation.Abstract;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.generic.reflection.PropertyLiteral;

import dev.hiconic.template.model.core.vd.MemberCall;

@Abstract
public interface DateMemberCall extends MemberCall {
    EntityType<DateMemberCall> T = EntityTypes.T(DateMemberCall.class);
    PropertyLiteral receiver = PropertyLiteral.of(T, "receiver");

    Date getReceiver();
    void setReceiver(Date receiver);
}

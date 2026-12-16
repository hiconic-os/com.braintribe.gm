package dev.hiconic.template.model.core.vd.member;

import com.braintribe.model.generic.annotation.Abstract;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.generic.reflection.PropertyLiteral;
import dev.hiconic.template.model.core.vd.MemberCall;

/** Common modeled receiver slot. Its effective generic type is declared in the member registration. */
@Abstract
public interface NumberMemberCall extends MemberCall {
    EntityType<NumberMemberCall> T = EntityTypes.T(NumberMemberCall.class);
    PropertyLiteral receiver = PropertyLiteral.of(T, "receiver");
    Object getReceiver();
    void setReceiver(Object receiver);
}

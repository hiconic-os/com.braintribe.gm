package dev.hiconic.template.model.core.vd.member;

import com.braintribe.model.generic.annotation.Abstract;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.generic.reflection.PropertyLiteral;
import dev.hiconic.template.model.core.vd.MemberCall;

/** Common modeled receiver slot. Its effective generic type is declared in the member registration. */
@Abstract
public interface StringMemberCall extends MemberCall {
    EntityType<StringMemberCall> T = EntityTypes.T(StringMemberCall.class);
    PropertyLiteral receiver = PropertyLiteral.of(T, "receiver");
    String getReceiver();
    void setReceiver(String receiver);
}

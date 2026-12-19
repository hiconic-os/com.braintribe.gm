package dev.hiconic.template.model.core.vd.member;

import com.braintribe.model.generic.annotation.meta.PositionalArguments;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;

/** Typed String member for explicit output conversion. */
@PositionalArguments("receiver")
public interface StringHtmlEsc extends StringMemberCall {
    EntityType<StringHtmlEsc> T = EntityTypes.T(StringHtmlEsc.class);
}

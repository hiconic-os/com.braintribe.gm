package dev.hiconic.template.model.core.vd.member;

import com.braintribe.model.generic.annotation.meta.PositionalArguments;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.generic.reflection.PropertyLiteral;

/** Modeled invocation of the StringContains member operation. */
@PositionalArguments({"receiver", "text"})
public interface StringContains extends StringMemberCall {
    EntityType<StringContains> T = EntityTypes.T(StringContains.class);
    PropertyLiteral text = PropertyLiteral.of(T, "text");
    String getText();
    void setText(String text);
}

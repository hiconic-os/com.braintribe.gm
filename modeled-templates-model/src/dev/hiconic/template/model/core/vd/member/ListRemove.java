package dev.hiconic.template.model.core.vd.member;

import com.braintribe.model.generic.annotation.meta.PositionalArguments;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.generic.reflection.PropertyLiteral;

/** Removes the first matching value from a list. */
@PositionalArguments({"receiver", "value"})
public interface ListRemove extends CollectionMemberCall {
	EntityType<ListRemove> T = EntityTypes.T(ListRemove.class);
	PropertyLiteral value = PropertyLiteral.of(T, "value");
	Object getValue();
	void setValue(Object value);
}

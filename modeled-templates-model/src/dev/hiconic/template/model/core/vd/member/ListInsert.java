package dev.hiconic.template.model.core.vd.member;

import com.braintribe.model.generic.annotation.meta.PositionalArguments;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.generic.reflection.PropertyLiteral;

/** Inserts a value before the given list index. */
@PositionalArguments({"receiver", "index", "value"})
public interface ListInsert extends CollectionMemberCall {
	EntityType<ListInsert> T = EntityTypes.T(ListInsert.class);
	PropertyLiteral index = PropertyLiteral.of(T, "index");
	PropertyLiteral value = PropertyLiteral.of(T, "value");
	Integer getIndex();
	void setIndex(Integer index);
	Object getValue();
	void setValue(Object value);
}

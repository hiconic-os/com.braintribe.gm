package dev.hiconic.template.model.core.vd;

import com.braintribe.model.generic.annotation.meta.Alias;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;

@Alias("insert")
public interface InsertValue extends CollectionEdit {
	EntityType<InsertValue> T = EntityTypes.T(InsertValue.class);
}

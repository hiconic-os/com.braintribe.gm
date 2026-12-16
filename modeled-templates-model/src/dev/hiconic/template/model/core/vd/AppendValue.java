package dev.hiconic.template.model.core.vd;

import com.braintribe.model.generic.annotation.meta.Alias;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;

@Alias("append")
public interface AppendValue extends CollectionEdit {
	EntityType<AppendValue> T = EntityTypes.T(AppendValue.class);
}

package dev.hiconic.template.model.core.vd;

import com.braintribe.model.generic.annotation.meta.Alias;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;

@Alias("remove")
public interface RemoveValue extends CollectionEdit {
	EntityType<RemoveValue> T = EntityTypes.T(RemoveValue.class);
}

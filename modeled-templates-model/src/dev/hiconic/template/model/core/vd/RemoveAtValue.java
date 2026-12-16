package dev.hiconic.template.model.core.vd;

import com.braintribe.model.generic.annotation.meta.Alias;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;

@Alias("remove-at")
public interface RemoveAtValue extends CollectionEdit {
	EntityType<RemoveAtValue> T = EntityTypes.T(RemoveAtValue.class);
}

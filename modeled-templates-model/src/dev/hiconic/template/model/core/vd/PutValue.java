package dev.hiconic.template.model.core.vd;

import com.braintribe.model.generic.annotation.meta.Alias;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;

@Alias("put")
public interface PutValue extends CollectionEdit {
	EntityType<PutValue> T = EntityTypes.T(PutValue.class);
}

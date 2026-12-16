package dev.hiconic.template.model.core.vd;

import com.braintribe.model.generic.annotation.meta.Alias;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;

@Alias("add-to-set")
public interface AddToSet extends CollectionEdit {
	EntityType<AddToSet> T = EntityTypes.T(AddToSet.class);
}

package dev.hiconic.template.model.core.instr;

import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;

/** A list item used as the structural unit of a promoted template block. */
public interface ListItem extends StructuralScope {
	EntityType<ListItem> T = EntityTypes.T(ListItem.class);
}

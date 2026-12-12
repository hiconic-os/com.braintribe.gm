package dev.hiconic.template.model.html.structure;

import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;

import dev.hiconic.template.model.core.instr.StructuralScope;

/** An HTML list item used as the structural unit of a promoted block. */
public interface ListItem extends StructuralScope {
    EntityType<ListItem> T = EntityTypes.T(ListItem.class);
}

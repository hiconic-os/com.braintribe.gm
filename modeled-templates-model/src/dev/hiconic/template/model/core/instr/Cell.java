package dev.hiconic.template.model.core.instr;

import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;

/** A table cell used as the structural unit of a promoted template block. */
public interface Cell extends StructuralScope {
	EntityType<Cell> T = EntityTypes.T(Cell.class);
}

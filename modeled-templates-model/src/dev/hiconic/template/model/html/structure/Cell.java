package dev.hiconic.template.model.html.structure;

import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;

import dev.hiconic.template.model.core.instr.StructuralScope;

/** An HTML table cell used as the structural unit of a promoted block. */
public interface Cell extends StructuralScope {
    EntityType<Cell> T = EntityTypes.T(Cell.class);
}

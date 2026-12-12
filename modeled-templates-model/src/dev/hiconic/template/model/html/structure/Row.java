package dev.hiconic.template.model.html.structure;

import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;

import dev.hiconic.template.model.core.instr.StructuralScope;

/** An HTML table row used as the structural unit of a promoted block. */
public interface Row extends StructuralScope {
    EntityType<Row> T = EntityTypes.T(Row.class);
}

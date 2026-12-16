package dev.hiconic.template.model.core.instr;

import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;

/** A table row used as the structural unit of a promoted template block. */
public interface Row extends StructuralScope {
	EntityType<Row> T = EntityTypes.T(Row.class);
}

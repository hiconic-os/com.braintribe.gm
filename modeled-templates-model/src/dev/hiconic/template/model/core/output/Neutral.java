package dev.hiconic.template.model.core.output;

import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;

/** An expression completed without producing a value or additional output. */
public interface Neutral extends Output {
	EntityType<Neutral> T = EntityTypes.T(Neutral.class);
}

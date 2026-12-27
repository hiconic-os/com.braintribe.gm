package dev.hiconic.template.model.core.vd;

import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.generic.reflection.PropertyLiteral;

/** Template boundary: evaluate a language Unit and produce an empty output. */
public interface DiscardOutput extends ExplicitlyTypedDescriptor {
	EntityType<DiscardOutput> T = EntityTypes.T(DiscardOutput.class);
	PropertyLiteral value = PropertyLiteral.of(T, "value");

	Object getValue();
	void setValue(Object value);
}

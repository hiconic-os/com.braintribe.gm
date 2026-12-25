package dev.hiconic.template.model.core.vd;

import com.braintribe.model.generic.annotation.Abstract;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.generic.reflection.PropertyLiteral;
import dev.hiconic.template.model.core.instr.AssignmentTarget;

/** A typed collection mutation that returns its target collection. */
@Abstract
public interface CollectionEdit extends ExplicitlyTypedDescriptor {
	EntityType<CollectionEdit> T = EntityTypes.T(CollectionEdit.class);
	PropertyLiteral target = PropertyLiteral.of(T, "target");
	PropertyLiteral value = PropertyLiteral.of(T, "value");
	PropertyLiteral key = PropertyLiteral.of(T, "key");
	PropertyLiteral index = PropertyLiteral.of(T, "index");

	AssignmentTarget getTarget();
	void setTarget(AssignmentTarget target);
	Object getValue();
	void setValue(Object value);
	Object getKey();
	void setKey(Object key);
	Integer getIndex();
	void setIndex(Integer index);
}

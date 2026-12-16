package dev.hiconic.template.model.core.vd;

import com.braintribe.model.generic.annotation.Abstract;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;

/** Base for concrete, property-shaped member invocation models. */
@Abstract
public interface MemberCall extends ExplicitlyTypedDescriptor {
	EntityType<MemberCall> T = EntityTypes.T(MemberCall.class);
}

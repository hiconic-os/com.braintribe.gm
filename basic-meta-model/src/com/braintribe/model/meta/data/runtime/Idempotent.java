package com.braintribe.model.meta.data.runtime;

import com.braintribe.model.generic.annotation.meta.Description;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.meta.data.EntityTypeMetaData;

/**
 * Declares that evaluating the annotated type again with the same input has the same externally observable effect as evaluating it once.
 * This is a semantic property of the operation, independent of the transport protocol or HTTP method.
 */
@Description("Repeated evaluation with the same input has the same externally observable effect as one evaluation.")
public interface Idempotent extends EntityTypeMetaData {
	EntityType<Idempotent> T = EntityTypes.T(Idempotent.class);
}

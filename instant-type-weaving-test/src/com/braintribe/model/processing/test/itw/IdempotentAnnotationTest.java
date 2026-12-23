package com.braintribe.model.processing.test.itw;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.braintribe.model.generic.annotation.meta.Idempotent;
import com.braintribe.model.generic.annotation.meta.api.MdaHandler;
import com.braintribe.model.generic.annotation.meta.api.MetaDataAnnotations;
import com.braintribe.model.generic.GenericEntity;
import com.braintribe.model.meta.GmEntityType;
import com.braintribe.model.processing.itw.analysis.JavaTypeAnalysis;

public class IdempotentAnnotationTest {
	@Idempotent(globalId = "idempotent-test")
	private static class IdempotentOperation {}

	@Idempotent
	private interface IdempotentModelType extends GenericEntity {}

	@Test
	@SuppressWarnings({ "rawtypes", "unchecked" })
	public void convertsAnnotationToBasicMetadata() {
		MdaHandler handler = MetaDataAnnotations.registry().annoToHandler().get(Idempotent.class);
		assertNotNull("Idempotent annotation has no registered metadata handler", handler);
		Object metadata = handler.buildMdList(IdempotentOperation.class.getAnnotation(Idempotent.class), null).get(0);
		assertTrue(metadata instanceof com.braintribe.model.meta.data.runtime.Idempotent);
	}

	@Test
	public void modelAnalysisIncludesIdempotency() {
		GmEntityType modelType = (GmEntityType) new JavaTypeAnalysis().getGmType(IdempotentModelType.class);
		assertTrue(modelType.getMetaData().stream().anyMatch(com.braintribe.model.meta.data.runtime.Idempotent.class::isInstance));
	}
}

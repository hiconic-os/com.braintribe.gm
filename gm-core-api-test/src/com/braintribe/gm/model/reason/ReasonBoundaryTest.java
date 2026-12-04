// ============================================================================
// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License.
// You may obtain a copy of the License at
//
//     http://www.apache.org/licenses/LICENSE-2.0
// ============================================================================
package com.braintribe.gm.model.reason;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.Test;

import com.braintribe.model.generic.reason.model.TestReason;

public class ReasonBoundaryTest {

	@Test
	public void getCapturesReasonAndScopesActivation() {
		Reason reason = Reasons.build(TestReason.T).text("missing").toReason();

		assertThat(ReasonBoundary.isActive()).isFalse();
		Maybe<String> result = ReasonBoundary.get(() -> {
			assertThat(ReasonBoundary.isActive()).isTrue();
			return Maybe.<String>empty(reason).resolve();
		});

		assertThat(result.isEmpty()).isTrue();
		assertThat((Reason) result.whyUnsatisfied()).isSameAs(reason);
		assertThat(ReasonBoundary.isActive()).isFalse();
	}

	@Test
	public void runReturnsReasonAndDropsValueOutsideItsDeclaredChannel() {
		Reason reason = Reasons.build(TestReason.T).text("partial").toReason();
		Maybe<String> original = Maybe.incomplete("value", reason);

		Reason result = ReasonBoundary.run(original::resolve);

		assertThat(result).isSameAs(reason);
	}

	@Test
	public void runReturnsNullOnSuccess() {
		assertThat(ReasonBoundary.run(() -> {})).isNull();
	}

	@Test
	public void unrelatedExceptionsPassThrough() {
		IllegalStateException failure = new IllegalStateException("boom");

		assertThatThrownBy(() -> ReasonBoundary.get(() -> {
			throw failure;
		})).isSameAs(failure);
	}
}

// ============================================================================
// Copyright BRAINTRIBE TECHNOLOGY GMBH, Austria, 2002-2022
//
// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License.
// You may obtain a copy of the License at
//
//     http://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing, software
// distributed under the License is distributed on an "AS IS" BASIS,
// WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
// See the License for the specific language governing permissions and
// limitations under the License.
// ============================================================================
package com.braintribe.gm.model.reason;

import java.util.function.Supplier;

import com.braintribe.model.generic.ContextValue;
import com.braintribe.model.generic.GmPlatform;

import jsinterop.annotations.JsIgnore;

/**
 * Delimits a reason-aware control flow in which {@link UnsatisfiedMaybeTunneling} is expected and converted back to a
 * {@link Maybe}.
 */
public final class ReasonBoundary {

	private static final ContextValue<Boolean> active = GmPlatform.INSTANCE.newContextValue();

	private ReasonBoundary() {
	}

	/** Executes an action and returns its structural failure, or {@code null} on success. */
	@JsIgnore
	public static Reason run(Runnable action) {
		return active.bind(Boolean.TRUE, () -> {
			try {
				action.run();
				return null;
			} catch (UnsatisfiedMaybeTunneling e) {
				return e.whyUnsatisfied();
			}
		});
	}

	/** Obtains a value and converts a structurally propagated reason to an empty Maybe of the declared result type. */
	@JsIgnore
	public static <T> Maybe<T> get(Supplier<? extends T> supplier) {
		return active.bind(Boolean.TRUE, () -> {
			try {
				return Maybe.complete(supplier.get());
			} catch (UnsatisfiedMaybeTunneling e) {
				return Maybe.empty(e.whyUnsatisfied());
			}
		});
	}

	/** Intended for reason-aware framework integrations deciding whether tunneling is currently bounded. */
	@JsIgnore
	public static boolean isActive() {
		return active.isBound();
	}
}

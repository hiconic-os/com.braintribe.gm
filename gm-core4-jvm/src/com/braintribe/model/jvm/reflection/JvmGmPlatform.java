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
package com.braintribe.model.jvm.reflection;

import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;

import com.braintribe.model.generic.ContextValue;
import com.braintribe.model.generic.GenericEntity;
import com.braintribe.model.generic.reflection.AbstractGmPlatform;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.GenericModelTypeReflection;

public class JvmGmPlatform extends AbstractGmPlatform {

	@Override
	public GenericModelTypeReflection getTypeReflection() {
		return JvmGenericModelTypeReflection.getInstance();
	}

	@Override
	public void initialize() {
		// nothing to do
	}

	@Override
	public boolean isSingleThreaded() {
		return false;
	}

	@Override
	public String newUuid() {
		return UUID.randomUUID().toString();
	}

	@Override
	public <T> ContextValue<T> newContextValue() {
		return new ScopedContextValue<>();
	}

	private static class ScopedContextValue<T> implements ContextValue<T> {
		private final ScopedValue<T> value = ScopedValue.newInstance();

		@Override
		public boolean isBound() {
			return value.isBound();
		}

		@Override
		public T get() {
			return value.get();
		}

		@Override
		public <R> R bind(T boundValue, Supplier<? extends R> action) {
			try {
				return ScopedValue.where(value, boundValue).call(action::get);
			} catch (RuntimeException | Error e) {
				throw e;
			} catch (Exception e) {
				throw new IllegalStateException("Unexpected checked exception from scoped action", e);
			}
		}
	}

	@Override
	public <T extends GenericEntity> void registerStringifier(EntityType<T> baseType, Function<T, String> stringifier) {
		JvmStringifiers.register(baseType, stringifier);
	}

	@Override
	public String stringify(GenericEntity entity) {
		return JvmStringifiers.stringify(entity);
	}

}

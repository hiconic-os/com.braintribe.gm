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
package com.braintribe.model.generic;

import java.util.function.Function;

import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.GenericModelType;
import com.braintribe.model.generic.reflection.GenericModelTypeReflection;

/**
 * Provides access to platform specific functionality. Correct implementation should be provided by the {@link GmPlatformProvider}.
 */
public interface GmPlatform {

	GmPlatform INSTANCE = GmPlatformProvider.provide();
	
	GenericModelTypeReflection getTypeReflection();

	void initialize();

	boolean isSingleThreaded();

	<T extends GenericModelType> T getEssentialType(Class<?> javaType);

	String newUuid();

	<T> ContextValue<T> newContextValue();

	<T extends GenericEntity> void registerStringifier(EntityType<T> baseType, Function<T, String> stringifier);
	
	String stringify(GenericEntity entity);
}

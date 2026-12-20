package dev.hiconic.template.api;

import com.braintribe.model.generic.reflection.EntityType;

/** A registered function or instruction whose body is portable PlateScript. */
public record PlateScriptImplementation(EntityType<?> invocationType, String source, Object content, boolean instruction) {
}

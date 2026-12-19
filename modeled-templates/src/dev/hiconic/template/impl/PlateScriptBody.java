package dev.hiconic.template.impl;

import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import com.braintribe.model.generic.GenericEntity;
import com.braintribe.model.generic.reflection.EntityType;

import dev.hiconic.template.api.TemplateEvaluationContext;
import dev.hiconic.template.api.TemplateSyntaxDialect;
import dev.hiconic.template.impl.parser.StandardTemplateApiResolver;
import dev.hiconic.template.model.core.TemplateNode;

/** A modeled PlateScript body with a modeled invocation as its input. */
final class PlateScriptBody {
	private final Object content;

	private PlateScriptBody(Object content) {
		this.content = java.util.Objects.requireNonNull(content, "content");
	}

	static PlateScriptBody modeled(Object content) {
		return new PlateScriptBody(content);
	}

	static PlateScriptBody parse(ConfigurableTemplateExpertRegistry registry, EntityType<?> invocationType, String source) {
		if (source == null || source.isBlank())
			throw new IllegalArgumentException("PlateScript source must not be blank");
		var resolver = new StandardTemplateApiResolver(registry, invocationType, "input", null);
		resolver.setSyntaxDialect(TemplateSyntaxDialect.MODERN);
		var parsed = resolver.resolveValue(source, null);
		if (parsed.isUnsatisfied())
			throw new IllegalArgumentException("Invalid PlateScript body: " + parsed.whyUnsatisfied().stringify());
		return modeled(parsed.get().value());
	}

	Object evaluate(TemplateEvaluationContext context, Object invocation) {
		// Resolve arguments in the caller's scope before the body shadows `input`.
		// Member call properties can themselves hold ValueDescriptors.
		GenericEntity source = (GenericEntity) invocation;
		GenericEntity arguments = source.entityType().create();
		for (var property : source.entityType().getProperties())
			property.set(arguments, TemplateValues.evaluate(context, property.get(source)));
		var result = new AtomicReference<Object>();
		context.withVariables(Map.of("input", arguments), () -> {
			if (content instanceof TemplateNode node) context.evaluate(node);
			else result.set(TemplateValues.evaluate(context, content));
		});
		return result.get();
	}
}

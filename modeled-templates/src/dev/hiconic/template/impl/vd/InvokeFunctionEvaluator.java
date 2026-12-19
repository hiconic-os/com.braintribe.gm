package dev.hiconic.template.impl.vd;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import com.braintribe.gm.model.reason.Maybe;
import com.braintribe.model.generic.value.ValueDescriptor;

import dev.hiconic.template.api.TemplateEvaluationContext;
import dev.hiconic.template.api.VdEvaluator;
import dev.hiconic.template.impl.TemplateValues;
import dev.hiconic.template.model.core.decl.RuntimePropertySpecification;
import dev.hiconic.template.model.core.decl.RuntimePropertyValue;
import dev.hiconic.template.model.core.vd.InvokeFunction;

public class InvokeFunctionEvaluator implements VdEvaluator<InvokeFunction, Object> {
	@Override
	public Maybe<Object> transform(TemplateEvaluationContext context, InvokeFunction call) {
		Map<String, Object> arguments = new LinkedHashMap<>();
		for (RuntimePropertySpecification parameter : call.getDefinition().getArgumentType().getProperties()) {
			ValueDescriptor descriptor = RuntimePropertySpecification.defaultValue.property().getVdDirect(parameter);
			arguments.put(parameter.getName(), TemplateValues.evaluate(context,
					descriptor == null ? parameter.getDefaultValue() : context.evaluate(descriptor)));
		}
		for (RuntimePropertyValue argument : call.getArguments().getValues()) {
			ValueDescriptor descriptor = RuntimePropertyValue.value.property().getVdDirect(argument);
			arguments.put(argument.getSpecification().getName(), TemplateValues.evaluate(context,
					descriptor == null ? argument.getValue() : context.evaluate(descriptor)));
		}
		AtomicReference<Object> result = new AtomicReference<>();
		ValueDescriptor body = dev.hiconic.template.model.core.decl.FunctionDefinition.body.property()
				.getVdDirect(call.getDefinition());
		context.withVariables(arguments, () -> result.set(TemplateValues.evaluate(context,
				body == null ? call.getDefinition().getBody() : body)));
		return Maybe.complete(result.get());
	}
}

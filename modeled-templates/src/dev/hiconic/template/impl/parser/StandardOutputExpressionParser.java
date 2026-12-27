package dev.hiconic.template.impl.parser;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;

import com.braintribe.gm.model.reason.Maybe;
import com.braintribe.gm.model.reason.essential.ParseError;
import com.braintribe.model.generic.enhance.EnhancedEntity;
import com.braintribe.model.generic.reflection.GenericModelType;
import com.braintribe.model.generic.value.ValueDescriptor;
import com.braintribe.model.meta.data.prompt.Temporal;
import com.braintribe.model.meta.data.prompt.TimeZoneless;
import com.braintribe.model.meta.data.constraint.DateClipping;
import com.braintribe.model.processing.meta.cmd.builders.PropertyMdResolver;
import com.braintribe.model.time.DateOffsetUnit;

import dev.hiconic.template.api.TemplateExpertRegistry;
import dev.hiconic.template.api.MemberFunctionBinding;
import dev.hiconic.template.api.MemberFunctionTypes;
import dev.hiconic.template.api.ValueConversionBinding;
import dev.hiconic.template.impl.EvaluationPai;
import dev.hiconic.template.model.core.OutputNode;
import dev.hiconic.template.model.core.output.SafeOutput;
import dev.hiconic.template.model.core.output.Neutral;
import dev.hiconic.template.model.core.Unit;
import dev.hiconic.template.model.core.output.FormatDate;
import dev.hiconic.template.model.core.vd.UnaryOperation;
import dev.hiconic.template.model.core.vd.DiscardOutput;
import dev.hiconic.template.model.core.vd.MemberCall;
import dev.hiconic.template.model.parse.TextRange;
import dev.hiconic.template.model.meta.DefaultTransformer;

/** Builds OutputNode through the same general expression parser used everywhere else. */
public class StandardOutputExpressionParser {
	private final TemplateExpertRegistry registry;
	private final TemplateValueExpressionResolver resolver;

	public StandardOutputExpressionParser(TemplateExpertRegistry registry, TemplateValueExpressionResolver resolver) {
		this.registry = registry;
		this.resolver = resolver;
	}

	public Maybe<OutputNode> parse(String expression, TextRange range) {
		Maybe<ParsedValueExpression> parsed = resolver.resolveValue(expression, range);
		if (parsed.isUnsatisfied()) return Maybe.empty(parsed.whyUnsatisfied());
		if (NullLiteral.is(parsed.get().value())) {
			OutputNode output = OutputNode.T.create();
			output.setOutput(null);
			return Maybe.complete(output);
		}
		if (parsed.get().type() == Neutral.T) {
			OutputNode output = OutputNode.T.create();
			OutputNode.output.property().setVdDirect(output, (ValueDescriptor) parsed.get().value());
			return Maybe.complete(output);
		}
		if (parsed.get().type() == Unit.T) {
			DiscardOutput discard = DiscardOutput.T.create();
			discard.setTypeSignature(Neutral.T.getTypeSignature());
			Object value = parsed.get().value();
			if (value instanceof ValueDescriptor descriptor)
				DiscardOutput.value.property().setVdDirect(discard, descriptor);
			else discard.setValue(value);
			OutputNode output = OutputNode.T.create();
			OutputNode.output.property().setVdDirect(output, discard);
			return Maybe.complete(output);
		}
		// Complete a bare expression to the sink's admitted output ceiling (default SafeOutput; a
		// document sink widens it to Output, so a bare Resource can complete to ImageOutput).
		Maybe<ParsedValueExpression> completed = completeTo(parsed.get(), registry.supportedOutputType(),
				resolver.outputPropertyMetadata(parsed.get()));
		if (completed.isUnsatisfied()) return Maybe.empty(completed.whyUnsatisfied());
		OutputNode output = OutputNode.T.create();
		Object value = completed.get().value();
		if (value instanceof ValueDescriptor descriptor)
			OutputNode.output.property().setVdDirect(output, descriptor);
		else if (value instanceof SafeOutput safe)
			output.setOutput(safe);
		else return Maybe.empty(ParseError.create("Output expression does not evaluate to SafeOutput"));
		return Maybe.complete(output);
	}

	private Maybe<ParsedValueExpression> completeTo(ParsedValueExpression value, GenericModelType targetType,
			PropertyMdResolver metadata) {
		if (value.type() != null && targetType.isAssignableFrom(value.type())) return Maybe.complete(value);
		if (metadata != null) {
			DefaultTransformer selected = metadata.meta(DefaultTransformer.T).exclusive();
			String name = selected == null ? null : selected.getTransformer();
			if (name != null) {
				GenericModelType sourceType = value.type();
				ValueConversionBinding binding = registry.conversionTypes().stream()
						.filter(type -> type.getTypeSignature().equals(name) || type.getShortName().equals(name))
						.map(type -> registry.findConversion(type, sourceType))
						.filter(java.util.Objects::nonNull).findFirst().orElse(null);
				if (binding == null)
					return Maybe.empty(ParseError.create("Unknown or inapplicable default transformer '" + name + "'"));
				value = apply(value, binding, metadata);
				if (targetType.isAssignableFrom(value.type())) return Maybe.complete(value);
			}
		}
		DefaultChain chain = defaultChain(value.type(), targetType);
		if (chain.steps() == null) return Maybe.empty(ParseError.create("Cannot find default value conversion from "
				+ (value.type() == null ? "<unknown>" : value.type().getTypeSignature()) + " to " + targetType.getTypeSignature()));
		if (chain.ambiguous()) return Maybe.empty(ParseError.create("Ambiguous default value conversion from "
				+ value.type().getTypeSignature() + " to " + targetType.getTypeSignature()
				+ "; select a conversion explicitly"));
		ParsedValueExpression current = value;
		for (DefaultStep step : chain.steps()) current = step.member() == null
				? apply(current, step.conversion(), metadata) : applyMember(current, step);
		return Maybe.complete(current);
	}

	private ParsedValueExpression applyMember(ParsedValueExpression input, DefaultStep step) {
		MemberFunctionBinding binding = step.member();
		MemberCall descriptor = binding.invocationType().create();
		var receiver = descriptor.entityType().findProperty(binding.definition().getReceiverProperty());
		if (input.value() instanceof ValueDescriptor vd)
			receiver.setVdDirect(descriptor, vd);
		else receiver.setDirect(descriptor, input.value());
		descriptor.setTypeSignature(step.outputType().getTypeSignature());
		if (descriptor instanceof EnhancedEntity enhanced) enhanced.pushPai(new EvaluationPai());
		return new ParsedValueExpression(descriptor, step.outputType());
	}

	private ParsedValueExpression apply(ParsedValueExpression input, ValueConversionBinding binding,
			PropertyMdResolver metadata) {
		ValueDescriptor descriptor = binding.descriptorType().create();
		if (descriptor instanceof FormatDate date && metadata != null) {
			Temporal temporal = metadata.meta(Temporal.T).exclusive();
			if (temporal != null) date.setTemporal(temporal.getTemporalType().name());
			else {
				DateClipping clipping = metadata.meta(DateClipping.T).exclusive();
				if (clipping != null) {
					if (clipping.getLower() == DateOffsetUnit.day) date.setTemporal("DATE");
					else if (clipping.getUpper() == DateOffsetUnit.hour) date.setTemporal("TIME");
					else date.setTemporal("TIMESTAMP");
				}
			}
			if (metadata.is(TimeZoneless.T)) date.setZone("UTC");
		}
		if (!(descriptor instanceof UnaryOperation unary))
			throw new IllegalStateException("Default conversion VD has no unary operand: " + binding.descriptorType());
		var operand = unary.entityType().findProperty("operand");
		if (input.value() instanceof ValueDescriptor vd)
			operand.setVdDirect(unary, vd);
		else operand.setDirect(unary, input.value());
		unary.setInputType(DefinitionTools.type(input.type().getTypeSignature()));
		unary.setTypeSignature(binding.outputType().getTypeSignature());
		resolver.recordOutputConversionInput(unary, input.type());
		if (descriptor instanceof EnhancedEntity enhanced) enhanced.pushPai(new EvaluationPai());
		return new ParsedValueExpression(descriptor, binding.outputType());
	}

	private DefaultChain defaultChain(GenericModelType source, GenericModelType target) {
		if (source == null) return new DefaultChain(null, false);
		Queue<Path> queue = new ArrayDeque<>();
		Map<GenericModelType, Integer> visited = new IdentityHashMap<>();
		queue.add(new Path(source, new ArrayList<>()));
		visited.put(source, 0);
		List<DefaultStep> shortest = null;
		boolean ambiguous = false;
		while (!queue.isEmpty()) {
			Path path = queue.remove();
			if (shortest != null && path.chain.size() >= shortest.size()) continue;
			for (DefaultStep step : defaultSteps(path.type)) {
				List<DefaultStep> next = new ArrayList<>(path.chain);
				next.add(step);
				if (target.isAssignableFrom(step.outputType())) {
					if (shortest == null || next.size() < shortest.size()) {
						shortest = next;
						ambiguous = false;
					} else if (next.size() == shortest.size()) ambiguous = true;
					continue;
				}
				Integer depth = visited.get(step.outputType());
				if (depth == null || depth >= next.size()) {
					visited.put(step.outputType(), next.size());
					queue.add(new Path(step.outputType(), next));
				}
			}
		}
		return new DefaultChain(shortest, ambiguous);
	}

	private List<DefaultStep> defaultSteps(GenericModelType source) {
		List<DefaultStep> result = new ArrayList<>();
		for (ValueConversionBinding conversion : registry.defaultConversions())
			if (conversion.inputType().isAssignableFrom(source))
				result.add(new DefaultStep(conversion, null, conversion.outputType()));
		for (MemberFunctionBinding member : registry.memberFunctions()) {
			if (!member.definition().getDefaultConversion()) continue;
			var variables = MemberFunctionTypes.bind(member.definition().getReceiverType(), source);
			if (variables == null) continue;
			GenericModelType output = MemberFunctionTypes.resolve(member.definition().getResultType(), variables);
			if (output != null) result.add(new DefaultStep(null, member, output));
		}
		return result;
	}

	private record DefaultStep(ValueConversionBinding conversion, MemberFunctionBinding member, GenericModelType outputType) {}
	private record DefaultChain(List<DefaultStep> steps, boolean ambiguous) {}

	private static final class Path {
		final GenericModelType type;
		final List<DefaultStep> chain;
		Path(GenericModelType type, List<DefaultStep> chain) { this.type = type; this.chain = chain; }
	}
}

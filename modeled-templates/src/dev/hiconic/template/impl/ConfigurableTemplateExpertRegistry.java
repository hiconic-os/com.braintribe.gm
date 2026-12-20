package dev.hiconic.template.impl;

import java.util.HashMap;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.GenericModelType;
import com.braintribe.model.generic.value.ValueDescriptor;

import dev.hiconic.template.api.TemplateExpertRegistry;
import dev.hiconic.template.api.PlateScriptImplementation;
import dev.hiconic.template.api.MemberFunctionBinding;
import dev.hiconic.template.api.MemberFunctionExpert;
import dev.hiconic.template.model.core.MemberFunctionDefinition;
import dev.hiconic.template.api.ExpressionFormBinding;
import dev.hiconic.template.api.ExpressionFormExpert;
import dev.hiconic.template.model.core.ExpressionFormDefinition;
import dev.hiconic.template.model.core.DirectiveFormDefinition;
import dev.hiconic.template.api.ScalarEntityParser;
import dev.hiconic.template.api.TemplateNodeEvaluator;
import dev.hiconic.template.api.ValueConversion;
import dev.hiconic.template.api.ValueConversionBinding;
import dev.hiconic.template.api.VdEvaluator;
import dev.hiconic.template.model.core.TemplateNode;
import dev.hiconic.template.model.core.output.SafeOutput;

public class ConfigurableTemplateExpertRegistry implements TemplateExpertRegistry {
	@Override
	public <C extends dev.hiconic.template.model.core.vd.MemberCall> void registerMemberFunction(
			EntityType<C> invocationType, MemberFunctionDefinition definition) {
		Objects.requireNonNull(definition, "definition");
		if (definition.getContent() instanceof TemplateNode)
			throw new IllegalArgumentException("Member function content must be a value, not a TemplateNode");
		PlateScriptBody body = definition.getContent() != null
				? PlateScriptBody.modeled(definition.getContent())
				: PlateScriptBody.parse(this, invocationType, definition.getSource());
		registerMemberFunction(invocationType, definition,
				(context, invocation) -> com.braintribe.gm.model.reason.Maybe.complete(body.evaluate(context, invocation)));
	}

	@Override
	public <V extends ValueDescriptor> void registerPlateScriptFunction(EntityType<V> invocationType, String source) {
		registerPlateScriptFunctionBody(invocationType, PlateScriptBody.parse(this, invocationType, source));
		plateScriptImplementations.put(invocationType, new PlateScriptImplementation(invocationType, source, null, false));
	}

	@Override
	public <V extends ValueDescriptor> void registerPlateScriptFunction(EntityType<V> invocationType, Object content) {
		if (content instanceof TemplateNode)
			throw new IllegalArgumentException("Function content must be a value, not a TemplateNode");
		registerPlateScriptFunctionBody(invocationType, PlateScriptBody.modeled(content));
		plateScriptImplementations.put(invocationType, new PlateScriptImplementation(invocationType, null, content, false));
	}

	/** Evaluate the resolved model locally and retain source for clients that cannot decode that model yet. */
	public <V extends ValueDescriptor> void registerPlateScriptFunction(EntityType<V> invocationType, String source, Object content) {
		registerPlateScriptFunction(invocationType, content);
		plateScriptImplementations.put(invocationType, new PlateScriptImplementation(invocationType, source, content, false));
	}

	private <V extends ValueDescriptor> void registerPlateScriptFunctionBody(EntityType<V> invocationType, PlateScriptBody body) {
		registerVdEvaluator(invocationType,
				(context, invocation) -> com.braintribe.gm.model.reason.Maybe.complete(body.evaluate(context, invocation)));
	}

	@Override
	public <N extends TemplateNode> void registerPlateScriptInstruction(EntityType<N> invocationType, String source) {
		registerPlateScriptInstructionBody(invocationType, PlateScriptBody.parse(this, invocationType, source));
		plateScriptImplementations.put(invocationType, new PlateScriptImplementation(invocationType, source, null, true));
	}

	@Override
	public <N extends TemplateNode> void registerPlateScriptInstruction(EntityType<N> invocationType, Object content) {
		registerPlateScriptInstructionBody(invocationType, PlateScriptBody.modeled(content));
		plateScriptImplementations.put(invocationType, new PlateScriptImplementation(invocationType, null, content, true));
	}

	public <N extends TemplateNode> void registerPlateScriptInstruction(EntityType<N> invocationType, String source, Object content) {
		registerPlateScriptInstruction(invocationType, content);
		plateScriptImplementations.put(invocationType, new PlateScriptImplementation(invocationType, source, content, true));
	}

	private <N extends TemplateNode> void registerPlateScriptInstructionBody(EntityType<N> invocationType, PlateScriptBody body) {
		registerEvaluator(invocationType, (context, invocation) -> body.evaluate(context, invocation));
	}
	private final Map<EntityType<?>, TemplateNodeEvaluator<?>> evaluators = new HashMap<>();
	private final Map<String, ExpressionFormBinding> expressionForms = new java.util.LinkedHashMap<>();
	private final Map<String, DirectiveFormDefinition> directiveForms = new java.util.LinkedHashMap<>();
	private final Map<String, MemberFunctionBinding> memberFunctions = new java.util.LinkedHashMap<>();
	private final Map<EntityType<?>, PlateScriptImplementation> plateScriptImplementations = new java.util.LinkedHashMap<>();
	private final Map<EntityType<?>, VdEvaluator<?, ?>> vdEvaluators = new HashMap<>();
	private final Map<EntityType<?>, ScalarEntityParser<?>> scalarParsers = new HashMap<>();
	private final Map<ConversionKey, ValueConversion<?, ?, ?>> conversions = new HashMap<>();
	private final List<ValueConversionBinding> conversionBindings = new ArrayList<>();
	private GenericModelType supportedOutputType = SafeOutput.T;

	public ConfigurableTemplateExpertRegistry() {
	}

	private ConfigurableTemplateExpertRegistry(ConfigurableTemplateExpertRegistry source) {
		evaluators.putAll(source.evaluators);
		expressionForms.putAll(source.expressionForms);
		directiveForms.putAll(source.directiveForms);
		memberFunctions.putAll(source.memberFunctions);
		plateScriptImplementations.putAll(source.plateScriptImplementations);
		vdEvaluators.putAll(source.vdEvaluators);
		scalarParsers.putAll(source.scalarParsers);
		conversions.putAll(source.conversions);
		conversionBindings.addAll(source.conversionBindings);
		supportedOutputType = source.supportedOutputType;
	}

	/** Widens the sink's admitted output ceiling (default {@link SafeOutput}); e.g. a document sink to {@code Output}. */
	public void setSupportedOutputType(GenericModelType supportedOutputType) {
		this.supportedOutputType = supportedOutputType;
	}

	@Override
	public GenericModelType supportedOutputType() {
		return supportedOutputType;
	}

	public ConfigurableTemplateExpertRegistry copy() {
		return new ConfigurableTemplateExpertRegistry(this);
	}

	@Override
	public void registerExpressionForm(ExpressionFormDefinition definition, ExpressionFormExpert expert) {
		Objects.requireNonNull(definition, "definition");
		Objects.requireNonNull(expert, "expert");
		String name = Objects.requireNonNull(definition.getName(), "definition.name");
		if (name.isBlank() || expressionForms.containsKey(name))
			throw new IllegalArgumentException("Invalid or duplicate expression form: " + name);
		expressionForms.put(name, new ExpressionFormBinding(definition, expert));
	}

	@Override
	public List<ExpressionFormBinding> expressionForms() { return List.copyOf(expressionForms.values()); }

	@Override
	public void registerDirectiveForm(DirectiveFormDefinition definition) {
		Objects.requireNonNull(definition, "definition");
		String name = Objects.requireNonNull(definition.getName(), "definition.name");
		if (name.isBlank() || directiveForms.containsKey(name))
			throw new IllegalArgumentException("Invalid or duplicate directive form: " + name);
		directiveForms.put(name, definition);
	}

	@Override
	public List<DirectiveFormDefinition> directiveForms() { return List.copyOf(directiveForms.values()); }
	@Override
	public List<PlateScriptImplementation> plateScriptImplementations() { return List.copyOf(plateScriptImplementations.values()); }

	@Override
	public <C extends dev.hiconic.template.model.core.vd.MemberCall> void registerMemberFunction(
			EntityType<C> invocationType, MemberFunctionDefinition definition, MemberFunctionExpert<C> expert) {
		Objects.requireNonNull(definition, "definition");
		Objects.requireNonNull(expert, "expert");
		Objects.requireNonNull(invocationType, "invocationType");
		String id = Objects.requireNonNull(definition.getFunctionId(), "definition.functionId");
		if (id.isBlank() || memberFunctions.containsKey(id))
			throw new IllegalArgumentException("Invalid or duplicate member function: " + id);
		if (definition.getName() == null || definition.getName().isBlank()
				|| definition.getReceiverType() == null || definition.getResultType() == null
				|| definition.getParameters() == null)
			throw new IllegalArgumentException("Incomplete member function: " + id);
		if ("[]".equals(definition.getOperator()) && definition.getParameters().size() != 1
				|| "[]=".equals(definition.getOperator()) && definition.getParameters().size() != 2)
			throw new IllegalArgumentException("Invalid index operator arity: " + id);
		if (definition.getInvocationType() == null) definition.setInvocationType(invocationType.getTypeSignature());
		if (!definition.getInvocationType().equals(invocationType.getTypeSignature()))
			throw new IllegalArgumentException("Member invocation type mismatch: " + id);
		if (definition.getReceiverProperty() == null || invocationType.findProperty(definition.getReceiverProperty()) == null)
			throw new IllegalArgumentException("Unknown member receiver property: " + id);
		for (var parameter : definition.getParameters())
			if (parameter.getPropertyName() == null || invocationType.findProperty(parameter.getPropertyName()) == null)
				throw new IllegalArgumentException("Unknown member argument property: " + id + "." + parameter.getName());
		if (definition.getDefaultConversion() && (definition.getWritesReceiver()
				|| definition.getParameters().stream().anyMatch(parameter -> !parameter.getOptional())))
			throw new IllegalArgumentException("Default member conversion must be pure and callable without arguments: " + id);
		if (definition.getOperator() != null && !definition.getOperator().isBlank()) {
			if (definition.getOperatorProperties() == null
					|| definition.getOperatorProperties().size() != definition.getParameters().size())
				throw new IllegalArgumentException("Invalid member operator property binding: " + id);
			for (String propertyName : definition.getOperatorProperties())
				if (invocationType.findProperty(propertyName) == null)
					throw new IllegalArgumentException("Unknown member operator property: " + id + "." + propertyName);
		}
		memberFunctions.put(id, new MemberFunctionBinding(definition, invocationType));
		registerVdEvaluator(invocationType, (context, invocation) -> expert.evaluate(context, invocation));
	}

	@Override
	public List<MemberFunctionBinding> memberFunctions() { return List.copyOf(memberFunctions.values()); }

	@Override
	public MemberFunctionBinding findMemberFunction(String id) { return memberFunctions.get(id); }

	@Override
	public <V extends ValueDescriptor, I, O> void registerConversion(EntityType<V> descriptorType, GenericModelType inType,
			GenericModelType outType, ValueConversion<I, V, O> conversion) {
		registerConversion(descriptorType, inType, outType, conversion, false);
	}

	@Override
	public <V extends ValueDescriptor, I, O> void registerDefaultConversion(EntityType<V> descriptorType, GenericModelType inType,
			GenericModelType outType, ValueConversion<I, V, O> conversion) {
		registerConversion(descriptorType, inType, outType, conversion, true);
	}

	private <V extends ValueDescriptor, I, O> void registerConversion(EntityType<V> descriptorType, GenericModelType inType,
			GenericModelType outType, ValueConversion<I, V, O> conversion, boolean defaultConversion) {
		ConversionKey key = new ConversionKey(descriptorType, inType, outType);
		conversions.put(key, conversion);
		conversionBindings.removeIf(binding -> key.matches(binding));
		conversionBindings.add(new ValueConversionBinding(descriptorType, inType, outType, conversion, defaultConversion));
	}

	@Override
	public <N extends TemplateNode> void registerEvaluator(EntityType<N> nodeType, TemplateNodeEvaluator<N> evaluator) {
		evaluators.put(nodeType, evaluator);
	}

	@Override
	public <E extends com.braintribe.model.generic.GenericEntity> void registerScalarParser(EntityType<E> entityType, ScalarEntityParser<E> parser) {
		scalarParsers.put(entityType, parser);
	}

	@Override
	public ScalarEntityParser<?> findScalarParser(EntityType<?> entityType) { return scalarParsers.get(entityType); }

	@Override
	public List<EntityType<?>> scalarEntityTypes() { return List.copyOf(scalarParsers.keySet()); }

	@Override
	public <V extends ValueDescriptor, O> void registerVdEvaluator(EntityType<V> descriptorType, VdEvaluator<V, O> evaluator) {
		vdEvaluators.put(descriptorType, evaluator);
	}

	@Override
	public TemplateNodeEvaluator<?> findEvaluator(EntityType<?> nodeType) {
		return evaluators.get(nodeType);
	}

	@Override
	public VdEvaluator<?, ?> findVdEvaluator(EntityType<?> descriptorType) {
		return vdEvaluators.get(descriptorType);
	}

	@Override
	@SuppressWarnings("unchecked")
	public List<EntityType<? extends ValueDescriptor>> valueDescriptorTypes() {
		Set<EntityType<? extends ValueDescriptor>> result = new LinkedHashSet<>();
		for (EntityType<?> type : vdEvaluators.keySet())
			if (!dev.hiconic.template.model.core.vd.MemberCall.T.isAssignableFrom(type))
				result.add((EntityType<? extends ValueDescriptor>) type);
		return List.copyOf(result);
	}

	public ValueConversion<?, ?, ?> findConversion(EntityType<?> descriptorType, GenericModelType inputType,
			GenericModelType outputType) {
		return conversions.get(new ConversionKey(descriptorType, inputType, outputType));
	}

	@Override
	public ValueConversionBinding findConversion(EntityType<?> descriptorType, GenericModelType inputType) {
		for (ValueConversionBinding binding : conversionBindings)
			if (binding.descriptorType().isAssignableFrom(descriptorType)
					&& binding.inputType().isAssignableFrom(inputType))
				return binding;
		return null;
	}

	@Override
	public List<ValueConversionBinding> findConversions(EntityType<?> descriptorType) {
		List<ValueConversionBinding> result = new ArrayList<>();
		for (ValueConversionBinding binding : conversionBindings)
			if (binding.descriptorType().isAssignableFrom(descriptorType))
				result.add(binding);
		return Collections.unmodifiableList(result);
	}

	@Override
	public List<ValueConversionBinding> defaultConversions() {
		List<ValueConversionBinding> result = new ArrayList<>();
		for (ValueConversionBinding binding : conversionBindings)
			if (binding.defaultConversion())
				result.add(binding);
		return Collections.unmodifiableList(result);
	}

	@Override
	public List<EntityType<? extends ValueDescriptor>> conversionTypes() {
		Set<EntityType<? extends ValueDescriptor>> result = new LinkedHashSet<>();
		for (ValueConversionBinding binding : conversionBindings)
			result.add(binding.descriptorType());
		return List.copyOf(result);
	}

	private static final class ConversionKey {
		private final EntityType<?> descriptorType;
		private final GenericModelType inputType;
		private final GenericModelType outputType;

		private ConversionKey(EntityType<?> descriptorType, GenericModelType inputType, GenericModelType outputType) {
			this.descriptorType = descriptorType;
			this.inputType = inputType;
			this.outputType = outputType;
		}

		@Override
		public int hashCode() {
			return Objects.hash(descriptorType, inputType, outputType);
		}

		@Override
		public boolean equals(Object obj) {
			if (this == obj)
				return true;
			if (!(obj instanceof ConversionKey))
				return false;
			ConversionKey other = (ConversionKey) obj;
			return Objects.equals(descriptorType, other.descriptorType)
					&& Objects.equals(inputType, other.inputType)
					&& Objects.equals(outputType, other.outputType);
		}

		private boolean matches(ValueConversionBinding binding) {
			return Objects.equals(descriptorType, binding.descriptorType())
					&& Objects.equals(inputType, binding.inputType())
					&& Objects.equals(outputType, binding.outputType());
		}
	}
}

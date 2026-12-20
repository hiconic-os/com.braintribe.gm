package dev.hiconic.template.api;

import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.GenericModelType;
import com.braintribe.model.generic.value.ValueDescriptor;

import dev.hiconic.template.model.core.TemplateNode;
import dev.hiconic.template.model.core.ExpressionFormDefinition;
import dev.hiconic.template.model.core.DirectiveFormDefinition;
import dev.hiconic.template.model.core.output.SafeOutput;
public interface TemplateExpertRegistry {
	/** Register a member, including an operator, whose body is PlateScript. */
	default <C extends dev.hiconic.template.model.core.vd.MemberCall> void registerMemberFunction(
			EntityType<C> invocationType, dev.hiconic.template.model.core.MemberFunctionDefinition definition) {
		throw new UnsupportedOperationException("PlateScript member functions are not supported by this registry");
	}
	default <C extends dev.hiconic.template.model.core.vd.MemberCall> void registerMemberFunction(
			EntityType<C> invocationType, dev.hiconic.template.model.core.MemberFunctionDefinition definition,
			MemberFunctionExpert<C> expert) {
		throw new UnsupportedOperationException("Member functions are not supported by this registry");
	}
	default java.util.List<MemberFunctionBinding> memberFunctions() { return java.util.List.of(); }
	default MemberFunctionBinding findMemberFunction(String id) { return null; }
	default void registerExpressionForm(ExpressionFormDefinition definition, ExpressionFormExpert expert) {
		throw new UnsupportedOperationException("Expression form registration is not supported by this registry");
	}

	default java.util.List<ExpressionFormBinding> expressionForms() { return java.util.List.of(); }

	default void registerDirectiveForm(DirectiveFormDefinition definition) {
		throw new UnsupportedOperationException("Directive form registration is not supported by this registry");
	}

	default java.util.List<DirectiveFormDefinition> directiveForms() { return java.util.List.of(); }
	default java.util.List<PlateScriptImplementation> plateScriptImplementations() { return java.util.List.of(); }

	/** Registers a modeled value call implemented by a PlateScript expression. */
	default <V extends ValueDescriptor> void registerPlateScriptFunction(EntityType<V> invocationType, String source) {
		throw new UnsupportedOperationException("PlateScript functions are not supported by this registry");
	}
	/** Registers an already modeled value expression; parsing is the caller's responsibility. */
	default <V extends ValueDescriptor> void registerPlateScriptFunction(EntityType<V> invocationType, Object content) {
		throw new UnsupportedOperationException("Modeled PlateScript functions are not supported by this registry");
	}

	/** Registers a modeled instruction implemented by a PlateScript expression. */
	default <N extends TemplateNode> void registerPlateScriptInstruction(EntityType<N> invocationType, String source) {
		throw new UnsupportedOperationException("PlateScript instructions are not supported by this registry");
	}
	/** Registers an already modeled expression or template node as an instruction body. */
	default <N extends TemplateNode> void registerPlateScriptInstruction(EntityType<N> invocationType, Object content) {
		throw new UnsupportedOperationException("Modeled PlateScript instructions are not supported by this registry");
	}

	/**
	 * The ceiling of output types this configuration's sink admits (the sink capability behind
	 * {@code ValidationContext.supportedOutputType()}). Defaults to {@code SafeOutput} — the
	 * text-capable branch every sink understands; a document sink widens it (e.g. to {@code Output})
	 * so it may emit sink-specific outputs like images.
	 */
	default GenericModelType supportedOutputType() {
		return SafeOutput.T;
	}

	<V extends ValueDescriptor, I, O> void registerConversion(EntityType<V> descriptorType, GenericModelType inType,
			GenericModelType outType, ValueConversion<I, V, O> conversion);
	default <V extends ValueDescriptor, I, O> void registerDefaultConversion(EntityType<V> descriptorType,
			GenericModelType inType, GenericModelType outType, ValueConversion<I, V, O> conversion) {
		registerConversion(descriptorType, inType, outType, conversion);
	}
	<N extends TemplateNode> void registerEvaluator(EntityType<N> nodeType, TemplateNodeEvaluator<N> transformer);
	<E extends com.braintribe.model.generic.GenericEntity> void registerScalarParser(EntityType<E> entityType, ScalarEntityParser<E> parser);
	<V extends ValueDescriptor, O> void registerVdEvaluator(EntityType<V> descriptorType, VdEvaluator<V, O> evaluator);

	default TemplateNodeEvaluator<?> findEvaluator(EntityType<?> nodeType) {
		return null;
	}

	default VdEvaluator<?, ?> findVdEvaluator(EntityType<?> descriptorType) {
		return null;
	}
	default ScalarEntityParser<?> findScalarParser(EntityType<?> entityType) { return null; }

	/** Entity types known through scalar parsers and therefore available to the
	 * generic entity/alias resolver even when no model CMD resolver is present. */
	default java.util.List<EntityType<?>> scalarEntityTypes() {
		return java.util.List.of();
	}

	default java.util.List<EntityType<? extends ValueDescriptor>> valueDescriptorTypes() {
		return java.util.List.of();
	}

	default ValueConversionBinding findConversion(EntityType<?> descriptorType, GenericModelType inputType) {
		return null;
	}

	default java.util.List<ValueConversionBinding> findConversions(EntityType<?> descriptorType) {
		return java.util.List.of();
	}

	default java.util.List<ValueConversionBinding> defaultConversions() {
		return java.util.List.of();
	}

	default java.util.List<EntityType<? extends ValueDescriptor>> conversionTypes() {
		return java.util.List.of();
	}
}

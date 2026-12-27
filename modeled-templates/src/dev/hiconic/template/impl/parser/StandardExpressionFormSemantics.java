package dev.hiconic.template.impl.parser;

import dev.hiconic.platescript.PlateScriptSyntax;
import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.braintribe.gm.model.reason.Maybe;
import com.braintribe.gm.model.reason.essential.ParseError;
import com.braintribe.model.generic.GenericEntity;
import com.braintribe.model.generic.GMF;
import com.braintribe.model.generic.reflection.CollectionType;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EssentialTypes;
import com.braintribe.model.generic.reflection.GenericModelType;
import com.braintribe.model.generic.reflection.MapType;
import com.braintribe.model.generic.reflection.Property;
import com.braintribe.model.generic.reflection.SimpleTypes;
import com.braintribe.model.generic.value.ValueDescriptor;

import dev.hiconic.template.model.core.OutputNode;
import dev.hiconic.template.model.core.vd.ExpressionBlock;
import dev.hiconic.template.model.core.vd.Bind;
import dev.hiconic.template.model.core.vd.Each;
import dev.hiconic.template.model.core.vd.EmitValue;
import dev.hiconic.template.model.core.Unit;
import dev.hiconic.template.model.core.output.Neutral;
import dev.hiconic.template.model.core.vd.MapValue;
import dev.hiconic.template.model.core.vd.TernaryConditional;
import dev.hiconic.template.model.core.vd.If;
import dev.hiconic.template.model.core.vd.WhileValue;
import dev.hiconic.template.model.core.vd.RepeatValue;
import dev.hiconic.template.model.core.vd.SwitchValue;
import dev.hiconic.template.model.core.vd.SwitchChoice;
import dev.hiconic.template.model.core.vd.SwitchChoiceKind;
import dev.hiconic.template.model.core.vd.LoopBreak;
import dev.hiconic.template.model.core.vd.LoopContinue;
import dev.hiconic.template.model.core.vd.Assign;
import dev.hiconic.template.model.core.vd.AppendValue;
import dev.hiconic.template.model.core.vd.InsertValue;
import dev.hiconic.template.model.core.vd.AddToSet;
import dev.hiconic.template.model.core.vd.PutValue;
import dev.hiconic.template.model.core.vd.RemoveValue;
import dev.hiconic.template.model.core.vd.RemoveAtValue;
import dev.hiconic.template.model.core.decl.FunctionDefinition;

import java.util.function.Function;
import com.braintribe.model.generic.annotation.meta.Alias;
import dev.hiconic.template.model.core.ExpressionFormDefinition;
import dev.hiconic.template.api.ExpressionFormBinding;
import dev.hiconic.template.api.ExpressionFormExpert;
import dev.hiconic.template.model.core.ExpressionBindingDefinition;

/** Model-backed language forms and their parse-time experts. */
public class StandardExpressionFormSemantics {
	private record Form(ExpressionFormDefinition definition, Function<String, Maybe<ParsedValueExpression>> expert) {}
	private final StandardTemplateApiResolver parser;
	private final Map<String, Form> forms = new LinkedHashMap<>();
	private final Deque<ExpressionFormDefinition> scopes = new ArrayDeque<>();
	private boolean rootScript;

	StandardExpressionFormSemantics(StandardTemplateApiResolver parser) {
		this.parser = parser;
		register(ExpressionBlock.T, true, true, false, false, null);
		registerFunctionForm("function");
		registerFunctionForm("operator");
		register(Bind.T, false, false, false, false, binding(0, 1, null, "value", "remainder"));
		ExpressionFormDefinition constant = ExpressionFormDefinition.T.create();
		constant.setName("const");
		constant.setDescriptorType(Bind.T.getTypeSignature());
		constant.setBinding(binding(0, 1, null, "value", "remainder"));
		forms.put("const", new Form(constant, null));
		register(Assign.T, false, false, false, false, null);
		register(EmitValue.T, false, false, false, false, null);
		register(Each.T, true, false, true, true, binding(1, 0, 2, "element", "body"));
		register(MapValue.T, true, false, true, true, binding(1, 0, 2, "element", "body"));
		register(WhileValue.T, true, false, true, true, null);
		register(RepeatValue.T, true, false, true, true, binding(3, null, 1, "integer", "body"));
		register(SwitchValue.T, false, false, false, false, null);
		register(TernaryConditional.T, false, false, false, false, null);
		register(If.T, false, false, false, false, null);
		register(LoopBreak.T, false, false, false, false, null);
		register(LoopContinue.T, false, false, false, false, null);
		register(AppendValue.T, false, false, false, false, null);
		register(InsertValue.T, false, false, false, false, null);
		register(AddToSet.T, false, false, false, false, null);
		register(PutValue.T, false, false, false, false, null);
		register(RemoveValue.T, false, false, false, false, null);
		register(RemoveAtValue.T, false, false, false, false, null);
	}

	private void registerFunctionForm(String name) {
		ExpressionFormDefinition definition = ExpressionFormDefinition.T.create();
		definition.setName(name);
		definition.setDescriptorType(FunctionDefinition.T.getTypeSignature());
		forms.put(name, new Form(definition, null));
	}

	private void register(EntityType<? extends ValueDescriptor> type,
			boolean opensScope, boolean allowsDeclarations, boolean allowsBreak, boolean allowsContinue,
			ExpressionBindingDefinition binding) {
		Alias alias = type.getJavaType().getAnnotation(Alias.class);
		if (alias == null) throw new IllegalStateException("Expression form has no alias: " + type.getTypeSignature());
		ExpressionFormDefinition definition = ExpressionFormDefinition.T.create();
		definition.setName(alias.value());
		definition.setDescriptorType(type.getTypeSignature());
		definition.setOpensScope(opensScope);
		definition.setAllowsDeclarations(allowsDeclarations);
		definition.setAllowsBreak(allowsBreak);
		definition.setAllowsContinue(allowsContinue);
		definition.setBinding(binding);
		if (forms.putIfAbsent(alias.value(), new Form(definition, null)) != null)
			throw new IllegalStateException("Duplicate expression form: " + alias.value());
	}

	private static ExpressionBindingDefinition binding(Integer name, Integer source, Integer body,
			String projection, String lifetime) {
		ExpressionBindingDefinition definition = ExpressionBindingDefinition.T.create();
		definition.setNameArgument(name);
		definition.setSourceArgument(source);
		definition.setBodyArgument(body);
		definition.setTypeProjection(projection);
		definition.setLifetime(lifetime);
		return definition;
	}

	public List<ExpressionFormDefinition> definitions() {
		return forms.values().stream().map(Form::definition).toList();
	}

	public static List<ExpressionFormDefinition> standardDefinitions() {
		return new StandardExpressionFormSemantics(null).definitions();
	}

	void register(ExpressionFormBinding binding) {
		ExpressionFormDefinition definition = binding.definition();
		ExpressionFormExpert.Context context = new ExpressionFormExpert.Context() {
			@Override
			public Maybe<ExpressionFormExpert.Result> parseValue(String source) {
				Maybe<ParsedValueExpression> value = parser.resolveValueExpression(source, false);
				return value.isSatisfied()
						? Maybe.complete(new ExpressionFormExpert.Result(value.get().value(), value.get().type()))
						: Maybe.empty(value.whyUnsatisfied());
			}

			@Override
			public void enterScope(ExpressionFormDefinition form) { StandardExpressionFormSemantics.this.enterScope(form); }

			@Override
			public void exitScope() { StandardExpressionFormSemantics.this.exitScope(); }
		};
		Function<String, Maybe<ParsedValueExpression>> expert = source -> {
			Maybe<ExpressionFormExpert.Result> result = binding.expert().parse(source, context);
			return result.isSatisfied()
					? Maybe.complete(new ParsedValueExpression(result.get().value(), result.get().type()))
					: Maybe.empty(result.whyUnsatisfied());
		};
		if (forms.putIfAbsent(definition.getName(), new Form(definition, expert)) != null)
			throw new IllegalArgumentException("Duplicate expression form: " + definition.getName());
	}

	Maybe<ParsedValueExpression> resolvePlateScriptCall(String name, String source) {
		Form form = forms.get(name);
		return form != null && form.expert() != null ? form.expert().apply(source) : null;
	}

	Maybe<ParsedValueExpression> resolveImplicitBlock(String source) {
		boolean previous = rootScript;
		rootScript = true;
		try {
			String body = PlateScriptSyntax.blockBody(source);
			return body == null ? Maybe.empty(ParseError.create("Expected a PlateScript block")) : resolvePlateScriptBlock(body);
		}
		finally { rootScript = previous; }
	}

	Maybe<ParsedValueExpression> resolvePlateScriptBlock(String body) {
		return resolveBlockExpressions(PlateScriptSyntax.statements(body));
	}

	Maybe<ParsedValueExpression> resolvePlateScriptBinding(PlateScriptSyntax.Binding binding) {
		return resolveBindParts(binding.keyword(), binding.name(), binding.typeName(), binding.value());
	}

	Maybe<ParsedValueExpression> resolvePlateScriptDeclaration(String source) {
		return parser.declareFunction(source, rootScript && scopes.size() == 1);
	}

	Maybe<ParsedValueExpression> resolvePlateScriptMap(String iterable, String variable, String body) {
		return resolveEachParts(iterable, false, variable, body, true);
	}

	Maybe<ParsedValueExpression> resolvePlateScriptControl(PlateScriptSyntax.Control control) {
		String argument = control.argument();
		String body = control.body();
		return switch (control.keyword()) {
			case "if" -> {
				int elseAt = PlateScriptSyntax.elsePosition(body);
				String yes = elseAt < 0 ? body : body.substring(0, elseAt).trim();
				String no = elseAt < 0 ? "{}" : body.substring(elseAt + 4).trim();
				yield resolveIfStatementParts(argument, PlateScriptSyntax.controlBody(yes),
						PlateScriptSyntax.controlBody(no));
			}
			case "while" -> resolveWhileParts(argument, PlateScriptSyntax.controlBody(body));
			case "repeat" -> {
				PlateScriptSyntax.RepeatArguments arguments = PlateScriptSyntax.repeatArguments(argument);
				yield arguments == null ? Maybe.empty(ParseError.create("repeat expects a count and optional index name"))
						: resolveRepeatParts(arguments.count(), PlateScriptSyntax.controlBody(body), arguments.indexName());
			}
			case "foreach" -> {
				PlateScriptSyntax.Iteration iteration = PlateScriptSyntax.iteration(argument);
				yield iteration == null ? Maybe.empty(ParseError.create("foreach requires const/let item of collection"))
						: iteration.valueName() == null
								? resolveEachParts(iteration.collection(), iteration.mutable(), iteration.name(),
										PlateScriptSyntax.controlBody(body), false)
								: resolveMapEachParts(iteration.collection(), iteration.mutable(), iteration.name(),
										iteration.valueName(), PlateScriptSyntax.controlBody(body));
			}
			case "switch" -> {
				List<PlateScriptSyntax.SwitchClause> clauses = PlateScriptSyntax.switchClauses(body);
				yield clauses == null ? null : resolveSwitchParts(argument, clauses);
			}
			default -> null;
		};
	}

	private void enterScope(String name) {
		enterScope(forms.get(name).definition());
	}

	private void enterScope(ExpressionFormDefinition definition) {
		if (!definition.getOpensScope()) throw new IllegalStateException(definition.getName() + " does not open a scope");
		parser.validationScope.enter();
		parser.enterFunctionScope();
		scopes.push(definition);
	}

	private void exitScope() {
		scopes.pop();
		parser.validationScope.exit();
		parser.exitFunctionScope();
	}

	private boolean allowsDeclarations() {
		return scopes.stream().anyMatch(ExpressionFormDefinition::getAllowsDeclarations);
	}

	private boolean allowsLoopControl(String name) {
		return scopes.stream().anyMatch(definition -> name.equals("break")
				? definition.getAllowsBreak() : definition.getAllowsContinue());
	}

	private Maybe<ParsedValueExpression> resolveBlockExpressions(List<String> forms) {
		ExpressionBlock block = ExpressionBlock.T.create();
		List<Object> expressions = new ArrayList<>(forms.size());
		enterScope("block");
		try {
			GenericModelType resultType = null;
			for (String form : forms) {
				Maybe<ParsedValueExpression> parsed = parser.resolveValueExpression(form, false);
				if (parsed.isUnsatisfied()) return parsed;
				expressions.add(parsed.get().value());
				resultType = parsed.get().type();
			}
			if (resultType == null) resultType = Unit.T;
			block.setExpressions(expressions);
			block.setTypeSignature(resultType.getTypeSignature());
			return Maybe.complete(new ParsedValueExpression(block, resultType));
		} finally {
			exitScope();
		}
	}

	Maybe<ParsedValueExpression> resolvePlateScriptEmit(String value) {
		if (value.isEmpty())
			return Maybe.empty(ParseError.create("emit expects one output expression"));
		Maybe<OutputNode> output = parser.outputParser.parse(value, parser.activeRange);
		if (output.isUnsatisfied()) return Maybe.empty(output.whyUnsatisfied());
		EmitValue emit = EmitValue.T.create();
		emit.setOutput(output.get());
		emit.setTypeSignature(Neutral.T.getTypeSignature());
		parser.descriptorTypes.put(emit, Neutral.T);
		return Maybe.complete(new ParsedValueExpression(emit, Neutral.T));
	}

	Maybe<ParsedValueExpression> resolvePlateScriptLoopControl(String name) {
		if (!allowsLoopControl(name))
			return Maybe.empty(ParseError.create(name + " requires an enclosing expression loop"));
		ValueDescriptor control = name.equals("break") ? LoopBreak.T.create() : LoopContinue.T.create();
		((dev.hiconic.template.model.core.vd.ControlFlowExpression) control)
				.setTypeSignature(EssentialTypes.TYPE_OBJECT.getTypeSignature());
		parser.descriptorTypes.put(control, EssentialTypes.TYPE_OBJECT);
		return Maybe.complete(new ParsedValueExpression(control, EssentialTypes.TYPE_OBJECT));
	}

	private Maybe<ParsedValueExpression> resolveBindParts(String keyword, String name, String typeName, String valueSource) {
		if (!allowsDeclarations())
			return Maybe.empty(ParseError.create(keyword + " is only valid inside an expression block"));
		if (!name.matches("[A-Za-z_][A-Za-z0-9_-]*"))
			return Maybe.empty(ParseError.create("Invalid let variable: " + name));
		GenericModelType declaredType = null;
		if (typeName != null) {
			try {
				declaredType = parser.resolveLiteralType(typeName);
			} catch (IllegalArgumentException e) {
				return Maybe.empty(ParseError.create(e.getMessage()));
			}
		}
		if (valueSource.isEmpty())
			return Maybe.empty(ParseError.create("Missing value for let variable " + name));
		Maybe<ParsedValueExpression> value = parser.resolveValueExpression(valueSource, false, declaredType);
		if (value.isUnsatisfied()) return value;
		GenericModelType type = declaredType == null ? value.get().type() : declaredType;
		if (type == null)
			return Maybe.empty(ParseError.create("Cannot infer type of let variable " + name));
		if (declaredType != null && value.get().type() != null && !declaredType.isAssignableFrom(value.get().type()))
			return Maybe.empty(ParseError.create("Value of " + name + " is not assignable to " + declaredType.getTypeSignature()));
		Bind bind = Bind.T.create();
		bind.setConstant(keyword.equals("const"));
		bind.setSymbol(parser.symbols.intern(name));
		bind.setTypeSignature(type.getTypeSignature());
		if (value.get().value() instanceof ValueDescriptor descriptor)
			Bind.value.property().setVdDirect(bind, descriptor);
		else
			bind.setValue(value.get().value());
		Maybe<GenericModelType> declared = bind.getConstant()
				? parser.validationScope.declare(name, type) : parser.validationScope.declareMutable(name, type);
		return declared.isSatisfied()
				? Maybe.complete(new ParsedValueExpression(bind, type))
				: Maybe.empty(declared.whyUnsatisfied());
	}

	private Maybe<ParsedValueExpression> resolveMapEachParts(String source, boolean mutable, String keyName,
			String valueName, String bodySource) {
		Maybe<ParsedValueExpression> iterable = parser.resolveValueExpression(source, false);
		if (iterable.isUnsatisfied()) return iterable;
		if (!(iterable.get().type() instanceof MapType mapType))
			return Maybe.empty(ParseError.create("Two foreach bindings require a statically typed map"));
		enterScope("foreach");
		Maybe<ParsedValueExpression> body;
		try {
			Maybe<GenericModelType> key = mutable
					? parser.validationScope.declareMutable(keyName, mapType.getKeyType())
					: parser.validationScope.declare(keyName, mapType.getKeyType());
			if (key.isUnsatisfied()) return Maybe.empty(key.whyUnsatisfied());
			Maybe<GenericModelType> value = mutable
					? parser.validationScope.declareMutable(valueName, mapType.getValueType())
					: parser.validationScope.declare(valueName, mapType.getValueType());
			if (value.isUnsatisfied()) return Maybe.empty(value.whyUnsatisfied());
			body = parser.resolveValueExpression(bodySource, false);
		} finally {
			exitScope();
		}
		if (body.isUnsatisfied()) return body;
		Each each = Each.T.create();
		each.setMutable(mutable);
		each.setVariable(parser.symbols.intern(keyName));
		each.setValueVariable(parser.symbols.intern(valueName));
		each.setTypeSignature(Unit.T.getTypeSignature());
		if (iterable.get().value() instanceof ValueDescriptor descriptor)
			Each.iterable.property().setVdDirect(each, descriptor);
		else each.setIterable(iterable.get().value());
		if (body.get().value() instanceof ValueDescriptor descriptor)
			Each.body.property().setVdDirect(each, descriptor);
		else each.setBody(body.get().value());
		parser.descriptorTypes.put(each, Unit.T);
		return Maybe.complete(new ParsedValueExpression(each, Unit.T));
	}

	private Maybe<ParsedValueExpression> resolveEachParts(String iterableSource, boolean mutable, String name,
			String bodySource, boolean collect) {
		Maybe<ParsedValueExpression> iterable = parser.resolveValueExpression(iterableSource, false);
		if (iterable.isUnsatisfied()) return iterable;
		if (!(iterable.get().type() instanceof CollectionType collection) || collection instanceof MapType)
			return Maybe.empty(ParseError.create((collect ? "map" : "foreach") + " needs a statically typed list or set"));
		if (!name.matches("[A-Za-z_][A-Za-z0-9_-]*"))
			return Maybe.empty(ParseError.create("Invalid foreach variable: " + name));
		enterScope(collect ? "map" : "foreach");
		Maybe<ParsedValueExpression> value;
		try {
			Maybe<GenericModelType> declared = mutable
					? parser.validationScope.declareMutable(name, collection.getCollectionElementType())
					: parser.validationScope.declare(name, collection.getCollectionElementType());
			if (declared.isUnsatisfied()) return Maybe.empty(declared.whyUnsatisfied());
			value = parser.resolveValueExpression(bodySource, false);
		} finally {
			exitScope();
		}
		if (value.isUnsatisfied()) return value;
		GenericModelType resultType = value.get().type();
		if (resultType == null)
			return Maybe.empty(ParseError.create("Cannot determine foreach body type"));
		GenericModelType outputType = collect ? GMF.getTypeReflection().getListType(resultType) : Unit.T;
		if (collect) {
			MapValue map = MapValue.T.create();
			map.setMutable(mutable);
			map.setVariable(parser.symbols.intern(name));
			map.setTypeSignature(outputType.getTypeSignature());
			if (iterable.get().value() instanceof ValueDescriptor descriptor)
				MapValue.iterable.property().setVdDirect(map, descriptor);
			else map.setIterable(iterable.get().value());
			if (value.get().value() instanceof ValueDescriptor descriptor)
				MapValue.body.property().setVdDirect(map, descriptor);
			else map.setBody(value.get().value());
			return Maybe.complete(new ParsedValueExpression(map, outputType));
		}
		Each each = Each.T.create();
		each.setMutable(mutable);
		each.setVariable(parser.symbols.intern(name));
		each.setTypeSignature(outputType.getTypeSignature());
		if (iterable.get().value() instanceof ValueDescriptor descriptor)
			Each.iterable.property().setVdDirect(each, descriptor);
		else each.setIterable(iterable.get().value());
		if (value.get().value() instanceof ValueDescriptor descriptor)
			Each.body.property().setVdDirect(each, descriptor);
		else each.setBody(value.get().value());
		return Maybe.complete(new ParsedValueExpression(each, outputType));
	}

	Maybe<ParsedValueExpression> resolveConditional(String conditionSource, String thenSource, String elseSource) {
		Maybe<ParsedValueExpression> condition = parser.resolveValueExpression(conditionSource, false, SimpleTypes.TYPE_BOOLEAN);
		if (condition.isUnsatisfied()) return condition;
		if (condition.get().type() == null || !SimpleTypes.TYPE_BOOLEAN.isAssignableFrom(condition.get().type()))
			return Maybe.empty(ParseError.create("if condition must be boolean"));
		Maybe<ParsedValueExpression> yes = parser.resolveValueExpression(thenSource, false);
		if (yes.isUnsatisfied()) return yes;
		Maybe<ParsedValueExpression> no = parser.resolveValueExpression(elseSource, false);
		if (no.isUnsatisfied()) return no;
		GenericModelType yesType = yes.get().type();
		GenericModelType noType = no.get().type();
		if (yesType == null || noType == null)
			return Maybe.empty(ParseError.create("Both if branches need statically known types"));
		GenericModelType type = isLoopControl(yes.get().value()) ? noType
				: isLoopControl(no.get().value()) ? yesType
				: yesType.isAssignableFrom(noType) ? yesType
				: noType.isAssignableFrom(yesType) ? noType : null;
		if (type == null)
			return Maybe.empty(ParseError.create("Incompatible if branch types: " + yesType.getTypeSignature()
					+ " and " + noType.getTypeSignature()));
		TernaryConditional conditional = TernaryConditional.T.create();
		if (condition.get().value() instanceof ValueDescriptor descriptor)
			TernaryConditional.condition.property().setVdDirect(conditional, descriptor);
		else conditional.setCondition((Boolean) condition.get().value());
		if (yes.get().value() instanceof ValueDescriptor descriptor)
			TernaryConditional.thenValue.property().setVdDirect(conditional, descriptor);
		else conditional.setThenValue(yes.get().value());
		if (no.get().value() instanceof ValueDescriptor descriptor)
			TernaryConditional.elseValue.property().setVdDirect(conditional, descriptor);
		else conditional.setElseValue(no.get().value());
		conditional.setTypeSignature(type.getTypeSignature());
		parser.descriptorTypes.put(conditional, type);
		return Maybe.complete(new ParsedValueExpression(conditional, type));
	}

	private Maybe<ParsedValueExpression> resolveIfStatementParts(String conditionSource, String thenSource, String elseSource) {
		Maybe<ParsedValueExpression> condition = parser.resolveValueExpression(conditionSource, false, SimpleTypes.TYPE_BOOLEAN);
		if (condition.isUnsatisfied()) return condition;
		if (condition.get().type() == null || !SimpleTypes.TYPE_BOOLEAN.isAssignableFrom(condition.get().type()))
			return Maybe.empty(ParseError.create("if statement condition must be boolean"));
		Maybe<ParsedValueExpression> yes = parser.resolveValueExpression(thenSource, false);
		if (yes.isUnsatisfied()) return yes;
		Maybe<ParsedValueExpression> no = parser.resolveValueExpression(elseSource, false);
		if (no.isUnsatisfied()) return no;
		If statement = If.T.create();
		if (condition.get().value() instanceof ValueDescriptor descriptor)
			If.condition.property().setVdDirect(statement, descriptor);
		else statement.setCondition((Boolean) condition.get().value());
		If.thenBody.property().setVdDirect(statement, (ValueDescriptor) yes.get().value());
		If.elseBody.property().setVdDirect(statement, (ValueDescriptor) no.get().value());
		statement.setTypeSignature(Unit.T.getTypeSignature());
		parser.descriptorTypes.put(statement, Unit.T);
		return Maybe.complete(new ParsedValueExpression(statement, Unit.T));
	}

	private Maybe<ParsedValueExpression> resolveWhileParts(String conditionSource, String bodySource) {
		Maybe<ParsedValueExpression> condition = parser.resolveValueExpression(conditionSource, false, SimpleTypes.TYPE_BOOLEAN);
		if (condition.isUnsatisfied()) return condition;
		if (condition.get().type() == null || !SimpleTypes.TYPE_BOOLEAN.isAssignableFrom(condition.get().type()))
			return Maybe.empty(ParseError.create("while condition must be boolean"));
		Maybe<ParsedValueExpression> body;
		enterScope("while");
		try {
			body = parser.resolveValueExpression(bodySource, false);
		} finally {
			exitScope();
		}
		if (body.isUnsatisfied()) return body;
		if (body.get().type() == null)
			return Maybe.empty(ParseError.create("Cannot determine while body type"));
		GenericModelType resultType = Unit.T;
		WhileValue loop = WhileValue.T.create();
		loop.setTypeSignature(resultType.getTypeSignature());
		if (condition.get().value() instanceof ValueDescriptor descriptor)
			WhileValue.condition.property().setVdDirect(loop, descriptor);
		else loop.setCondition(condition.get().value());
		if (body.get().value() instanceof ValueDescriptor descriptor)
			WhileValue.body.property().setVdDirect(loop, descriptor);
		else loop.setBody(body.get().value());
		parser.descriptorTypes.put(loop, resultType);
		return Maybe.complete(new ParsedValueExpression(loop, resultType));
	}

	private Maybe<ParsedValueExpression> resolveRepeatParts(String countSource, String bodySource, String name) {
		Maybe<ParsedValueExpression> count = parser.resolveValueExpression(countSource, false, SimpleTypes.TYPE_INTEGER);
		if (count.isUnsatisfied()) return count;
		if (count.get().type() == null || !SimpleTypes.TYPE_INTEGER.isAssignableFrom(count.get().type()))
			return Maybe.empty(ParseError.create("repeat count must be an integer"));
		if (name != null && !name.matches("[A-Za-z_][A-Za-z0-9_-]*"))
			return Maybe.empty(ParseError.create("Invalid repeat index variable: " + name));
		Maybe<ParsedValueExpression> body;
		enterScope("repeat");
		try {
			if (name != null) {
				Maybe<GenericModelType> declared = parser.validationScope.declare(name, SimpleTypes.TYPE_INTEGER);
				if (declared.isUnsatisfied()) return Maybe.empty(declared.whyUnsatisfied());
			}
			body = parser.resolveValueExpression(bodySource, false);
		} finally {
			exitScope();
		}
		if (body.isUnsatisfied()) return body;
		GenericModelType resultType = Unit.T;
		if (resultType == null)
			return Maybe.empty(ParseError.create("Cannot determine repeat body type"));
		RepeatValue loop = RepeatValue.T.create();
		if (name != null) loop.setIndexVariable(parser.symbols.intern(name));
		loop.setTypeSignature(resultType.getTypeSignature());
		if (count.get().value() instanceof ValueDescriptor descriptor)
			RepeatValue.count.property().setVdDirect(loop, descriptor);
		else loop.setCount(count.get().value());
		if (body.get().value() instanceof ValueDescriptor descriptor)
			RepeatValue.body.property().setVdDirect(loop, descriptor);
		else loop.setBody(body.get().value());
		parser.descriptorTypes.put(loop, resultType);
		return Maybe.complete(new ParsedValueExpression(loop, resultType));
	}

	private Maybe<ParsedValueExpression> resolveSwitchParts(String selectorSource,
			List<PlateScriptSyntax.SwitchClause> branches) {
		if (branches.isEmpty()) return Maybe.empty(ParseError.create("switch expects at least one branch"));
		Maybe<ParsedValueExpression> selector = parser.resolveValueExpression(selectorSource, false);
		if (selector.isUnsatisfied()) return selector;
		if (selector.get().type() == null)
			return Maybe.empty(ParseError.create("Cannot determine switch selector type"));
		SwitchValue result = SwitchValue.T.create();
		if (selector.get().value() instanceof ValueDescriptor descriptor)
			SwitchValue.selector.property().setVdDirect(result, descriptor);
		else result.setSelector(selector.get().value());
		List<SwitchChoice> choices = new ArrayList<>();
		boolean defaultSeen = false;
		for (PlateScriptSyntax.SwitchClause clause : branches) {
			String name = clause.name();
			SwitchChoiceKind kind = switch (name) {
				case "case" -> SwitchChoiceKind.CASE;
				case "when" -> SwitchChoiceKind.WHEN;
				case "default" -> SwitchChoiceKind.DEFAULT;
				default -> null;
			};
			if (kind == null || (kind != SwitchChoiceKind.DEFAULT && clause.match() == null))
				return Maybe.empty(ParseError.create("Invalid switch branch: " + clause));
			if (kind == SwitchChoiceKind.DEFAULT && defaultSeen)
				return Maybe.empty(ParseError.create("switch has more than one default branch"));
			if (kind == SwitchChoiceKind.DEFAULT) defaultSeen = true;
			SwitchChoice choice = SwitchChoice.T.create();
			choice.setKind(kind);
			if (kind != SwitchChoiceKind.DEFAULT) {
				GenericModelType expected = kind == SwitchChoiceKind.WHEN
						? SimpleTypes.TYPE_BOOLEAN : selector.get().type();
				Maybe<ParsedValueExpression> match = parser.resolveValueExpression(clause.match(), false, expected);
				if (match.isUnsatisfied()) return match;
				if (match.get().type() == null || !expected.isAssignableFrom(match.get().type()))
					return Maybe.empty(ParseError.create(name + " condition has an incompatible type"));
				if (match.get().value() instanceof ValueDescriptor descriptor)
					SwitchChoice.match.property().setVdDirect(choice, descriptor);
				else choice.setMatch(match.get().value());
			}
			Maybe<ParsedValueExpression> branch = parser.resolveValueExpression(clause.body(), false);
			if (branch.isUnsatisfied()) return branch;
			if (branch.get().type() == null)
				return Maybe.empty(ParseError.create("Cannot determine switch branch type"));
			if (branch.get().value() instanceof ValueDescriptor descriptor)
				SwitchChoice.result.property().setVdDirect(choice, descriptor);
			else choice.setResult(branch.get().value());
			choices.add(choice);
		}
		result.setChoices(choices);
		result.setTypeSignature(Unit.T.getTypeSignature());
		parser.descriptorTypes.put(result, Unit.T);
		return Maybe.complete(new ParsedValueExpression(result, Unit.T));
	}

	private static boolean isLoopControl(Object value) {
		if (value instanceof LoopBreak || value instanceof LoopContinue) return true;
		if (value instanceof ExpressionBlock block)
			return block.getExpressions() != null && !block.getExpressions().isEmpty()
					&& isLoopControl(block.getExpressions().getLast());
		if (value instanceof TernaryConditional conditional)
			return isLoopControl(argument(conditional, TernaryConditional.thenValue.property()))
					&& isLoopControl(argument(conditional, TernaryConditional.elseValue.property()));
		if (value instanceof SwitchValue expression)
			return expression.getChoices() != null && !expression.getChoices().isEmpty()
					&& expression.getChoices().stream().allMatch(
							choice -> isLoopControl(argument(choice, SwitchChoice.result.property())));
		return false;
	}

	private static Object argument(GenericEntity entity, Property property) {
		ValueDescriptor descriptor = property.getVdDirect(entity);
		return descriptor == null ? property.getDirect(entity) : descriptor;
	}

}

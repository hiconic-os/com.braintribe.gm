package dev.hiconic.template.impl.parser;

import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

import com.braintribe.gm.model.reason.Maybe;
import com.braintribe.gm.model.reason.Reason;
import com.braintribe.gm.model.reason.essential.InvalidArgument;
import com.braintribe.gm.model.reason.essential.ParseError;
import com.braintribe.model.generic.GenericEntity;
import com.braintribe.model.generic.GMF;
import com.braintribe.model.generic.collection.PlainList;
import com.braintribe.model.generic.collection.PlainMap;
import com.braintribe.model.generic.collection.PlainSet;
import com.braintribe.model.generic.reflection.CollectionType;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EssentialTypes;
import com.braintribe.model.generic.reflection.GenericModelType;
import com.braintribe.model.generic.reflection.MapType;
import com.braintribe.model.generic.reflection.ListType;
import com.braintribe.model.generic.reflection.Property;
import com.braintribe.model.generic.reflection.SimpleTypes;
import com.braintribe.model.generic.reflection.VdHolder;
import com.braintribe.model.generic.value.ValueDescriptor;
import com.braintribe.model.generic.value.Variable;
import com.braintribe.model.processing.meta.cmd.CmdResolver;
import com.braintribe.model.processing.meta.cmd.builders.PropertyMdResolver;

import dev.hiconic.template.api.TemplateExpertRegistry;
import dev.hiconic.template.api.Template;
import dev.hiconic.template.api.TemplateParserResolver;
import dev.hiconic.template.api.ValidationContext;
import dev.hiconic.template.api.VdEvaluator;
import dev.hiconic.template.impl.ConfigurableTemplateExpertRegistry;
import dev.hiconic.template.impl.node.DeclareInstructionEvaluator;
import dev.hiconic.template.model.core.OutputNode;
import dev.hiconic.template.model.core.Symbol;
import dev.hiconic.template.model.core.SourceText;
import dev.hiconic.template.model.core.TypeReference;
import dev.hiconic.template.model.core.vd.TemplateVariable;
import dev.hiconic.template.model.core.vd.TemplatePropertyPath;
import dev.hiconic.template.model.core.vd.ExpressionBlock;
import dev.hiconic.template.model.core.vd.Bind;
import dev.hiconic.template.model.core.vd.Each;
import dev.hiconic.template.model.core.vd.EmitValue;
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
import dev.hiconic.template.model.core.vd.CollectionEdit;
import dev.hiconic.template.model.core.vd.AppendValue;
import dev.hiconic.template.model.core.vd.InsertValue;
import dev.hiconic.template.model.core.vd.AddToSet;
import dev.hiconic.template.model.core.vd.PutValue;
import dev.hiconic.template.model.core.vd.RemoveValue;
import dev.hiconic.template.model.core.vd.RemoveAtValue;
import dev.hiconic.template.model.core.instr.EvaluateExpression;
import dev.hiconic.template.model.core.path.PathAccess;
import dev.hiconic.template.model.core.path.PropertyAccess;
import dev.hiconic.template.model.core.path.PropertyReference;
import dev.hiconic.template.model.core.path.ListIndexAccess;
import dev.hiconic.template.model.core.path.MapKeyAccess;
import dev.hiconic.template.model.core.TemplateNode;
import dev.hiconic.template.model.core.decl.DeclareInstruction;
import dev.hiconic.template.model.core.decl.FunctionDefinition;
import dev.hiconic.template.model.core.decl.RuntimePropertySpecification;
import dev.hiconic.template.model.core.decl.RuntimeTypeSpecification;
import dev.hiconic.template.model.core.decl.VariableDefinition;
import dev.hiconic.template.model.core.decl.Var;
import dev.hiconic.template.model.core.instr.ForEach;
import dev.hiconic.template.model.core.instr.ForEachEntry;
import dev.hiconic.template.model.core.instr.InstructionNode;
import dev.hiconic.template.model.core.instr.BlockNode;
import dev.hiconic.template.model.core.instr.BreakableNode;
import dev.hiconic.template.model.core.instr.ContinuableNode;
import dev.hiconic.template.model.core.instr.VariableDefiningNode;
import dev.hiconic.template.model.core.instr.DirectiveNode;
import dev.hiconic.template.model.core.instr.Switch;
import dev.hiconic.template.model.core.instr.Set;
import dev.hiconic.template.model.core.instr.Append;
import dev.hiconic.template.model.core.instr.Insert;
import dev.hiconic.template.model.core.instr.Add;
import dev.hiconic.template.model.core.instr.Put;
import dev.hiconic.template.model.core.instr.Remove;
import dev.hiconic.template.model.core.instr.RemoveAt;
import dev.hiconic.template.model.core.instr.Break;
import dev.hiconic.template.model.core.instr.BlockClause;
import dev.hiconic.template.model.core.instr.Case;
import dev.hiconic.template.model.core.instr.Continue;
import dev.hiconic.template.model.core.instr.Default;
import dev.hiconic.template.model.core.instr.While;
import dev.hiconic.template.model.core.instr.Repeat;
import dev.hiconic.template.model.core.instr.RenderTemplate;
import dev.hiconic.template.model.core.instr.When;
import dev.hiconic.template.model.core.instr.AssignmentTarget;
import dev.hiconic.template.model.core.instr.PropertyAssignmentTarget;
import dev.hiconic.template.model.core.instr.VariableAssignmentTarget;
import dev.hiconic.template.model.core.instr.InvokeInstruction;
import dev.hiconic.template.model.core.instr.WhitespacePolicy;
import dev.hiconic.template.model.parse.TextRange;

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
		register(ExpressionBlock.T, this::resolveExpressionBlock, true, true, false, false, null);
		registerFunctionForm("function");
		registerFunctionForm("operator");
		register(Bind.T, this::resolveBind, false, false, false, false, binding(0, 1, null, "value", "remainder"));
		ExpressionFormDefinition constant = ExpressionFormDefinition.T.create();
		constant.setName("const");
		constant.setDescriptorType(Bind.T.getTypeSignature());
		constant.setBinding(binding(0, 1, null, "value", "remainder"));
		forms.put("const", new Form(constant, this::resolveBind));
		register(Assign.T, this::resolveAssign, false, false, false, false, null);
		register(EmitValue.T, this::resolveEmit, false, false, false, false, null);
		register(Each.T, source -> resolveEach(source, false), true, false, true, true, binding(1, 0, 2, "element", "body"));
		register(MapValue.T, source -> resolveEach(source, true), true, false, true, true, binding(1, 0, 2, "element", "body"));
		register(WhileValue.T, this::resolveWhileValue, true, false, true, true, null);
		register(RepeatValue.T, this::resolveRepeatValue, true, false, true, true, binding(3, null, 1, "integer", "body"));
		register(SwitchValue.T, this::resolveSwitchValue, false, false, false, false, null);
		register(TernaryConditional.T, this::resolveTernaryConditional, false, false, false, false, null);
		register(If.T, this::resolveIfStatement, false, false, false, false, null);
		register(LoopBreak.T, source -> resolveLoopControl(source, "break"), false, false, false, false, null);
		register(LoopContinue.T, source -> resolveLoopControl(source, "continue"), false, false, false, false, null);
		register(AppendValue.T, this::resolveCollectionEdit, false, false, false, false, null);
		register(InsertValue.T, this::resolveCollectionEdit, false, false, false, false, null);
		register(AddToSet.T, this::resolveCollectionEdit, false, false, false, false, null);
		register(PutValue.T, this::resolveCollectionEdit, false, false, false, false, null);
		register(RemoveValue.T, this::resolveCollectionEdit, false, false, false, false, null);
		register(RemoveAtValue.T, this::resolveCollectionEdit, false, false, false, false, null);
	}

	private void registerFunctionForm(String name) {
		ExpressionFormDefinition definition = ExpressionFormDefinition.T.create();
		definition.setName(name);
		definition.setDescriptorType(FunctionDefinition.T.getTypeSignature());
		forms.put(name, new Form(definition, source -> parser.declareFunction(source,
				rootScript && scopes.size() == 1)));
	}

	private void register(EntityType<? extends ValueDescriptor> type,
			Function<String, Maybe<ParsedValueExpression>> expert, boolean opensScope,
			boolean allowsDeclarations, boolean allowsBreak, boolean allowsContinue,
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
		if (forms.putIfAbsent(alias.value(), new Form(definition, expert)) != null)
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

	Maybe<ParsedValueExpression> resolve(String name, String source) {
		Form form = forms.get(name);
		return form == null ? null : form.expert().apply(source);
	}

	Maybe<ParsedValueExpression> resolveImplicitBlock(String source) {
		String normalized = source.startsWith("{") ? ModernExpressionSyntax.lower(source) : source;
		boolean previous = rootScript;
		rootScript = true;
		try { return forms.get("block").expert().apply(normalized); }
		finally { rootScript = previous; }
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

	private Maybe<ParsedValueExpression> resolveExpressionBlock(String source) {
		if (!source.endsWith(")"))
			return Maybe.empty(ParseError.create("Unterminated expression block"));
		int offset = source.startsWith("((") ? 1 : 6;
		String body = source.substring(offset, source.length() - 1).trim();
		List<StandardTemplateApiResolver.Token> forms = StandardTemplateApiResolver.tokenizeLocated(body);
		if (forms.isEmpty())
			return Maybe.empty(ParseError.create("Expression block must contain at least one expression"));
		ExpressionBlock block = ExpressionBlock.T.create();
		List<Object> expressions = new ArrayList<>(forms.size());
		enterScope("block");
		try {
			GenericModelType resultType = null;
			for (StandardTemplateApiResolver.Token form : forms) {
				Maybe<ParsedValueExpression> parsed = parser.resolveValueExpression(form.text(), false);
				if (parsed.isUnsatisfied()) return parsed;
				expressions.add(parsed.get().value());
				resultType = parsed.get().type();
			}
			if (resultType == null)
				return Maybe.empty(ParseError.create("Cannot determine expression block result type"));
			block.setExpressions(expressions);
			block.setTypeSignature(resultType.getTypeSignature());
			return Maybe.complete(new ParsedValueExpression(block, resultType));
		} finally {
			exitScope();
		}
	}

	private Maybe<ParsedValueExpression> resolveEmit(String source) {
		if (!source.endsWith(")"))
			return Maybe.empty(ParseError.create("Unterminated emit expression"));
		String value = source.substring(1 + "emit".length(), source.length() - 1).trim();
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

	private Maybe<ParsedValueExpression> resolveLoopControl(String source, String name) {
		if (!source.equals("(" + name + ")"))
			return Maybe.empty(ParseError.create(name + " accepts no arguments"));
		if (!allowsLoopControl(name))
			return Maybe.empty(ParseError.create(name + " requires an enclosing expression loop"));
		ValueDescriptor control = name.equals("break") ? LoopBreak.T.create() : LoopContinue.T.create();
		((dev.hiconic.template.model.core.vd.ControlFlowExpression) control)
				.setTypeSignature(EssentialTypes.TYPE_OBJECT.getTypeSignature());
		parser.descriptorTypes.put(control, EssentialTypes.TYPE_OBJECT);
		return Maybe.complete(new ParsedValueExpression(control, EssentialTypes.TYPE_OBJECT));
	}

	private Maybe<ParsedValueExpression> resolveBind(String source) {
		String keyword = source.startsWith("(const ") ? "const" : "let";
		if (!allowsDeclarations())
			return Maybe.empty(ParseError.create(keyword + " is only valid inside an expression block"));
		if (!source.endsWith(")"))
			return Maybe.empty(ParseError.create("Unterminated " + keyword + " expression"));
		String body = source.substring(1 + keyword.length(), source.length() - 1).trim();
		String name = StandardTemplateApiResolver.firstToken(body);
		if (!name.matches("[A-Za-z_][A-Za-z0-9_-]*"))
			return Maybe.empty(ParseError.create("Invalid let variable: " + name));
		String valueSource = body.substring(name.length()).trim();
		GenericModelType declaredType = null;
		if (valueSource.startsWith(":")) {
			String typeName = StandardTemplateApiResolver.firstToken(valueSource.substring(1).trim());
			try {
				declaredType = parser.resolveLiteralType(typeName);
			} catch (IllegalArgumentException e) {
				return Maybe.empty(ParseError.create(e.getMessage()));
			}
			valueSource = valueSource.substring(1).trim().substring(typeName.length()).trim();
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

	private Maybe<ParsedValueExpression> resolveEach(String source, boolean collect) {
		if (!source.endsWith(")"))
			return Maybe.empty(ParseError.create("Unterminated " + (collect ? "map" : "for-each") + " expression"));
		String body = source.substring(1 + (collect ? "map" : "for-each").length(), source.length() - 1).trim();
		List<StandardTemplateApiResolver.Token> forms = StandardTemplateApiResolver.tokenizeLocated(body);
		if (forms.size() != 3 && forms.size() != 4)
			return Maybe.empty(ParseError.create((collect ? "map" : "for-each") + " expects an iterable, a variable, and one body expression"));
		boolean mutable = forms.size() == 4 && forms.get(1).text().equals("let");
		if (forms.size() == 4 && !mutable && !forms.get(1).text().equals("const"))
			return Maybe.empty(ParseError.create("Expected let or const before the loop variable"));
		Maybe<ParsedValueExpression> iterable = parser.resolveValueExpression(forms.get(0).text(), false);
		if (iterable.isUnsatisfied()) return iterable;
		if (!(iterable.get().type() instanceof CollectionType collection) || collection instanceof MapType)
			return Maybe.empty(ParseError.create((collect ? "map" : "for-each") + " needs a statically typed list or set"));
		int variableIndex = forms.size() == 4 ? 2 : 1;
		String name = forms.get(variableIndex).text();
		if (!name.matches("[A-Za-z_][A-Za-z0-9_-]*"))
			return Maybe.empty(ParseError.create("Invalid for-each variable: " + name));
		enterScope(collect ? "map" : "for-each");
		Maybe<ParsedValueExpression> value;
		try {
			Maybe<GenericModelType> declared = mutable
					? parser.validationScope.declareMutable(name, collection.getCollectionElementType())
					: parser.validationScope.declare(name, collection.getCollectionElementType());
			if (declared.isUnsatisfied()) return Maybe.empty(declared.whyUnsatisfied());
			value = parser.resolveValueExpression(forms.get(variableIndex + 1).text(), false);
		} finally {
			exitScope();
		}
		if (value.isUnsatisfied()) return value;
		GenericModelType resultType = value.get().type();
		if (resultType == null)
			return Maybe.empty(ParseError.create("Cannot determine for-each body type"));
		GenericModelType outputType = collect ? GMF.getTypeReflection().getListType(resultType) : resultType;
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

	private Maybe<ParsedValueExpression> resolveTernaryConditional(String source) {
		if (!source.endsWith(")"))
			return Maybe.empty(ParseError.create("Unterminated if expression"));
		String body = source.substring(1 + "if".length(), source.length() - 1).trim();
		List<StandardTemplateApiResolver.Token> forms = StandardTemplateApiResolver.tokenizeLocated(body);
		if (forms.size() != 3)
			return Maybe.empty(ParseError.create("if expects a condition and two branches"));
		Maybe<ParsedValueExpression> condition = parser.resolveValueExpression(forms.get(0).text(), false, SimpleTypes.TYPE_BOOLEAN);
		if (condition.isUnsatisfied()) return condition;
		if (condition.get().type() == null || !SimpleTypes.TYPE_BOOLEAN.isAssignableFrom(condition.get().type()))
			return Maybe.empty(ParseError.create("if condition must be boolean"));
		Maybe<ParsedValueExpression> yes = parser.resolveValueExpression(forms.get(1).text(), false);
		if (yes.isUnsatisfied()) return yes;
		Maybe<ParsedValueExpression> no = parser.resolveValueExpression(forms.get(2).text(), false);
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

	private Maybe<ParsedValueExpression> resolveIfStatement(String source) {
		if (!source.endsWith(")"))
			return Maybe.empty(ParseError.create("Unterminated if statement"));
		String body = source.substring(1 + "if-statement".length(), source.length() - 1).trim();
		List<StandardTemplateApiResolver.Token> forms = StandardTemplateApiResolver.tokenizeLocated(body);
		if (forms.size() != 3)
			return Maybe.empty(ParseError.create("if statement expects a condition and two blocks"));
		Maybe<ParsedValueExpression> condition = parser.resolveValueExpression(forms.get(0).text(), false, SimpleTypes.TYPE_BOOLEAN);
		if (condition.isUnsatisfied()) return condition;
		if (condition.get().type() == null || !SimpleTypes.TYPE_BOOLEAN.isAssignableFrom(condition.get().type()))
			return Maybe.empty(ParseError.create("if statement condition must be boolean"));
		Maybe<ParsedValueExpression> yes = parser.resolveValueExpression(forms.get(1).text(), false);
		if (yes.isUnsatisfied()) return yes;
		Maybe<ParsedValueExpression> no = parser.resolveValueExpression(forms.get(2).text(), false);
		if (no.isUnsatisfied()) return no;
		if (yes.get().type() != Neutral.T || no.get().type() != Neutral.T)
			return Maybe.empty(ParseError.create("if statement branches must be neutral blocks"));
		If statement = If.T.create();
		if (condition.get().value() instanceof ValueDescriptor descriptor)
			If.condition.property().setVdDirect(statement, descriptor);
		else statement.setCondition((Boolean) condition.get().value());
		If.thenBody.property().setVdDirect(statement, (ValueDescriptor) yes.get().value());
		If.elseBody.property().setVdDirect(statement, (ValueDescriptor) no.get().value());
		statement.setTypeSignature(Neutral.T.getTypeSignature());
		parser.descriptorTypes.put(statement, Neutral.T);
		return Maybe.complete(new ParsedValueExpression(statement, Neutral.T));
	}

	private Maybe<ParsedValueExpression> resolveWhileValue(String source) {
		if (!source.endsWith(")"))
			return Maybe.empty(ParseError.create("Unterminated while expression"));
		List<StandardTemplateApiResolver.Token> forms = StandardTemplateApiResolver.tokenizeLocated(source.substring(1 + "while".length(), source.length() - 1).trim());
		if (forms.size() != 2)
			return Maybe.empty(ParseError.create("while expects a condition and one body expression"));
		Maybe<ParsedValueExpression> condition = parser.resolveValueExpression(forms.get(0).text(), false, SimpleTypes.TYPE_BOOLEAN);
		if (condition.isUnsatisfied()) return condition;
		if (condition.get().type() == null || !SimpleTypes.TYPE_BOOLEAN.isAssignableFrom(condition.get().type()))
			return Maybe.empty(ParseError.create("while condition must be boolean"));
		Maybe<ParsedValueExpression> body;
		enterScope("while");
		try {
			body = parser.resolveValueExpression(forms.get(1).text(), false);
		} finally {
			exitScope();
		}
		if (body.isUnsatisfied()) return body;
		if (body.get().type() == null)
			return Maybe.empty(ParseError.create("Cannot determine while body type"));
		GenericModelType resultType = body.get().type();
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

	private Maybe<ParsedValueExpression> resolveRepeatValue(String source) {
		if (!source.endsWith(")"))
			return Maybe.empty(ParseError.create("Unterminated repeat expression"));
		List<StandardTemplateApiResolver.Token> forms = StandardTemplateApiResolver.tokenizeLocated(source.substring(1 + "repeat".length(), source.length() - 1).trim());
		if (forms.size() != 2 && forms.size() != 4)
			return Maybe.empty(ParseError.create("repeat expects a count, a body expression, and optional index: name"));
		Maybe<ParsedValueExpression> count = parser.resolveValueExpression(forms.get(0).text(), false, SimpleTypes.TYPE_INTEGER);
		if (count.isUnsatisfied()) return count;
		if (count.get().type() == null || !SimpleTypes.TYPE_INTEGER.isAssignableFrom(count.get().type()))
			return Maybe.empty(ParseError.create("repeat count must be an integer"));
		if (forms.size() == 4 && !forms.get(2).text().equals("index:"))
			return Maybe.empty(ParseError.create("repeat optional variable must use index: name"));
		String name = forms.size() == 4 ? forms.get(3).text() : null;
		if (name != null && !name.matches("[A-Za-z_][A-Za-z0-9_-]*"))
			return Maybe.empty(ParseError.create("Invalid repeat index variable: " + name));
		Maybe<ParsedValueExpression> body;
		enterScope("repeat");
		try {
			if (name != null) {
				Maybe<GenericModelType> declared = parser.validationScope.declare(name, SimpleTypes.TYPE_INTEGER);
				if (declared.isUnsatisfied()) return Maybe.empty(declared.whyUnsatisfied());
			}
			body = parser.resolveValueExpression(forms.get(1).text(), false);
		} finally {
			exitScope();
		}
		if (body.isUnsatisfied()) return body;
		GenericModelType resultType = body.get().type();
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

	private Maybe<ParsedValueExpression> resolveSwitchValue(String source) {
		if (!source.endsWith(")"))
			return Maybe.empty(ParseError.create("Unterminated switch expression"));
		List<StandardTemplateApiResolver.Token> forms = StandardTemplateApiResolver.tokenizeLocated(source.substring(1 + "switch".length(), source.length() - 1).trim());
		if (forms.size() < 2)
			return Maybe.empty(ParseError.create("switch expects a selector and at least one branch"));
		Maybe<ParsedValueExpression> selector = parser.resolveValueExpression(forms.get(0).text(), false);
		if (selector.isUnsatisfied()) return selector;
		if (selector.get().type() == null)
			return Maybe.empty(ParseError.create("Cannot determine switch selector type"));
		SwitchValue result = SwitchValue.T.create();
		if (selector.get().value() instanceof ValueDescriptor descriptor)
			SwitchValue.selector.property().setVdDirect(result, descriptor);
		else result.setSelector(selector.get().value());
		List<SwitchChoice> choices = new ArrayList<>();
		GenericModelType resultType = null;
		boolean valueBranchSeen = false;
		boolean defaultSeen = false;
		for (int index = 1; index < forms.size(); index++) {
			String clause = forms.get(index).text();
			if (!clause.startsWith("(") || !clause.endsWith(")"))
				return Maybe.empty(ParseError.create("switch branch must be (case ...), (when ...), or (default ...)"));
			List<StandardTemplateApiResolver.Token> parts = StandardTemplateApiResolver.tokenizeLocated(clause.substring(1, clause.length() - 1).trim());
			if (parts.isEmpty()) return Maybe.empty(ParseError.create("Empty switch branch"));
			String name = parts.get(0).text();
			SwitchChoiceKind kind = switch (name) {
				case "case" -> SwitchChoiceKind.CASE;
				case "when" -> SwitchChoiceKind.WHEN;
				case "default" -> SwitchChoiceKind.DEFAULT;
				default -> null;
			};
			if (kind == null || parts.size() != (kind == SwitchChoiceKind.DEFAULT ? 2 : 3))
				return Maybe.empty(ParseError.create("Invalid switch branch: " + clause));
			if (kind == SwitchChoiceKind.DEFAULT && defaultSeen)
				return Maybe.empty(ParseError.create("switch has more than one default branch"));
			if (kind == SwitchChoiceKind.DEFAULT) defaultSeen = true;
			SwitchChoice choice = SwitchChoice.T.create();
			choice.setKind(kind);
			if (kind != SwitchChoiceKind.DEFAULT) {
				GenericModelType expected = kind == SwitchChoiceKind.WHEN
						? SimpleTypes.TYPE_BOOLEAN : selector.get().type();
				Maybe<ParsedValueExpression> match = parser.resolveValueExpression(parts.get(1).text(), false, expected);
				if (match.isUnsatisfied()) return match;
				if (match.get().type() == null || !expected.isAssignableFrom(match.get().type()))
					return Maybe.empty(ParseError.create(name + " condition has an incompatible type"));
				if (match.get().value() instanceof ValueDescriptor descriptor)
					SwitchChoice.match.property().setVdDirect(choice, descriptor);
				else choice.setMatch(match.get().value());
			}
			Maybe<ParsedValueExpression> branch = parser.resolveValueExpression(parts.get(parts.size() - 1).text(), false);
			if (branch.isUnsatisfied()) return branch;
			GenericModelType branchType = branch.get().type();
			if (branchType == null)
				return Maybe.empty(ParseError.create("Cannot determine switch branch type"));
			if (isLoopControl(branch.get().value())) {
				if (resultType == null) resultType = EssentialTypes.TYPE_OBJECT;
			} else if (!valueBranchSeen) {
				resultType = branchType;
				valueBranchSeen = true;
			}
			else if (resultType.isAssignableFrom(branchType)) { /* keep the wider result type */ }
			else if (branchType.isAssignableFrom(resultType)) resultType = branchType;
			else return Maybe.empty(ParseError.create("Incompatible switch branch types: "
					+ resultType.getTypeSignature() + " and " + branchType.getTypeSignature()));
			if (branch.get().value() instanceof ValueDescriptor descriptor)
				SwitchChoice.result.property().setVdDirect(choice, descriptor);
			else choice.setResult(branch.get().value());
			choices.add(choice);
		}
		if (!defaultSeen)
			return Maybe.empty(ParseError.create("switch expression requires a default branch"));
		result.setChoices(choices);
		result.setTypeSignature(resultType.getTypeSignature());
		parser.descriptorTypes.put(result, resultType);
		return Maybe.complete(new ParsedValueExpression(result, resultType));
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

	private Maybe<ParsedValueExpression> resolveAssign(String source) {
		if (!source.endsWith(")"))
			return Maybe.empty(ParseError.create("Unterminated set expression"));
		String body = source.substring(1 + "set".length(), source.length() - 1).trim();
		String name = StandardTemplateApiResolver.firstToken(body);
		Maybe<TemplateValidationScope.Binding> target = parser.validationScope.resolveBinding(name);
		if (target.isUnsatisfied()) return Maybe.empty(target.whyUnsatisfied());
		if (!target.get().mutable())
			return Maybe.empty(ParseError.create("Variable is readonly: " + name));
		String valueSource = body.substring(name.length()).trim();
		if (valueSource.isEmpty())
			return Maybe.empty(ParseError.create("Missing value for set variable " + name));
		Maybe<ParsedValueExpression> value = parser.resolveValueExpression(valueSource, false, target.get().type());
		if (value.isUnsatisfied()) return value;
		GenericModelType type = value.get().type();
		if (type == null || !target.get().type().isAssignableFrom(type))
			return Maybe.empty(ParseError.create("Value is not assignable to " + target.get().type().getTypeSignature()));
		Assign assignment = Assign.T.create();
		assignment.setSymbol(parser.symbols.intern(name));
		assignment.setTypeSignature(type.getTypeSignature());
		if (value.get().value() instanceof ValueDescriptor descriptor)
			Assign.value.property().setVdDirect(assignment, descriptor);
		else
			assignment.setValue(value.get().value());
		return Maybe.complete(new ParsedValueExpression(assignment, type));
	}

	private Maybe<ParsedValueExpression> resolveCollectionEdit(String source) {
		if (!source.endsWith(")"))
			return Maybe.empty(ParseError.create("Unterminated collection expression"));
		String body = source.substring(1, source.length() - 1).trim();
		List<StandardTemplateApiResolver.Token> parts = StandardTemplateApiResolver.tokenizeLocated(body);
		if (parts.size() < 3)
			return Maybe.empty(ParseError.create("Collection operation needs a target and arguments"));
		String operation = parts.get(0).text();
		int arity = operation.equals("insert") || operation.equals("put") ? 4 : 3;
		if (parts.size() != arity)
			return Maybe.empty(ParseError.create(operation + " expects " + (arity - 1) + " arguments"));
		Maybe<AssignmentTarget> target = parser.resolveAssignmentTarget(parts.get(1).text());
		if (target.isUnsatisfied()) return Maybe.empty(target.whyUnsatisfied());
		GenericModelType type = parser.resolveType(target.get().getTypeSignature());
		boolean list = type instanceof ListType;
		boolean set = type instanceof com.braintribe.model.generic.reflection.SetType;
		boolean map = type instanceof MapType;
		if (operation.equals("append") || operation.equals("insert") || operation.equals("remove-at") ? !list
				: operation.equals("add-to-set") ? !set
				: operation.equals("put") ? !map : !(type instanceof CollectionType))
			return Maybe.empty(ParseError.create(operation + " cannot mutate " + target.get().getTypeSignature()));
		CollectionEdit edit = switch (operation) {
			case "append" -> AppendValue.T.create();
			case "insert" -> InsertValue.T.create();
			case "add-to-set" -> AddToSet.T.create();
			case "put" -> PutValue.T.create();
			case "remove" -> RemoveValue.T.create();
			default -> RemoveAtValue.T.create();
		};
		edit.setTarget(target.get());
		edit.setTypeSignature(type.getTypeSignature());
		int position = 2;
		if (operation.equals("insert") || operation.equals("remove-at")) {
			Maybe<ParsedValueExpression> index = parser.resolveValueExpression(parts.get(position++).text(), false, SimpleTypes.TYPE_INTEGER);
			if (index.isUnsatisfied()) return index;
			if (index.get().type() == null || !SimpleTypes.TYPE_INTEGER.isAssignableFrom(index.get().type()))
				return Maybe.empty(ParseError.create("Collection index must be an integer"));
			if (index.get().value() instanceof ValueDescriptor descriptor)
				CollectionEdit.index.property().setVdDirect(edit, descriptor);
			else edit.setIndex((Integer) index.get().value());
		}
		if (operation.equals("put")) {
			Maybe<ParsedValueExpression> key = parser.resolveValueExpression(parts.get(position++).text(), false,
					((MapType) type).getKeyType());
			if (key.isUnsatisfied()) return key;
			if (key.get().type() == null || !((MapType) type).getKeyType().isAssignableFrom(key.get().type()))
				return Maybe.empty(ParseError.create("Map key has an incompatible type"));
			if (key.get().value() instanceof ValueDescriptor descriptor)
				CollectionEdit.key.property().setVdDirect(edit, descriptor);
			else edit.setKey(key.get().value());
		}
		if (!operation.equals("remove-at")) {
			GenericModelType expected = map
					? operation.equals("remove") ? ((MapType) type).getKeyType() : ((MapType) type).getValueType()
					: ((CollectionType) type).getCollectionElementType();
			Maybe<ParsedValueExpression> value = parser.resolveValueExpression(parts.get(position).text(), false, expected);
			if (value.isUnsatisfied()) return value;
			if (value.get().type() == null || !expected.isAssignableFrom(value.get().type()))
				return Maybe.empty(ParseError.create("Collection value has an incompatible type"));
			if (value.get().value() instanceof ValueDescriptor descriptor)
				CollectionEdit.value.property().setVdDirect(edit, descriptor);
			else edit.setValue(value.get().value());
		}
		return Maybe.complete(new ParsedValueExpression(edit, type));
	}

}

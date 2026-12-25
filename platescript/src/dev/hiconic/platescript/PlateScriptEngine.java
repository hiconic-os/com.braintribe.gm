package dev.hiconic.platescript;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.HashSet;
import java.util.function.Consumer;
import java.util.function.Function;

import com.braintribe.model.generic.GMF;
import com.braintribe.model.generic.GenericEntity;
import com.braintribe.model.generic.reflection.GenericModelType;
import com.braintribe.model.generic.reflection.Property;
import com.braintribe.model.generic.value.ValueDescriptor;

import dev.hiconic.template.model.core.CheckpointDefinition;
import dev.hiconic.template.model.core.PlateProgram;
import dev.hiconic.template.model.core.SignalDefinition;
import dev.hiconic.template.model.core.Symbol;
import dev.hiconic.template.model.core.Unit;
import dev.hiconic.template.model.core.vd.Bind;
import dev.hiconic.template.model.core.vd.CheckpointPoint;
import dev.hiconic.template.model.core.vd.Each;
import dev.hiconic.template.model.core.vd.ExpressionBlock;
import dev.hiconic.template.model.core.vd.If;
import dev.hiconic.template.model.core.vd.TemplateVariable;
import dev.hiconic.template.model.core.vd.WaitPoint;
import dev.hiconic.template.model.core.vd.YieldPoint;
import dev.hiconic.template.model.runtime.ExecutionBinding;
import dev.hiconic.template.model.runtime.ExecutionFrame;
import dev.hiconic.template.model.runtime.ExecutionScope;
import dev.hiconic.template.model.runtime.ExecutionState;
import dev.hiconic.template.model.runtime.ExecutionStatus;

/** Independent PlateScript execution kernel. The host supplies leaf-expression experts. */
public final class PlateScriptEngine {
	private final ExpressionExpert expert;

	public PlateScriptEngine(ExpressionExpert expert) { this.expert = Objects.requireNonNull(expert); }

	public Object evaluateDirect(ExpressionBlock program) {
		return evaluateDirect(program, event -> {}, checkpoint -> {}, signal -> {
			throw new IllegalStateException("No input provider for " + id(signal));
		});
	}

	public Object evaluateDirect(PlateProgram program, Consumer<YieldEvent> onYield,
			Consumer<CheckpointDefinition> onCheckpoint, Function<SignalDefinition, Object> inputProvider) {
		Objects.requireNonNull(program);
		validateProgram(program);
		return evaluateDirect(program.getBody(), onYield, onCheckpoint, inputProvider);
	}

	public Object evaluateDirect(ExpressionBlock program, Consumer<YieldEvent> onYield) {
		return evaluateDirect(program, onYield, checkpoint -> {}, signal -> {
			throw new IllegalStateException("No input provider for " + id(signal));
		});
	}

	/** Checkpoints are observed, waits supplied synchronously, and yields delivered in order. */
	public Object evaluateDirect(ExpressionBlock program, Consumer<YieldEvent> onYield,
			Consumer<CheckpointDefinition> onCheckpoint, Function<SignalDefinition, Object> inputProvider) {
		return direct(Objects.requireNonNull(program), new ArrayList<>(), Objects.requireNonNull(onYield),
				Objects.requireNonNull(onCheckpoint), Objects.requireNonNull(inputProvider));
	}

	public ExecutionState start(ExpressionBlock program) {
		ExecutionState state = ExecutionState.T.create();
		state.setFrames(new ArrayList<>());
		state.setScopes(new ArrayList<>());
		state.setCrossedCheckpoints(new ArrayList<>());
		state.setStatus(ExecutionStatus.RUNNABLE);
		pushBlock(state, Objects.requireNonNull(program), false);
		return state;
	}

	/** Starts a compiled program after checking every referenced suspension point against its catalog. */
	public ExecutionState start(PlateProgram program) {
		Objects.requireNonNull(program);
		validateProgram(program);
		ExecutionState state = start(program.getBody());
		state.setProgram(program);
		return state;
	}

	public ExecutionState startUntil(PlateProgram program, CheckpointDefinition checkpoint) {
		return resumeUntil(start(program), checkpoint);
	}

	public ExecutionState startUntil(ExpressionBlock program, CheckpointDefinition checkpoint) {
		return resumeUntil(start(program), checkpoint);
	}

	/** Runs through checkpoints until a wait, yield, or completion. */
	public ExecutionState resume(ExecutionState state) { return advance(state, null); }

	/** Stops at the next occurrence of the referenced checkpoint. */
	public ExecutionState resumeUntil(ExecutionState state, CheckpointDefinition checkpoint) {
		Objects.requireNonNull(state);
		String targetId = id(checkpoint);
		if (state.getProgram() != null && state.getProgram().getCheckpoints().stream().noneMatch(d -> id(d).equals(targetId)))
			throw new IllegalArgumentException("Checkpoint is not declared in the program: " + targetId);
		if (state.getStatus() != ExecutionStatus.COMPLETED
				&& !containsCheckpoint(state.getFrames().getFirst().getBlock(), targetId))
			throw new IllegalArgumentException("Checkpoint is not present in the program: " + targetId);
		return advance(state, checkpoint);
	}

	/** Supplies the current wait. The sequence protects against a stale resume command. */
	public void provideInput(ExecutionState state, long expectedSequence, SignalDefinition signal, Object payload) {
		Objects.requireNonNull(state);
		if (state.getStatus() != ExecutionStatus.WAITING)
			throw new IllegalStateException("Execution is not waiting for input");
		if (state.getStopSequence() != expectedSequence)
			throw new IllegalStateException("Stale stop sequence: " + expectedSequence);
		SignalDefinition expected = state.getAwaitedSignal();
		if (!id(expected).equals(id(signal)))
			throw new IllegalArgumentException("Expected signal " + id(expected) + " but got " + id(signal));
		Object value = checkedInput(expected, payload);
		Bind bind = state.getAwaitingBind();
		if (bind != null) declare(state.getScopes().getLast(), bind.getSymbol(), value, bind.getConstant());
		state.getFrames().getLast().setLastValue(value);
		state.setAwaitingBind(null);
		state.setAwaitedSignal(null);
		state.setStatus(ExecutionStatus.RUNNABLE);
	}

	private ExecutionState advance(ExecutionState state, CheckpointDefinition target) {
		Objects.requireNonNull(state);
		if (state.getStatus() == ExecutionStatus.COMPLETED) return state;
		if (state.getStatus() == ExecutionStatus.WAITING)
			throw new IllegalStateException("Supply input for " + id(state.getAwaitedSignal()) + " first");
		state.setStatus(ExecutionStatus.RUNNABLE);
		state.setReachedCheckpoint(null);
		state.setYieldedValue(null);
		state.setCrossedCheckpoints(new ArrayList<>());
		while (!state.getFrames().isEmpty()) {
			int top = state.getFrames().size() - 1;
			ExecutionFrame frame = state.getFrames().get(top);
			if (frame.getEach() != null) {
				if (frame.getNextIteration() == frame.getItems().size()) { finish(state, top, frame); continue; }
				Each each = frame.getEach();
				Object item = frame.getItems().get(frame.getNextIteration());
				frame.setNextIteration(frame.getNextIteration() + 1);
				ExecutionScope scope = state.getScopes().get(top);
				scope.getBindings().clear();
				declare(scope, each.getVariable(), item, !each.getMutable());
				pushBlock(state, asBlock(argument(each, Each.body.property())), false);
				continue;
			}
			if (frame.getNextExpression() == frame.getBlock().getExpressions().size()) {
				finish(state, top, frame);
				continue;
			}
			Object expression = frame.getBlock().getExpressions().get(frame.getNextExpression());
			frame.setNextExpression(frame.getNextExpression() + 1);
			if (expression instanceof ExpressionBlock block) pushBlock(state, block, false);
			else if (expression instanceof If conditional) {
				boolean selected = Boolean.TRUE.equals(value(argument(conditional, If.condition.property()), state.getScopes()));
				Object branch = argument(conditional, selected ? If.thenBody.property() : If.elseBody.property());
				if (branch == null) frame.setLastValue(Unit.T.create());
				else pushBlock(state, asBlock(branch), true);
			} else if (expression instanceof Each each) pushEach(state, each);
			else if (expression instanceof CheckpointPoint point) {
				CheckpointDefinition checkpoint = Objects.requireNonNull(point.getCheckpoint());
				id(checkpoint);
				state.getCrossedCheckpoints().add(checkpoint);
				frame.setLastValue(Unit.T.create());
				if (target != null && id(target).equals(id(checkpoint))) {
					state.setReachedCheckpoint(checkpoint);
					stop(state, ExecutionStatus.CHECKPOINT);
					return state;
				}
			} else if (expression instanceof WaitPoint point) {
				waitFor(state, point, null);
				return state;
			} else if (expression instanceof Bind bind && argument(bind, Bind.value.property()) instanceof WaitPoint point) {
				waitFor(state, point, bind);
				return state;
			} else if (expression instanceof YieldPoint point) {
				state.setYieldedValue(value(argument(point, YieldPoint.value.property()), state.getScopes()));
				frame.setLastValue(Unit.T.create());
				stop(state, ExecutionStatus.YIELDED);
				return state;
			} else frame.setLastValue(value(expression, state.getScopes()));
		}
		return state;
	}

	private Object direct(ExpressionBlock block, List<ExecutionScope> scopes, Consumer<YieldEvent> onYield,
			Consumer<CheckpointDefinition> onCheckpoint, Function<SignalDefinition, Object> inputProvider) {
		scopes.add(scope());
		try {
			Object last = null;
			for (Object expression : block.getExpressions()) {
				if (expression instanceof CheckpointPoint point) {
					CheckpointDefinition checkpoint = Objects.requireNonNull(point.getCheckpoint());
					id(checkpoint);
					onCheckpoint.accept(checkpoint);
					last = Unit.T.create();
				} else if (expression instanceof YieldPoint point) {
					onYield.accept(new YieldEvent(value(argument(point, YieldPoint.value.property()), scopes)));
					last = Unit.T.create();
				} else last = directExpression(expression, scopes, onYield, onCheckpoint, inputProvider);
			}
			return last;
		} finally { scopes.remove(scopes.size() - 1); }
	}

	private Object directExpression(Object expression, List<ExecutionScope> scopes, Consumer<YieldEvent> onYield,
			Consumer<CheckpointDefinition> onCheckpoint, Function<SignalDefinition, Object> inputProvider) {
		if (expression instanceof ExpressionBlock block) return direct(block, scopes, onYield, onCheckpoint, inputProvider);
		if (expression instanceof If conditional) {
			boolean selected = Boolean.TRUE.equals(value(argument(conditional, If.condition.property()), scopes));
			Object branch = argument(conditional, selected ? If.thenBody.property() : If.elseBody.property());
			if (branch != null) direct(asBlock(branch), scopes, onYield, onCheckpoint, inputProvider);
			return Unit.T.create();
		}
		if (expression instanceof Each each) {
			Object source = value(argument(each, Each.iterable.property()), scopes);
			if (!(source instanceof Iterable<?> items)) throw new IllegalArgumentException("foreach needs an iterable value");
			Object last = null;
			for (Object item : items) {
				ExecutionScope scope = scope();
				declare(scope, each.getVariable(), item, !each.getMutable());
				scopes.add(scope);
				try { last = direct(asBlock(argument(each, Each.body.property())), scopes, onYield, onCheckpoint, inputProvider); }
				finally { scopes.remove(scopes.size() - 1); }
			}
			return last;
		}
		if (expression instanceof WaitPoint point) return supplied(point, inputProvider);
		if (expression instanceof Bind bind && argument(bind, Bind.value.property()) instanceof WaitPoint point) {
			Object result = supplied(point, inputProvider);
			declare(scopes.getLast(), bind.getSymbol(), result, bind.getConstant());
			return result;
		}
		return value(expression, scopes);
	}

	private Object supplied(WaitPoint point, Function<SignalDefinition, Object> inputProvider) {
		SignalDefinition signal = Objects.requireNonNull(point.getSignal());
		return checkedInput(signal, inputProvider.apply(signal));
	}

	private Object value(Object expression, List<ExecutionScope> scopes) {
		if (expression instanceof TemplateVariable variable) return lookup(scopes, variable.getSymbol().getName());
		if (expression instanceof Bind bind) {
			Object result = value(argument(bind, Bind.value.property()), scopes);
			declare(scopes.getLast(), bind.getSymbol(), result, bind.getConstant());
			return result;
		}
		if (expression instanceof WaitPoint || expression instanceof CheckpointPoint
				|| expression instanceof YieldPoint || expression instanceof ExpressionBlock)
			throw new IllegalArgumentException("Nested suspension or block requires an explicit execution frame");
		if (!(expression instanceof ValueDescriptor)) return expression;
		return expert.evaluate(expression, new ExpressionExpert.EvaluationContext() {
			@Override public Object variable(String name) { return lookup(scopes, name); }
			@Override public Object evaluate(Object nested) { return value(nested, scopes); }
		});
	}

	private static Object argument(GenericEntity expression, Property property) {
		ValueDescriptor descriptor = property.getVdDirect(expression);
		return descriptor == null ? property.getDirect(expression) : descriptor;
	}

	private static Object checkedInput(SignalDefinition signal, Object payload) {
		id(signal);
		if (signal.getPayloadType() == null) {
			if (payload != null) throw new IllegalArgumentException("Signal " + id(signal) + " takes no payload");
			return Unit.T.create();
		}
		String signature = signal.getPayloadType().getTypeSignature();
		GenericModelType expected = GMF.getTypeReflection().findType(signature);
		if (expected == null) throw new IllegalArgumentException("Unknown signal payload type: " + signature);
		GenericModelType actual = payload == null ? null : GMF.getTypeReflection().getType(payload);
		if (actual == null || !expected.isAssignableFrom(actual))
			throw new IllegalArgumentException("Signal " + id(signal) + " expects " + signature
					+ " but got " + (actual == null ? "null" : actual.getTypeSignature()));
		return payload;
	}

	private static String id(CheckpointDefinition definition) {
		return requiredId(Objects.requireNonNull(definition).getKey());
	}
	private static String id(SignalDefinition definition) {
		return requiredId(Objects.requireNonNull(definition).getKey());
	}
	private static String requiredId(String id) {
		if (id == null || id.isBlank()) throw new IllegalArgumentException("Definition needs a stable id");
		return id;
	}

	private static boolean containsCheckpoint(Object expression, String targetId) {
		if (expression instanceof CheckpointPoint point) return targetId.equals(id(point.getCheckpoint()));
		if (expression instanceof ExpressionBlock block)
			return block.getExpressions().stream().anyMatch(item -> containsCheckpoint(item, targetId));
		if (expression instanceof If conditional)
			return containsCheckpoint(argument(conditional, If.thenBody.property()), targetId)
					|| containsCheckpoint(argument(conditional, If.elseBody.property()), targetId);
		if (expression instanceof Each each) return containsCheckpoint(argument(each, Each.body.property()), targetId);
		return false;
	}

	private static void validateProgram(PlateProgram program) {
		Objects.requireNonNull(program.getBody(), "Program body");
		Set<String> checkpoints = new HashSet<>();
		Set<String> signals = new HashSet<>();
		for (CheckpointDefinition definition : Objects.requireNonNull(program.getCheckpoints(), "Checkpoints"))
			if (!checkpoints.add(id(definition))) throw new IllegalArgumentException("Duplicate checkpoint: " + id(definition));
		for (SignalDefinition definition : Objects.requireNonNull(program.getSignals(), "Signals"))
			if (!signals.add(id(definition))) throw new IllegalArgumentException("Duplicate signal: " + id(definition));
		validateReferences(program.getBody(), checkpoints, signals);
	}

	private static void validateReferences(Object expression, Set<String> checkpoints, Set<String> signals) {
		if (expression instanceof CheckpointPoint point && !checkpoints.contains(id(point.getCheckpoint())))
			throw new IllegalArgumentException("Undeclared checkpoint: " + id(point.getCheckpoint()));
		if (expression instanceof WaitPoint point && !signals.contains(id(point.getSignal())))
			throw new IllegalArgumentException("Undeclared signal: " + id(point.getSignal()));
		if (expression instanceof ExpressionBlock block)
			for (Object item : block.getExpressions()) validateReferences(item, checkpoints, signals);
		if (expression instanceof If conditional) {
			validateReferences(argument(conditional, If.thenBody.property()), checkpoints, signals);
			validateReferences(argument(conditional, If.elseBody.property()), checkpoints, signals);
		}
		if (expression instanceof Each each) validateReferences(argument(each, Each.body.property()), checkpoints, signals);
		if (expression instanceof Bind bind) validateReferences(argument(bind, Bind.value.property()), checkpoints, signals);
	}

	private static ExpressionBlock asBlock(Object body) {
		if (body instanceof ExpressionBlock block) return block;
		ExpressionBlock block = ExpressionBlock.T.create();
		List<Object> expressions = new ArrayList<>();
		expressions.add(body);
		block.setExpressions(expressions);
		return block;
	}

	private static ExecutionScope scope() {
		ExecutionScope scope = ExecutionScope.T.create();
		scope.setBindings(new ArrayList<>());
		return scope;
	}
	private static void declare(ExecutionScope scope, Symbol symbol, Object value, boolean constant) {
		Objects.requireNonNull(symbol);
		if (scope.getBindings().stream().anyMatch(b -> b.getSymbol().getName().equals(symbol.getName())))
			throw new IllegalStateException("Variable already declared: " + symbol.getName());
		ExecutionBinding binding = ExecutionBinding.T.create();
		binding.setSymbol(symbol);
		binding.setValue(value);
		binding.setConstant(constant);
		scope.getBindings().add(binding);
	}
	private static Object lookup(List<ExecutionScope> scopes, String name) {
		for (int i = scopes.size() - 1; i >= 0; i--)
			for (ExecutionBinding binding : scopes.get(i).getBindings())
				if (binding.getSymbol().getName().equals(name)) return binding.getValue();
		throw new IllegalArgumentException("Unknown variable: " + name);
	}

	private void pushEach(ExecutionState state, Each each) {
		Object source = value(argument(each, Each.iterable.property()), state.getScopes());
		if (!(source instanceof Iterable<?> iterable)) throw new IllegalArgumentException("foreach needs an iterable value");
		List<Object> items = new ArrayList<>();
		iterable.forEach(items::add);
		ExecutionFrame frame = ExecutionFrame.T.create();
		frame.setEach(each);
		frame.setItems(items);
		state.getFrames().add(frame);
		state.getScopes().add(scope());
	}
	private static void waitFor(ExecutionState state, WaitPoint point, Bind bind) {
		SignalDefinition signal = Objects.requireNonNull(point.getSignal());
		id(signal);
		state.setAwaitedSignal(signal);
		state.setAwaitingBind(bind);
		stop(state, ExecutionStatus.WAITING);
	}
	private static void stop(ExecutionState state, ExecutionStatus status) {
		state.setStatus(status);
		state.setStopSequence(state.getStopSequence() + 1);
	}
	private static void finish(ExecutionState state, int top, ExecutionFrame frame) {
		Object result = frame.getDiscardResult() ? Unit.T.create() : frame.getLastValue();
		state.getFrames().remove(top);
		state.getScopes().remove(top);
		if (state.getFrames().isEmpty()) {
			state.setResult(result);
			state.setStatus(ExecutionStatus.COMPLETED);
		} else state.getFrames().get(top - 1).setLastValue(result);
	}
	private static void pushBlock(ExecutionState state, ExpressionBlock block, boolean discardResult) {
		ExecutionFrame frame = ExecutionFrame.T.create();
		frame.setBlock(block);
		frame.setDiscardResult(discardResult);
		state.getFrames().add(frame);
		state.getScopes().add(scope());
	}
}

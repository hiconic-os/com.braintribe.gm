package dev.hiconic.platescript;

import static org.junit.Assert.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.Test;
import org.junit.Rule;
import org.junit.rules.TemporaryFolder;
import com.braintribe.codec.marshaller.json.JsonStreamMarshaller;
import com.braintribe.model.generic.GenericEntity;
import com.braintribe.model.generic.reflection.Property;
import dev.hiconic.platescript.store.FileJsonExecutionStateStore;
import dev.hiconic.template.api.TemplateFactories;
import dev.hiconic.template.api.StandardOperatorForms;

import dev.hiconic.template.model.core.CheckpointDefinition;
import dev.hiconic.template.model.core.PlateProgram;
import dev.hiconic.template.model.core.SignalDefinition;
import dev.hiconic.template.model.core.Symbol;
import dev.hiconic.template.model.core.TypeReference;
import dev.hiconic.template.model.core.Unit;
import dev.hiconic.template.model.core.vd.Add;
import dev.hiconic.template.model.core.vd.Assign;
import dev.hiconic.template.model.core.vd.Bind;
import dev.hiconic.template.model.core.vd.CheckpointPoint;
import dev.hiconic.template.model.core.vd.Each;
import dev.hiconic.template.model.core.vd.ExpressionBlock;
import dev.hiconic.template.model.core.vd.If;
import dev.hiconic.template.model.core.vd.LoopBreak;
import dev.hiconic.template.model.core.vd.LoopContinue;
import dev.hiconic.template.model.core.vd.Lt;
import dev.hiconic.template.model.core.vd.RepeatValue;
import dev.hiconic.template.model.core.vd.SwitchChoice;
import dev.hiconic.template.model.core.vd.SwitchChoiceKind;
import dev.hiconic.template.model.core.vd.SwitchValue;
import dev.hiconic.template.model.core.vd.TemplateVariable;
import dev.hiconic.template.model.core.vd.WaitPoint;
import dev.hiconic.template.model.core.vd.WhileValue;
import dev.hiconic.template.model.core.vd.YieldPoint;
import dev.hiconic.template.model.runtime.ExecutionState;
import dev.hiconic.template.model.runtime.ExecutionStatus;

public class PlateScriptEngineTest {
	@Test
	public void extractedSyntaxAndTemplateOperatorViewAgree() {
		assertEquals(PlateScriptOperatorForms.all().size(), StandardOperatorForms.all().size());
		for (PlateScriptOperatorForm form : PlateScriptOperatorForms.all()) {
			var templateForm = StandardOperatorForms.bySymbol(form.symbol(),
					dev.hiconic.template.api.OperatorForm.Arity.valueOf(form.arity().name()));
			assertNotNull(templateForm);
			assertEquals(form.function(), templateForm.function());
			assertEquals(form.precedence(), templateForm.precedence());
		}
		var infix = PlateScriptSyntax.infix("input.total + 2 * 3");
		assertNotNull(infix);
		assertEquals("+", infix.operator().symbol());
		assertEquals("input.total", infix.left());
		assertEquals("2 * 3", infix.right());
		assertEquals("foreach", PlateScriptSyntax.controlParts("foreach (const item of input.lines) { item; }").keyword());
	}

	@Test
	public void sourceCompiledByTemplateParserRunsInBothKernelModes() {
		var parsed = TemplateFactories.text().withRoot(String.class)
				.parseScript("let n = 0; repeat(3) { n = n + 1; }; n");
		assertTrue(parsed.isSatisfied() ? "" : parsed.whyUnsatisfied().stringify(), parsed.isSatisfied());
		PlateScriptEngine engine = arithmeticEngine();
		assertEquals(3, engine.evaluateDirect(parsed.get()));
		ExecutionState state = engine.start(parsed.get());
		engine.resume(state);
		assertEquals(ExecutionStatus.COMPLETED, state.getStatus());
		assertEquals(3, state.getResult());
		var switchScript = TemplateFactories.text().withRoot(String.class).parseScript(
				"let n = 0; switch (2) { case 1: n = 1; case 2: n = 2; default: n = 3; }; n");
		assertTrue(switchScript.isSatisfied() ? "" : switchScript.whyUnsatisfied().stringify(), switchScript.isSatisfied());
		assertEquals(2, engine.evaluateDirect(switchScript.get()));
		ExecutionState switched = engine.start(switchScript.get());
		engine.resume(switched);
		assertEquals(2, switched.getResult());
		var withoutDefault = TemplateFactories.text().withRoot(String.class).parseScript(
				"let n = 0; switch (2) { case 1: n = 1; }; n");
		assertTrue(withoutDefault.isSatisfied() ? "" : withoutDefault.whyUnsatisfied().stringify(), withoutDefault.isSatisfied());
		assertEquals(0, engine.evaluateDirect(withoutDefault.get()));
		ExecutionState unmatched = engine.start(withoutDefault.get());
		engine.resume(unmatched);
		assertEquals(0, unmatched.getResult());
	}

	@Test
	public void whileAssignmentAndNestedCheckpointResumeWithoutReplayingAnIteration() {
		Symbol counter = symbol("counter");
		CheckpointDefinition step = checkpoint("loop.step");
		Bind initial = bind(counter, 0);
		initial.setConstant(false);
		Assign increment = Assign.T.create();
		increment.setSymbol(counter);
		Add plusOne = Add.T.create();
		plusOne.setLeft(read(counter));
		plusOne.setRight(1);
		increment.setValue(plusOne);
		Lt lessThanThree = Lt.T.create();
		lessThanThree.setLeft(read(counter));
		lessThanThree.setRight(3);
		WhileValue loop = WhileValue.T.create();
		loop.setCondition(lessThanThree);
		loop.setBody(block(increment, point(step)));
		ExpressionBlock program = block(initial, loop, read(counter));
		PlateScriptEngine engine = arithmeticEngine();
		assertEquals(3, engine.evaluateDirect(program));
		ExecutionState state = engine.start(program);
		JsonStreamMarshaller marshaller = new JsonStreamMarshaller();
		for (int expected = 1; expected <= 3; expected++) {
			engine.resumeUntil(state, step);
			assertEquals(ExecutionStatus.CHECKPOINT, state.getStatus());
			assertEquals(expected, state.getScopes().getFirst().getBindings().getFirst().getValue());
			state = (ExecutionState) marshaller.decode(marshaller.encode(state));
		}
		engine.resume(state);
		assertEquals(ExecutionStatus.COMPLETED, state.getStatus());
		assertEquals(3, state.getResult());
	}

	@Test
	public void repeatSwitchAndNearestLoopControlAgreeAcrossModes() {
		Symbol index = symbol("index");
		RepeatValue loop = RepeatValue.T.create();
		loop.setCount(4);
		loop.setIndexVariable(index);
		SwitchValue choice = SwitchValue.T.create();
		choice.setSelector(read(index));
		SwitchChoice skip = SwitchChoice.T.create();
		skip.setKind(SwitchChoiceKind.CASE);
		skip.setMatch(1);
		skip.setResult(LoopContinue.T.create());
		SwitchChoice stop = SwitchChoice.T.create();
		stop.setKind(SwitchChoiceKind.CASE);
		stop.setMatch(3);
		stop.setResult(LoopBreak.T.create());
		SwitchChoice otherwise = SwitchChoice.T.create();
		otherwise.setKind(SwitchChoiceKind.DEFAULT);
		otherwise.setResult(yieldValue(read(index)));
		choice.setChoices(List.of(skip, stop, otherwise));
		loop.setBody(block(choice));
		ExpressionBlock program = block(loop, "done");
		List<Object> direct = new ArrayList<>();
		assertEquals("done", PLAIN.evaluateDirect(program, event -> direct.add(event.value())));
		assertEquals(List.of(0, 2), direct);
		ExecutionState state = PLAIN.start(program);
		List<Object> resumed = new ArrayList<>();
		while (state.getStatus() != ExecutionStatus.COMPLETED) {
			PLAIN.resume(state);
			if (state.getStatus() == ExecutionStatus.YIELDED) resumed.add(state.getYieldedValue());
		}
		assertEquals(direct, resumed);
		assertEquals("done", state.getResult());
	}

	private static PlateScriptEngine arithmeticEngine() {
		return new PlateScriptEngine((expression, context) -> {
			if (expression instanceof Add operation)
				return (Integer) context.evaluate(argument(operation, Add.left.property()))
						+ (Integer) context.evaluate(argument(operation, Add.right.property()));
			if (expression instanceof Lt operation)
				return (Integer) context.evaluate(argument(operation, Lt.left.property()))
						< (Integer) context.evaluate(argument(operation, Lt.right.property()));
			throw new AssertionError("Unexpected leaf: " + expression);
		});
	}

	private static Object argument(GenericEntity expression, Property property) {
		var descriptor = property.getVdDirect(expression);
		return descriptor == null ? property.getDirect(expression) : descriptor;
	}
	@Test
	public void mapIterationBindsKeysAndValuesAcrossDirectAndResumableModes() {
		Symbol key = symbol("key");
		Symbol value = symbol("value");
		Each each = Each.T.create();
		each.setVariable(key);
		each.setValueVariable(value);
		each.setIterable(new java.util.LinkedHashMap<>(java.util.Map.of("a", 1, "b", 2)));
		each.setBody(block(yieldValue(read(key)), yieldValue(read(value))));
		ExpressionBlock program = block(each);
		List<Object> direct = new ArrayList<>();
		PLAIN.evaluateDirect(program, event -> direct.add(event.value()));
		assertEquals(4, direct.size());
		assertTrue(direct.containsAll(List.of("a", 1, "b", 2)));
		ExecutionState state = PLAIN.start(program);
		List<Object> resumed = new ArrayList<>();
		while (state.getStatus() != ExecutionStatus.COMPLETED) {
			PLAIN.resume(state);
			if (state.getStatus() == ExecutionStatus.YIELDED) resumed.add(state.getYieldedValue());
		}
		assertEquals(direct, resumed);
	}

	@Rule public TemporaryFolder temporaryFolder = new TemporaryFolder();
	private static final PlateScriptEngine PLAIN = new PlateScriptEngine((expression, context) -> {
		throw new AssertionError("Unexpected leaf: " + expression);
	});

	@Test
	public void programCatalogRejectsUndeclaredAndDuplicateDefinitions() {
		CheckpointDefinition ready = checkpoint("build.ready");
		SignalDefinition approval = signal("approval", "string");
		PlateProgram program = PlateProgram.T.create();
		program.setBody(block(waitFor(approval), point(ready), "done"));
		program.setCheckpoints(List.of(ready));
		program.setSignals(List.of());
		assertThrows(IllegalArgumentException.class, () -> PLAIN.start(program));
		program.setSignals(List.of(approval));
		program.setCheckpoints(List.of(ready, checkpoint("build.ready")));
		assertThrows(IllegalArgumentException.class, () -> PLAIN.start(program));
		program.setCheckpoints(List.of(ready));
		ExecutionState state = PLAIN.start(program);
		assertSame(program, state.getProgram());
		assertThrows(IllegalArgumentException.class, () -> PLAIN.resumeUntil(state, checkpoint("other")));
		PLAIN.resumeUntil(state, ready);
		assertEquals(ExecutionStatus.WAITING, state.getStatus());
	}

	@Test
	public void checkpointStopsAtReferencedPointAndCanResumeInNewEngine() {
		Symbol answer = symbol("answer");
		CheckpointDefinition compiled = checkpoint("build.compiled");
		ExpressionBlock program = block(bind(answer, 42), point(compiled), read(answer));
		List<CheckpointDefinition> directPoints = new ArrayList<>();
		assertEquals(42, PLAIN.evaluateDirect(program, event -> fail(), directPoints::add, signal -> null));
		assertEquals(List.of(compiled), directPoints);

		ExecutionState state = PLAIN.startUntil(program, compiled);
		assertEquals(ExecutionStatus.CHECKPOINT, state.getStatus());
		assertEquals(compiled, state.getReachedCheckpoint());
		assertEquals(2, state.getFrames().getFirst().getNextExpression());
		assertEquals(42, state.getScopes().getFirst().getBindings().getFirst().getValue());
		new PlateScriptEngine((expression, context) -> { throw new AssertionError(); }).resume(state);
		assertEquals(ExecutionStatus.COMPLETED, state.getStatus());
		assertEquals(42, state.getResult());
	}

	@Test
	public void resumeUntilSkipsOtherCheckpointsAndTargetsNextOccurrence() {
		CheckpointDefinition first = checkpoint("build.first");
		CheckpointDefinition second = checkpoint("build.second");
		ExpressionBlock program = block(point(first), point(second), "done");
		ExecutionState state = PLAIN.startUntil(program, second);
		assertEquals(ExecutionStatus.CHECKPOINT, state.getStatus());
		assertEquals(List.of(first, second), state.getCrossedCheckpoints());
		assertEquals(second, state.getReachedCheckpoint());
		PLAIN.resume(state);
		assertEquals(ExecutionStatus.COMPLETED, state.getStatus());
		assertEquals("done", state.getResult());

		Symbol item = symbol("item");
		Each loop = Each.T.create();
		loop.setVariable(item);
		loop.setIterable(List.of("A", "B"));
		loop.setBody(block(point(first), read(item)));
		state = PLAIN.startUntil(block(loop), first);
		assertEquals(ExecutionStatus.CHECKPOINT, state.getStatus());
		assertEquals(1, state.getFrames().get(1).getNextIteration());
		PLAIN.resumeUntil(state, first);
		assertEquals(ExecutionStatus.CHECKPOINT, state.getStatus());
		assertEquals(2, state.getFrames().get(1).getNextIteration());
		PLAIN.resume(state);
		assertEquals(ExecutionStatus.COMPLETED, state.getStatus());
		assertTrue(state.getResult() instanceof Unit);
	}

	@Test
	public void absentCheckpointIsRejectedBeforeAdvancing() {
		ExecutionState state = PLAIN.start(block("done"));
		assertThrows(IllegalArgumentException.class, () -> PLAIN.resumeUntil(state, checkpoint("missing")));
		assertEquals(0, state.getFrames().getFirst().getNextExpression());
	}

	@Test
	public void typedWaitBindsReceivedValueAndValidatesSignalTypeAndSequence() {
		SignalDefinition approved = signal("approval", "string");
		SignalDefinition wrong = signal("other", "string");
		CheckpointDefinition ready = checkpoint("ready");
		Symbol answer = symbol("answer");
		ExpressionBlock program = block(bind(answer, waitFor(approved)), point(ready), read(answer));

		List<String> directCheckpoints = new ArrayList<>();
		assertEquals("yes", PLAIN.evaluateDirect(program, event -> fail(),
				p -> directCheckpoints.add(p.getKey()), s -> "yes"));
		assertEquals(List.of("ready"), directCheckpoints);

		ExecutionState state = PLAIN.startUntil(program, ready);
		assertEquals(ExecutionStatus.WAITING, state.getStatus());
		assertEquals(approved, state.getAwaitedSignal());
		assertEquals(1, state.getStopSequence());
		assertThrows(IllegalStateException.class, () -> PLAIN.resumeUntil(state, ready));
		assertThrows(IllegalArgumentException.class, () -> PLAIN.provideInput(state, 1, wrong, "yes"));
		assertThrows(IllegalArgumentException.class, () -> PLAIN.provideInput(state, 1, approved, 7));
		assertThrows(IllegalStateException.class, () -> PLAIN.provideInput(state, 0, approved, "yes"));
		assertEquals(ExecutionStatus.WAITING, state.getStatus());
		PLAIN.provideInput(state, 1, approved, "yes");
		assertEquals(ExecutionStatus.RUNNABLE, state.getStatus());
		assertEquals("yes", state.getScopes().getFirst().getBindings().getFirst().getValue());
		PLAIN.resumeUntil(state, ready);
		assertEquals(ExecutionStatus.CHECKPOINT, state.getStatus());
		PLAIN.resume(state);
		assertEquals(ExecutionStatus.COMPLETED, state.getStatus());
		assertEquals("yes", state.getResult());
	}

	@Test
	public void payloadFreeSignalReturnsUnit() {
		SignalDefinition continueSignal = signal("continue", null);
		ExpressionBlock program = block(waitFor(continueSignal), "done");
		assertEquals("done", PLAIN.evaluateDirect(program, event -> fail(), p -> fail(), s -> null));
		ExecutionState state = PLAIN.start(program);
		PLAIN.resume(state);
		assertEquals(ExecutionStatus.WAITING, state.getStatus());
		assertThrows(IllegalArgumentException.class,
				() -> PLAIN.provideInput(state, state.getStopSequence(), continueSignal, "unexpected"));
		PLAIN.provideInput(state, state.getStopSequence(), continueSignal, null);
		assertTrue(state.getFrames().getFirst().getLastValue() instanceof Unit);
		PLAIN.resume(state);
		assertEquals(ExecutionStatus.COMPLETED, state.getStatus());
		assertEquals("done", state.getResult());
	}

	@Test
	public void waitingStateCanCrossAJsonBoundaryBeforeReceivingInput() {
		SignalDefinition input = signal("approval", "string");
		CheckpointDefinition done = checkpoint("done");
		Symbol answer = symbol("answer");
		ExecutionState waiting = PLAIN.startUntil(block(bind(answer, waitFor(input)), point(done), read(answer)), done);
		assertEquals(ExecutionStatus.WAITING, waiting.getStatus());
		JsonStreamMarshaller marshaller = new JsonStreamMarshaller();
		ExecutionState restored = (ExecutionState) marshaller.decode(marshaller.encode(waiting));
		assertEquals(ExecutionStatus.WAITING, restored.getStatus());
		PLAIN.provideInput(restored, restored.getStopSequence(), input, "accepted");
		PLAIN.resumeUntil(restored, done);
		assertEquals(ExecutionStatus.CHECKPOINT, restored.getStatus());
		PLAIN.resume(restored);
		assertEquals("accepted", restored.getResult());
	}

	@Test
	public void fileStoreCanResumeAWaitAcrossReloads() throws Exception {
		SignalDefinition input = signal("approval", "string");
		CheckpointDefinition done = checkpoint("done");
		Symbol answer = symbol("answer");
		FileJsonExecutionStateStore store = new FileJsonExecutionStateStore(temporaryFolder.newFolder("runs").toPath());
		PlateProgram program = PlateProgram.T.create();
		program.setBody(block(bind(answer, waitFor(input)), point(done), read(answer)));
		program.setCheckpoints(List.of(done));
		program.setSignals(List.of(input));
		ExecutionState waiting = PLAIN.startUntil(program, done);
		store.save("run-1", waiting);
		assertThrows(IllegalArgumentException.class, () -> store.save("../escape", waiting));
		ExecutionState restored = store.load("run-1");
		assertEquals("done", restored.getProgram().getCheckpoints().getFirst().getKey());
		PLAIN.provideInput(restored, restored.getStopSequence(), input, "accepted");
		PLAIN.resumeUntil(restored, done);
		store.save("run-1", restored);
		ExecutionState again = store.load("run-1");
		assertEquals(ExecutionStatus.CHECKPOINT, again.getStatus());
		PLAIN.resume(again);
		assertEquals("accepted", again.getResult());
	}

	@Test
	public void yieldCanInterruptResumeUntilWithoutLosingTarget() {
		CheckpointDefinition ready = checkpoint("ready");
		ExpressionBlock program = block(yieldValue("message"), point(ready), "done");
		ExecutionState state = PLAIN.startUntil(program, ready);
		assertEquals(ExecutionStatus.YIELDED, state.getStatus());
		assertEquals("message", state.getYieldedValue());
		PLAIN.resumeUntil(state, ready);
		assertEquals(ExecutionStatus.CHECKPOINT, state.getStatus());
		assertEquals(ready, state.getReachedCheckpoint());
		PLAIN.resume(state);
		assertEquals(ExecutionStatus.COMPLETED, state.getStatus());
	}

	@Test
	public void yieldInsideIfAndForeachKeepsCursorAndScope() {
		Symbol item = symbol("item");
		TemplateVariable read = read(item);
		If conditional = If.T.create();
		conditional.setCondition(true);
		conditional.setThenBody(block(yieldValue(read)));
		Each each = Each.T.create();
		each.setVariable(item);
		each.setIterable(List.of("A", "B", "C"));
		each.setBody(block(conditional, read));
		ExpressionBlock program = block(each);
		List<YieldEvent> directEvents = new ArrayList<>();
		assertTrue(PLAIN.evaluateDirect(program, directEvents::add) instanceof Unit);
		assertEquals(List.of("A", "B", "C"), directEvents.stream().map(YieldEvent::value).toList());
		ExecutionState state = PLAIN.start(program);
		for (int index = 1; index <= 3; index++) {
			PLAIN.resume(state);
			assertEquals(ExecutionStatus.YIELDED, state.getStatus());
			assertEquals(List.of("A", "B", "C").get(index - 1), state.getYieldedValue());
			assertEquals(index, state.getFrames().get(1).getNextIteration());
			assertEquals(List.of("A", "B", "C").get(index - 1),
					state.getScopes().get(1).getBindings().getFirst().getValue());
		}
		PLAIN.resume(state);
		assertEquals(ExecutionStatus.COMPLETED, state.getStatus());
		assertTrue(state.getResult() instanceof Unit);
	}

	@Test
	public void nestedScopesAndExpertOperandsAgreeAcrossModes() {
		Symbol input = symbol("input");
		Add add = Add.T.create();
		add.setLeft(read(input));
		add.setRight(1);
		ExpressionBlock program = block(bind(input, 41), block(bind(input, 1), read(input)), add);
		PlateScriptEngine engine = new PlateScriptEngine((expression, context) -> {
			if (expression instanceof Add operation)
				return (Integer) context.evaluate(operation.getLeft()) + (Integer) context.evaluate(operation.getRight());
			throw new AssertionError("Unexpected leaf");
		});
		assertEquals(42, engine.evaluateDirect(program));
		ExecutionState state = engine.start(program);
		engine.resume(state);
		assertEquals(ExecutionStatus.COMPLETED, state.getStatus());
		assertEquals(42, state.getResult());
	}

	private static Symbol symbol(String name) {
		Symbol symbol = Symbol.T.create();
		symbol.setName(name);
		return symbol;
	}
	private static TemplateVariable read(Symbol symbol) {
		TemplateVariable variable = TemplateVariable.T.create();
		variable.setSymbol(symbol);
		return variable;
	}
	private static Bind bind(Symbol symbol, Object value) {
		Bind bind = Bind.T.create();
		bind.setSymbol(symbol);
		bind.setValue(value);
		bind.setConstant(true);
		return bind;
	}
	private static CheckpointDefinition checkpoint(String id) {
		CheckpointDefinition definition = CheckpointDefinition.T.create();
		definition.setKey(id);
		return definition;
	}
	private static CheckpointPoint point(CheckpointDefinition definition) {
		CheckpointPoint point = CheckpointPoint.T.create();
		point.setCheckpoint(definition);
		return point;
	}
	private static SignalDefinition signal(String id, String type) {
		SignalDefinition signal = SignalDefinition.T.create();
		signal.setKey(id);
		if (type != null) {
			TypeReference reference = TypeReference.T.create();
			reference.setTypeSignature(type);
			signal.setPayloadType(reference);
		}
		return signal;
	}
	private static WaitPoint waitFor(SignalDefinition signal) {
		WaitPoint wait = WaitPoint.T.create();
		wait.setSignal(signal);
		return wait;
	}
	private static YieldPoint yieldValue(Object value) {
		YieldPoint point = YieldPoint.T.create();
		point.setValue(value);
		return point;
	}
	private static ExpressionBlock block(Object... expressions) {
		ExpressionBlock block = ExpressionBlock.T.create();
		block.setExpressions(new ArrayList<>(List.of(expressions)));
		return block;
	}
}

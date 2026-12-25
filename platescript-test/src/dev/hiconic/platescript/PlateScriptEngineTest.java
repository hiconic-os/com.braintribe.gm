package dev.hiconic.platescript;

import static org.junit.Assert.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.Test;
import org.junit.Rule;
import org.junit.rules.TemporaryFolder;
import com.braintribe.codec.marshaller.json.JsonStreamMarshaller;
import dev.hiconic.platescript.store.FileJsonExecutionStateStore;

import dev.hiconic.template.model.core.CheckpointDefinition;
import dev.hiconic.template.model.core.PlateProgram;
import dev.hiconic.template.model.core.SignalDefinition;
import dev.hiconic.template.model.core.Symbol;
import dev.hiconic.template.model.core.TypeReference;
import dev.hiconic.template.model.core.Unit;
import dev.hiconic.template.model.core.vd.Add;
import dev.hiconic.template.model.core.vd.Bind;
import dev.hiconic.template.model.core.vd.CheckpointPoint;
import dev.hiconic.template.model.core.vd.Each;
import dev.hiconic.template.model.core.vd.ExpressionBlock;
import dev.hiconic.template.model.core.vd.If;
import dev.hiconic.template.model.core.vd.TemplateVariable;
import dev.hiconic.template.model.core.vd.WaitPoint;
import dev.hiconic.template.model.core.vd.YieldPoint;
import dev.hiconic.template.model.runtime.ExecutionState;
import dev.hiconic.template.model.runtime.ExecutionStatus;

public class PlateScriptEngineTest {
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
		assertEquals("B", state.getResult());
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
		assertEquals("C", PLAIN.evaluateDirect(program, directEvents::add));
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
		assertEquals("C", state.getResult());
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

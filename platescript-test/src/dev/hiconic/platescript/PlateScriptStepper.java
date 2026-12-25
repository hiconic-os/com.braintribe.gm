package dev.hiconic.platescript;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import dev.hiconic.platescript.store.FileJsonExecutionStateStore;
import dev.hiconic.template.model.core.CheckpointDefinition;
import dev.hiconic.template.model.core.PlateProgram;
import dev.hiconic.template.model.core.SignalDefinition;
import dev.hiconic.template.model.core.Symbol;
import dev.hiconic.template.model.core.TypeReference;
import dev.hiconic.template.model.core.vd.Bind;
import dev.hiconic.template.model.core.vd.CheckpointPoint;
import dev.hiconic.template.model.core.vd.ExpressionBlock;
import dev.hiconic.template.model.core.vd.TemplateVariable;
import dev.hiconic.template.model.core.vd.WaitPoint;
import dev.hiconic.template.model.core.vd.YieldPoint;
import dev.hiconic.template.model.runtime.ExecutionState;

/** Process-level proof of modelled, resumable PlateScript execution. */
public final class PlateScriptStepper {
	private static final PlateScriptEngine ENGINE = new PlateScriptEngine((expression, context) -> {
		throw new IllegalArgumentException("Unexpected expression: " + expression);
	});

	public static void main(String[] args) throws Exception {
		if (args.length < 3) throw new IllegalArgumentException("Usage: <state-dir> <run-id> init|resume|until|input [key] [payload]");
		FileJsonExecutionStateStore store = new FileJsonExecutionStateStore(Path.of(args[0]));
		String runId = args[1];
		ExecutionState state;
		switch (args[2]) {
			case "init" -> state = ENGINE.start(program());
			case "resume" -> { state = store.load(runId); ENGINE.resume(state); }
			case "until" -> {
				if (args.length != 4) throw new IllegalArgumentException("until needs a checkpoint key");
				state = store.load(runId);
				ENGINE.resumeUntil(state, checkpointFrom(state, args[3]));
			}
			case "input" -> {
				if (args.length != 5) throw new IllegalArgumentException("input needs signal key and payload");
				state = store.load(runId);
				ENGINE.provideInput(state, state.getStopSequence(), signalFrom(state, args[3]), args[4]);
			}
			default -> throw new IllegalArgumentException("Unknown command: " + args[2]);
		}
		store.save(runId, state);
		System.out.println("run=" + runId + " status=" + state.getStatus() + " sequence=" + state.getStopSequence()
				+ (state.getReachedCheckpoint() == null ? "" : " checkpoint=" + state.getReachedCheckpoint().getKey())
				+ (state.getAwaitedSignal() == null ? "" : " waiting=" + state.getAwaitedSignal().getKey())
				+ (state.getStatus() == dev.hiconic.template.model.runtime.ExecutionStatus.YIELDED ? " yielded=" + state.getYieldedValue() : "")
				+ (state.getStatus() == dev.hiconic.template.model.runtime.ExecutionStatus.COMPLETED ? " result=" + state.getResult() : ""));
	}

	private static CheckpointDefinition checkpointFrom(ExecutionState state, String key) {
		return state.getProgram().getCheckpoints().stream().filter(c -> c.getKey().equals(key)).findFirst()
				.orElseThrow(() -> new IllegalArgumentException("Unknown checkpoint: " + key));
	}
	private static SignalDefinition signalFrom(ExecutionState state, String key) {
		return state.getProgram().getSignals().stream().filter(s -> s.getKey().equals(key)).findFirst()
				.orElseThrow(() -> new IllegalArgumentException("Unknown signal: " + key));
	}

	private static PlateProgram program() {
		CheckpointDefinition compiled = CheckpointDefinition.T.create();
		compiled.setKey("build.compiled");
		CheckpointDefinition published = CheckpointDefinition.T.create();
		published.setKey("build.published");
		SignalDefinition approval = SignalDefinition.T.create();
		approval.setKey("build.approval");
		TypeReference stringType = TypeReference.T.create();
		stringType.setTypeSignature("string");
		approval.setPayloadType(stringType);
		Symbol approvedBy = Symbol.T.create();
		approvedBy.setName("approvedBy");
		CheckpointPoint compilePoint = CheckpointPoint.T.create();
		compilePoint.setCheckpoint(compiled);
		WaitPoint wait = WaitPoint.T.create();
		wait.setSignal(approval);
		Bind bind = Bind.T.create();
		bind.setSymbol(approvedBy);
		bind.setConstant(true);
		bind.setValue(wait);
		CheckpointPoint publishPoint = CheckpointPoint.T.create();
		publishPoint.setCheckpoint(published);
		TemplateVariable read = TemplateVariable.T.create();
		read.setSymbol(approvedBy);
		YieldPoint yield = YieldPoint.T.create();
		yield.setValue(read);
		ExpressionBlock body = ExpressionBlock.T.create();
		body.setExpressions(new ArrayList<>(List.of(compilePoint, bind, publishPoint, yield, "build complete")));
		PlateProgram program = PlateProgram.T.create();
		program.setBody(body);
		program.setCheckpoints(List.of(compiled, published));
		program.setSignals(List.of(approval));
		return program;
	}
}

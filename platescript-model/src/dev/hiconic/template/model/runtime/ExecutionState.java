package dev.hiconic.template.model.runtime;

import java.util.List;
import com.braintribe.model.generic.GenericEntity;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import dev.hiconic.template.model.core.CheckpointDefinition;
import dev.hiconic.template.model.core.PlateProgram;
import dev.hiconic.template.model.core.SignalDefinition;
import dev.hiconic.template.model.core.vd.Bind;

/** Complete, modelled state at a resumable execution boundary. */
public interface ExecutionState extends GenericEntity {
	EntityType<ExecutionState> T = EntityTypes.T(ExecutionState.class);
	PlateProgram getProgram();
	void setProgram(PlateProgram program);
	List<ExecutionFrame> getFrames();
	void setFrames(List<ExecutionFrame> frames);
	List<ExecutionScope> getScopes();
	void setScopes(List<ExecutionScope> scopes);
	ExecutionStatus getStatus();
	void setStatus(ExecutionStatus status);
	CheckpointDefinition getReachedCheckpoint();
	void setReachedCheckpoint(CheckpointDefinition reachedCheckpoint);
	List<CheckpointDefinition> getCrossedCheckpoints();
	void setCrossedCheckpoints(List<CheckpointDefinition> crossedCheckpoints);
	SignalDefinition getAwaitedSignal();
	void setAwaitedSignal(SignalDefinition awaitedSignal);
	Bind getAwaitingBind();
	void setAwaitingBind(Bind awaitingBind);
	long getStopSequence();
	void setStopSequence(long stopSequence);
	Object getYieldedValue();
	void setYieldedValue(Object yieldedValue);
	Object getResult();
	void setResult(Object result);
}

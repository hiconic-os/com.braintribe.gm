package dev.hiconic.template.model.core.vd;

import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import dev.hiconic.template.model.core.CheckpointDefinition;

/** A checkpoint is observable, and stops only when targeted by resumeUntil. */
public interface CheckpointPoint extends ControlFlowExpression {
	EntityType<CheckpointPoint> T = EntityTypes.T(CheckpointPoint.class);
	CheckpointDefinition getCheckpoint();
	void setCheckpoint(CheckpointDefinition checkpoint);
}

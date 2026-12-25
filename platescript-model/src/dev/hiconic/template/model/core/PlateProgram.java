package dev.hiconic.template.model.core;

import java.util.List;
import com.braintribe.model.generic.GenericEntity;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import dev.hiconic.template.model.core.vd.ExpressionBlock;

/** A compiled language program and the definitions its references may resolve to. */
public interface PlateProgram extends GenericEntity {
	EntityType<PlateProgram> T = EntityTypes.T(PlateProgram.class);
	ExpressionBlock getBody();
	void setBody(ExpressionBlock body);
	List<CheckpointDefinition> getCheckpoints();
	void setCheckpoints(List<CheckpointDefinition> checkpoints);
	List<SignalDefinition> getSignals();
	void setSignals(List<SignalDefinition> signals);
}

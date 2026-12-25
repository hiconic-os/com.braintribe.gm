package dev.hiconic.template.model.runtime;

import com.braintribe.model.generic.base.EnumBase;
import com.braintribe.model.generic.reflection.EnumType;
import com.braintribe.model.generic.reflection.EnumTypes;

public enum ExecutionStatus implements EnumBase<ExecutionStatus> {
	RUNNABLE, CHECKPOINT, WAITING, YIELDED, COMPLETED;

	public static final EnumType<ExecutionStatus> T = EnumTypes.T(ExecutionStatus.class);

	@Override public EnumType<ExecutionStatus> type() { return T; }
}

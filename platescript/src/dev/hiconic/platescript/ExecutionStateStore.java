package dev.hiconic.platescript;

import java.io.IOException;
import dev.hiconic.template.model.runtime.ExecutionState;

/** Persistence boundary. Implementations may use files, SQL, or another store. */
public interface ExecutionStateStore {
	ExecutionState load(String runId) throws IOException;
	void save(String runId, ExecutionState state) throws IOException;
}

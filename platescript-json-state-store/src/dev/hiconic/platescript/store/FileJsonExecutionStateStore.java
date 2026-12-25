package dev.hiconic.platescript.store;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.Objects;

import com.braintribe.codec.marshaller.json.JsonStreamMarshaller;

import dev.hiconic.platescript.ExecutionStateStore;
import dev.hiconic.template.model.runtime.ExecutionState;

/** Monolithic JSON snapshots, atomically replaced in one filesystem directory. */
public final class FileJsonExecutionStateStore implements ExecutionStateStore {
	private final Path directory;

	public FileJsonExecutionStateStore(Path directory) throws IOException {
		this.directory = Objects.requireNonNull(directory).toAbsolutePath();
		Files.createDirectories(this.directory);
	}

	@Override
	public ExecutionState load(String runId) throws IOException {
		String json = Files.readString(path(runId), StandardCharsets.UTF_8);
		Object decoded = new JsonStreamMarshaller().decode(json);
		if (!(decoded instanceof ExecutionState state))
			throw new IOException("Stored document is not a PlateScript execution state: " + runId);
		return state;
	}

	@Override
	public void save(String runId, ExecutionState state) throws IOException {
		Path target = path(runId);
		String json = new JsonStreamMarshaller().encode(Objects.requireNonNull(state));
		Path temporary = Files.createTempFile(directory, "." + runId + "-", ".tmp");
		try {
			Files.writeString(temporary, json, StandardCharsets.UTF_8,
					StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING);
			try (FileChannel channel = FileChannel.open(temporary, StandardOpenOption.WRITE)) {
				channel.force(true);
			}
			Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
		} finally {
			Files.deleteIfExists(temporary);
		}
	}

	private Path path(String runId) {
		if (runId == null || !runId.matches("[A-Za-z0-9][A-Za-z0-9._-]{0,127}"))
			throw new IllegalArgumentException("Invalid run id");
		return directory.resolve(runId + ".json");
	}
}

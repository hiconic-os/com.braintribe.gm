# PlateScript execution kernel

`platescript-model` contains the expression model, named checkpoint and signal definitions, and the execution state. Existing Java type signatures were retained during extraction. `modeled-templates-model` depends on it and continues to own template and output nodes.

`platescript` executes an `ExpressionBlock` or a `PlateProgram` independently of a template. A `PlateProgram` declares its checkpoint and signal catalog; `start(program)` rejects duplicate definitions and undeclared references. The parser for standalone source text is still to be extracted, so source examples below describe the intended notation rather than an available compiler entry point.

Three suspension forms have distinct meanings:

- `checkpoint(Build::compiled)` records a reached program point. `resumeUntil(state, Build::compiled)` stops at its next occurrence, including in a loop; ordinary `resume(state)` passes it. Crossed points are reported in `ExecutionState.crossedCheckpoints`.
- `wait(Signals::approval)` always suspends and expects a value from the outside. `provideInput(state, stopSequence, signal, value)` validates the signal key and its modeled payload type. A payload-free signal returns `Unit`. A wait used as a binding initializer assigns that value to the bound symbol before execution resumes.
- `yield(value)` suspends with an outbound value. The next `resume` continues after it.

The host can call `evaluateDirect` to execute synchronously with callbacks for checkpoints and yields and a synchronous signal provider. Continuation execution uses `start`, `resume`, `resumeUntil`, and `provideInput`. Each stop has a monotonically increasing sequence number to reject stale input. The modeled state holds frames, lexical scopes, bindings, cursors, and the pending input. The host supplies leaf expression evaluation through `ExpressionExpert`.

`ExecutionStateStore` is the storage boundary. `platescript-json-state-store` implements it with one JSON file per run and atomic replacement. A stored waiting state can be loaded in another engine instance and resumed. The store is currently a single-writer facility; distributed concurrency and compare-and-swap remain to be designed.

The kernel currently handles blocks, bindings, variables, `if`, `foreach`, checkpoint, wait and yield. A wait can stand alone or initialize a binding. Suspension nested inside an arbitrary expert expression is not yet supported. The existing template runtime retains its current direct path; connecting it to this kernel requires full language parity and regression tests. No template API was changed by this extraction.

For a process-level demonstration, run `hc compile` and `hc test` in `platescript-test`, then run `bash demo-step.sh` there. The Bash script invokes a fresh JVM for each action and prints the resulting state. Its JSON file lives in a temporary directory unless a directory is passed as the first argument. This is a stepping proof, not yet a build-system launcher.

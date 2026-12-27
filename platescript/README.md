# PlateScript execution kernel

`platescript-model` contains the expression model, named checkpoint and signal definitions, and the execution state. Existing Java type signatures were retained during extraction. `modeled-templates-model` depends on it and continues to own template and output nodes.

`platescript` executes an `ExpressionBlock` or a `PlateProgram` independently of a template. A `PlateProgram` declares its checkpoint and signal catalog; `start(program)` rejects duplicate definitions and undeclared references. `TypedTemplateFactory.parseScript(source)` can compile a PlateScript statement sequence to an `ExpressionBlock` through the existing Java parser. This entry point currently lives in `modeled-templates`; the parser itself still needs to move into the independent language layer.

Three suspension forms have distinct meanings:

- `checkpoint(Build::compiled)` records a reached program point. `resumeUntil(state, Build::compiled)` stops at its next occurrence, including in a loop; ordinary `resume(state)` passes it. Crossed points are reported in `ExecutionState.crossedCheckpoints`.
- `wait(Signals::approval)` always suspends and expects a value from the outside. `provideInput(state, stopSequence, signal, value)` validates the signal key and its modeled payload type. A payload-free signal returns `Unit`. A wait used as a binding initializer assigns that value to the bound symbol before execution resumes.
- `yield(value)` suspends with an outbound value. The next `resume` continues after it.

The host can call `evaluateDirect` to execute synchronously with callbacks for checkpoints and yields and a synchronous signal provider. Continuation execution uses `start`, `resume`, `resumeUntil`, and `provideInput`. Each stop has a monotonically increasing sequence number to reject stale input. The modeled state holds frames, lexical scopes, bindings, cursors, and the pending input. The host supplies leaf expression evaluation through `ExpressionExpert`.

`ExecutionStateStore` is the storage boundary. `platescript-json-state-store` implements it with one JSON file per run and atomic replacement. A stored waiting state can be loaded in another engine instance and resumed. The store is currently a single-writer facility; distributed concurrency and compare-and-swap remain to be designed.

The kernel currently handles blocks, bindings, mutable lexical assignment, `if`, `foreach`, `while`, `repeat`, `switch`, `break`, `continue`, checkpoint, wait and yield. A wait can stand alone or initialize a binding. The same modeled program can run directly or with a persisted continuation state. Suspension nested inside an arbitrary expert expression is not yet supported. The existing template runtime retains its direct evaluation path; connecting it to this kernel still requires a standalone source parser, nested suspension, and regression tests. The template API remains compatible.

## Parity boundary

The TypeScript package `@dev.hiconic/platescript` parses source text and evaluates text and HTML templates directly or asynchronously. Its browser evaluator can await resources inside expressions. Java's isolated kernel accepts modeled programs and delegates leaf expressions to an `ExpressionExpert`. PlateScript's structural syntax recognition and operator vocabulary now live in this independent artifact; the template API exposes a compatibility view of the same operator forms. The Java template parser can supply a modeled block through `parseScript`; the same repeat/assignment source fixture runs in the Java direct and continuation modes and in TypeScript. Semantic binding and expression experts still depend on the template module, so arbitrary source programs cannot yet run unchanged in both standalone engines. Proventem's existing template calls continue through the Java template API.

Language control forms (`if`, `foreach`, `while`, `repeat`, `switch`) return the core `Unit` type. At a `${...}` template boundary, `DiscardOutput` evaluates such a result for its effects and converts it to the template's empty `Neutral` output. This keeps the language result independent of output formats while preserving existing template expressions.

Arithmetic includes `%` at the same precedence as multiplication and division. The modeled `Modulo` descriptor also permits `modulo(left, right)`; Java and TypeScript reject a zero divisor with a reason.

For a process-level demonstration, run `hc compile` and `hc test` in `platescript-test`, then run `bash demo-step.sh` there. The Bash script invokes a fresh JVM for each action and prints the resulting state. Its JSON file lives in a temporary directory unless a directory is passed as the first argument. This is a stepping proof, not yet a build-system launcher.

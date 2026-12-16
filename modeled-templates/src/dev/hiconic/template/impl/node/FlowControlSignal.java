package dev.hiconic.template.impl.node;

/**
 * Internal non-error control-flow signal. It must only be consumed by evaluators
 * whose model type declares the matching flow-control capability.
 */
public final class FlowControlSignal extends RuntimeException {
	private static final long serialVersionUID = 1L;

	public enum Kind { BREAK, CONTINUE }

	private final Kind kind;

	private FlowControlSignal(Kind kind) {
		super(kind.name(), null, false, false);
		this.kind = kind;
	}

	public Kind kind() {
		return kind;
	}

	public static FlowControlSignal breakSignal() {
		return new FlowControlSignal(Kind.BREAK);
	}

	public static FlowControlSignal continueSignal() {
		return new FlowControlSignal(Kind.CONTINUE);
	}
}

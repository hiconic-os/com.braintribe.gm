package dev.hiconic.template.impl.transform;

import dev.hiconic.template.model.core.output.JavaStrEsc;
import dev.hiconic.template.model.core.output.JavaLiteralOutput;

public class JavaLiteralEscaper extends AbstractEscaper<JavaStrEsc, JavaLiteralOutput> {
	public JavaLiteralEscaper() {
		super(JavaLiteralOutput.T);
	}

	@Override
	protected String escape(String input) {
		return EscapeTools.javaLiteral(input);
	}
}

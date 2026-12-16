package dev.hiconic.template.api;

import java.util.Objects;

public final class TemplateParserOptions {
	public static final TemplateParserOptions STRICT =
			new TemplateParserOptions(ParseRecoveryMode.STRICT, "[[TEMPLATE ERROR: ", "]]");
	public static final TemplateParserOptions SUBSTITUTE =
			new TemplateParserOptions(ParseRecoveryMode.SUBSTITUTE, "[[TEMPLATE ERROR: ", "]]");
	public static final TemplateParserOptions SILENCE =
			new TemplateParserOptions(ParseRecoveryMode.SILENCE, "", "");

	private final ParseRecoveryMode recoveryMode;
	private final String errorPrefix;
	private final String errorSuffix;
	private final TemplateSyntaxDialect syntaxDialect;

	public TemplateParserOptions(ParseRecoveryMode recoveryMode, String errorPrefix, String errorSuffix) {
		this(recoveryMode, errorPrefix, errorSuffix, TemplateSyntaxDialect.CLASSIC);
	}

	public TemplateParserOptions(ParseRecoveryMode recoveryMode, String errorPrefix, String errorSuffix,
			TemplateSyntaxDialect syntaxDialect) {
		this.recoveryMode = Objects.requireNonNull(recoveryMode, "recoveryMode");
		this.errorPrefix = Objects.requireNonNull(errorPrefix, "errorPrefix");
		this.errorSuffix = Objects.requireNonNull(errorSuffix, "errorSuffix");
		this.syntaxDialect = Objects.requireNonNull(syntaxDialect, "syntaxDialect");
	}

	public TemplateParserOptions withSyntaxDialect(TemplateSyntaxDialect syntaxDialect) {
		return new TemplateParserOptions(recoveryMode, errorPrefix, errorSuffix, syntaxDialect);
	}

	public TemplateSyntaxDialect syntaxDialect() { return syntaxDialect; }

	public ParseRecoveryMode recoveryMode() {
		return recoveryMode;
	}

	public String errorPrefix() {
		return errorPrefix;
	}

	public String errorSuffix() {
		return errorSuffix;
	}
}

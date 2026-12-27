package dev.hiconic.template.api;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

import com.braintribe.gm.model.reason.Maybe;
import com.braintribe.model.generic.reflection.CollectionType;
import com.braintribe.model.generic.reflection.CustomType;
import com.braintribe.model.generic.reflection.MapType;
import com.braintribe.model.generic.reflection.Model;
import com.braintribe.model.generic.reflection.GenericModelType;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.value.ValueDescriptor;
import com.braintribe.model.meta.GmMetaModel;
import com.braintribe.model.processing.meta.cmd.CmdResolver;
import com.braintribe.model.processing.meta.cmd.CmdResolverImpl;
import com.braintribe.model.processing.meta.oracle.BasicModelOracle;

import dev.hiconic.template.impl.ConfigurableTemplateExpertRegistry;
import dev.hiconic.template.impl.ModeledTemplate;
import dev.hiconic.template.impl.parser.StandardTemplateApiResolver;
import dev.hiconic.template.impl.parser.StandardTemplateParser;
import dev.hiconic.template.impl.html.HtmlDomTemplate;
import dev.hiconic.template.model.core.TemplateNode;
import dev.hiconic.template.model.core.TemplateEvaluationDefaults;
import dev.hiconic.template.model.core.vd.MemberCall;
import dev.hiconic.template.model.core.vd.ExpressionBlock;
import dev.hiconic.template.model.core.instr.EvaluateExpression;
import dev.hiconic.template.model.meta.PlateScriptDefinition;

public final class TypedTemplateFactory<I> {
	private final TemplateFactory factory;
	private final GenericModelType rootType;

	TypedTemplateFactory(TemplateFactory factory, GenericModelType rootType) {
		this.factory = Objects.requireNonNull(factory, "factory");
		this.rootType = Objects.requireNonNull(rootType, "rootType");
	}

	public GenericModelType rootType() {
		return rootType;
	}

	/** The variable under which the input object is visible to parsed expressions. */
	public String rootVariable() {
		return factory.rootVariable();
	}

	/** The evaluation defaults captured by this factory for both text and custom document sinks. */
	public TemplateEvaluationDefaults defaults() {
		return factory.defaults();
	}

	/**
	 * A fresh, fully configured expert registry (a copy) matching this factory's parse configuration.
	 * A custom sink (e.g. the document evaluation context) uses it to dispatch node/VD evaluators and
	 * to register its own sink-specific node evaluators (such as the {@code DocumentNode} evaluator).
	 */
	public ConfigurableTemplateExpertRegistry registry() {
		ConfigurableTemplateExpertRegistry registry = factory.registry();
		registerModeledImplementations(registry, effectiveExpertCmdResolver());
		return registry;
	}

	public Maybe<Template<I>> parse(String source) {
		return parse(new dev.hiconic.template.impl.parser.StringTemplateSource(Objects.requireNonNull(source, "source")));
	}

	/** Compile a PlateScript statement sequence without requiring a surrounding template. */
	public Maybe<ExpressionBlock> parseScript(String source) {
		Maybe<Template<I>> parsed = parse("%{" + Objects.requireNonNull(source, "source") + "}");
		if (parsed.isUnsatisfied()) return Maybe.empty(parsed.whyUnsatisfied());
		if (!(parsed.get().rootNode() instanceof EvaluateExpression node))
			throw new IllegalStateException("A standalone PlateScript source must resolve to one silent expression");
		var expression = EvaluateExpression.expression.property().getVdDirect(node);
		if (!(expression instanceof ExpressionBlock block))
			throw new IllegalStateException("A standalone PlateScript source must resolve to an expression block");
		return Maybe.complete(block);
	}

	/** Parse an HTML document through its DOM so structural loops can use visible steering elements. */
	public Maybe<Template<I>> parseHtml(String source) {
		return parse(HtmlDomTemplate.expand(Objects.requireNonNull(source, "source")));
	}

	/**
	 * Parses from an arbitrary {@link TemplateSource}. The string entry point wraps its argument into
	 * a {@code StringTemplateSource}; a document-oriented front-end (e.g. the Aspose scanner) supplies
	 * its own implementation. The resolver, expert registry and resulting {@link Template} are built
	 * exactly as for the string path &mdash; only the front-end source differs.
	 */
	public Maybe<Template<I>> parse(TemplateSource source) {
		ConfigurableTemplateExpertRegistry registry = registry();
		CmdResolver inputCmdResolver = effectiveInputCmdResolver();
		CmdResolver expertCmdResolver = effectiveExpertCmdResolver();
		StandardTemplateApiResolver resolver = new StandardTemplateApiResolver(
				registry, rootType, factory.rootVariable(), inputCmdResolver, expertCmdResolver,
				factory.templates());
		StandardTemplateParser parser = new StandardTemplateParser(resolver, resolver, factory.options());
		Maybe<TemplateNode> parsed = parser.parse(source);
		if (parsed.isUnsatisfied())
			return Maybe.empty(parsed.whyUnsatisfied());

		Template<I> template = new ModeledTemplate<>(
				parsed.value(), rootType, factory.rootVariable(), registry, factory.allowNoEscape(), factory.defaults(),
				factory.templates());
		return parsed.isIncomplete()
				? Maybe.incomplete(template, parsed.whyUnsatisfied())
				: Maybe.complete(template);
	}

	public Maybe<Template<I>> parse(InputStream input, Charset charset) throws IOException {
		return parse(new String(input.readAllBytes(), charset));
	}

	public Maybe<Template<I>> parse(Reader reader) throws IOException {
		StringBuilder source = new StringBuilder();
		char[] buffer = new char[8192];
		for (int read = reader.read(buffer); read >= 0; read = reader.read(buffer))
			source.append(buffer, 0, read);
		return parse(source.toString());
	}

	public Maybe<Template<I>> parse(InputStream input) throws IOException {
		return parse(input, StandardCharsets.UTF_8);
	}

	public Maybe<Template<I>> parse(Path file, Charset charset) throws IOException {
		return parse(Files.readString(file, charset));
	}

	public Maybe<Template<I>> parse(Path file) throws IOException {
		return parse(file, StandardCharsets.UTF_8);
	}

	public Maybe<Template<I>> parse(File file, Charset charset) throws IOException {
		return parse(file.toPath(), charset);
	}

	public Maybe<Template<I>> parse(File file) throws IOException {
		return parse(file.toPath());
	}

	private CmdResolver effectiveInputCmdResolver() {
		CmdResolver configured = factory.inputCmdResolver();
		if (configured != null)
			return configured;

		GmMetaModel metaModel = effectiveInputMetaModel();
		if (metaModel == null)
			return null;
		return CmdResolverImpl.create(new BasicModelOracle(metaModel)).done();
	}

	private CmdResolver effectiveExpertCmdResolver() {
		CmdResolver configured = factory.expertCmdResolver();
		if (configured != null)
			return configured;

		Model model = TemplateNode.T.getModel();
		if (model == null)
			return null;
		return CmdResolverImpl.create(new BasicModelOracle(model.getMetaModel())).done();
	}

	private GmMetaModel effectiveInputMetaModel() {
		Model model = findModel(rootType);
		return model == null ? null : model.getMetaModel();
	}

	private static Model findModel(GenericModelType type) {
		if (type instanceof CustomType customType)
			return customType.getModel();
		if (type instanceof MapType mapType) {
			Model keyModel = findModel(mapType.getKeyType());
			return keyModel != null ? keyModel : findModel(mapType.getValueType());
		}
		if (type instanceof CollectionType collectionType)
			return findModel(collectionType.getCollectionElementType());
		return null;
	}

	/** Model metadata supplies portable experts without a per-use-case registration call. */
	@SuppressWarnings({ "unchecked", "rawtypes" })
	private static void registerModeledImplementations(ConfigurableTemplateExpertRegistry registry, CmdResolver resolver) {
		if (resolver == null) return;
		resolver.getModelOracle().getTypes().onlyEntities().<EntityType<?>>asTypes().forEach(type -> {
			PlateScriptDefinition definition = resolver.getMetaData().lenient(true).entityType(type)
					.meta(PlateScriptDefinition.T).exclusive();
			if (definition == null) return;
			if (definition.getMember() != null) {
				if (!MemberCall.T.isAssignableFrom(type))
					throw new IllegalArgumentException("PlateScript member must use MemberCall: " + type.getTypeSignature());
				var member = definition.getMember();
				if (member.getSource() == null || member.getSource().isBlank())
					throw new IllegalArgumentException("PlateScript member source is missing for " + type.getTypeSignature());
				registry.registerMemberFunction((EntityType<? extends MemberCall>) type, member);
			} else if (definition.getSource() == null || definition.getSource().isBlank())
				throw new IllegalArgumentException("Portable PlateScript source is missing for " + type.getTypeSignature());
			else if (ValueDescriptor.T.isAssignableFrom(type)) {
				if (definition.getContent() != null)
					registry.registerPlateScriptFunction((EntityType<? extends ValueDescriptor>) type, definition.getSource(), definition.getContent());
				else registry.registerPlateScriptFunction((EntityType<? extends ValueDescriptor>) type, definition.getSource());
			} else if (TemplateNode.T.isAssignableFrom(type)) {
				if (definition.getContent() != null)
					registry.registerPlateScriptInstruction((EntityType<? extends TemplateNode>) type, definition.getSource(), definition.getContent());
				else registry.registerPlateScriptInstruction((EntityType<? extends TemplateNode>) type, definition.getSource());
			}
			else throw new IllegalArgumentException("PlateScript metadata requires an invocation type: " + type.getTypeSignature());
		});
	}
}

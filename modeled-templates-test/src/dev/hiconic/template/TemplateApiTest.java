package dev.hiconic.template;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.io.StringReader;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.Locale;

import org.junit.Test;

import com.braintribe.gm.model.reason.Maybe;
import com.braintribe.gm.model.reason.Reason;
import com.braintribe.gm.model.reason.ReasonException;
import com.braintribe.model.meta.GmMetaModel;
import com.braintribe.model.resource.Resource;
import com.braintribe.model.time.DateOffset;
import com.braintribe.model.time.DateOffsetUnit;
import com.braintribe.model.time.TimeSpan;
import com.braintribe.model.time.TimeUnit;
import com.braintribe.model.processing.meta.cmd.CmdResolverImpl;
import com.braintribe.model.processing.meta.oracle.BasicModelOracle;

import dev.hiconic.template.api.Template;
import dev.hiconic.template.api.TemplateFactories;
import dev.hiconic.template.api.TemplateFactory;
import dev.hiconic.template.api.TemplateSyntaxDialect;
import dev.hiconic.template.api.TemplateDefaults;
import dev.hiconic.template.api.ExpressionFormExpert;
import dev.hiconic.template.impl.parser.StandardExpressionFormSemantics;
import dev.hiconic.template.impl.TemplateTimeOperations;
import dev.hiconic.template.model.core.ExpressionFormDefinition;
import dev.hiconic.template.model.core.DirectiveFormDefinition;
import dev.hiconic.template.model.core.instr.ForEach;
import dev.hiconic.template.model.core.vd.ExpressionBlock;
import dev.hiconic.template.model.core.SequenceNode;
import dev.hiconic.template.model.evaluation.NullPathElement;
import dev.hiconic.template.model.evaluation.PathEvaluationError;
import dev.hiconic.template.model.parse.TemplateParseError;
import dev.hiconic.template.test.model.ConstraintFixture;
import dev.hiconic.template.test.model.TestAddress;
import dev.hiconic.template.test.model.TestPerson;
import dev.hiconic.template.test.model.TestPersonMemberName;
import dev.hiconic.template.test.model.TestPersonMemberRead;
import dev.hiconic.template.test.model.TemplateTestInput;
import dev.hiconic.template.test.model.TemporalTestInput;

public class TemplateApiTest {
	@Test
	public void declaredFunctionsUseTheModernControlFlowInJava() {
		var modern = TemplateFactories.text().syntaxDialect(TemplateSyntaxDialect.MODERN).withRoot(String.class);
		var cases = java.util.Map.of(
				"function run(value: integer): integer { let sum = value; sum = sum + 2; sum; }", "5",
				"function run(value: integer): integer { let sum = 0; foreach (const item of list<integer>[1 2 3]) { sum = sum + item; }; sum; }", "6",
				"function run(value: integer): string { let result = \"\"; if (value > 0) { result = \"positive\"; } else { result = \"other\"; }; result; }", "positive",
				"function run(value: integer): integer { let n = 0; while (n < value) { n = n + 1; }; n; }", "3",
				"function run(value: integer): integer { let n = 0; repeat (value) { n = n + 1; }; n; }", "3",
				"function run(value: integer): string { let result = \"\"; switch (value) { case 1: result = \"one\"; case 3: result = \"three\"; default: result = \"other\"; }; result; }", "three");
		for (var entry : cases.entrySet()) {
			var parsed = modern.parse("%{ " + entry.getKey() + " }${run(3)}");
			assertTrue(parsed.isSatisfied() ? "" : parsed.whyUnsatisfied().stringify(), parsed.isSatisfied());
			assertEquals(entry.getValue(), parsed.get().evaluateToString("ignored"));
		}
	}

	@Test
	public void plateScriptDeclarationsBindVirtualFunctionsMembersAndOperators() {
		var modern = TemplateFactories.text().syntaxDialect(TemplateSyntaxDialect.MODERN).withRoot(String.class);
		var function = modern.parse("%{ function greet(name: string): string { name + \"!\"; } }${greet(\"Ada\")}");
		assertTrue(function.isSatisfied() ? "" : function.whyUnsatisfied().stringify(), function.isSatisfied());
		assertEquals("Ada!", function.get().evaluateToString("ignored"));

		var member = modern.parse("%{ function decorate(this: string, suffix: string): string { this + suffix; } }"
				+ "${\"Ada\".decorate(\"!\")}");
		assertTrue(member.isSatisfied() ? "" : member.whyUnsatisfied().stringify(), member.isSatisfied());
		assertEquals("Ada!", member.get().evaluateToString("ignored"));

		var operator = modern.parse("%{ operator +(this: integer, other: integer): integer { this * other; } }${2 + 3}");
		assertTrue(operator.isSatisfied() ? "" : operator.whyUnsatisfied().stringify(), operator.isSatisfied());
		assertEquals("6", operator.get().evaluateToString("ignored"));
		assertTrue(modern.parse("%{ function greet(name: string): string { name; } }${greet(2)}").isUnsatisfied());
		var indexed = TemplateFactories.text().syntaxDialect(TemplateSyntaxDialect.MODERN).withRoot(TestPerson.T)
				.parse("%{ operator [](this: TestPerson, key: string): string { this.name; } }${input[\"name\"]}");
		assertTrue(indexed.isSatisfied() ? "" : indexed.whyUnsatisfied().stringify(), indexed.isSatisfied());
		var person = TestPerson.T.create();
		person.setName("Ada");
		assertEquals("Ada", indexed.get().evaluateToString(person));
		var local = modern.parse("${{ function local(name: string): string { name; }; local(\"yes\"); }}");
		assertTrue(local.isSatisfied() ? "" : local.whyUnsatisfied().stringify(), local.isSatisfied());
		assertEquals("yes", local.get().evaluateToString("ignored"));
		assertTrue(modern.parse("${{ function local(name: string): string { name; }; local(\"yes\"); }}${local(\"no\")}")
				.isUnsatisfied());
	}

	@Test
	public void modeledBodiesBypassSourceParsingForFunctionsAndTemplateInstructions() {
		var registry = new dev.hiconic.template.impl.ConfigurableTemplateExpertRegistry();
		dev.hiconic.template.impl.StandardTemplateExperts.register(registry);
		var resolver = new dev.hiconic.template.impl.parser.StandardTemplateApiResolver(registry,
				dev.hiconic.template.test.model.TestCompletedDescriptor.T, "input", null);
		resolver.setSyntaxDialect(TemplateSyntaxDialect.MODERN);
		var content = resolver.resolveValue("input.value", null).get().value();
		registry.registerPlateScriptFunction(dev.hiconic.template.test.model.TestCompletedDescriptor.T, content);
		var node = TemplateFactories.text().syntaxDialect(TemplateSyntaxDialect.MODERN)
				.withRoot(dev.hiconic.template.test.model.TestBlockInstruction.T)
				.parse("${input.condition ? \"yes\" : \"no\"}").get().rootNode();
		registry.registerPlateScriptInstruction(dev.hiconic.template.test.model.TestBlockInstruction.T, node);
		var output = new java.io.ByteArrayOutputStream();
		var context = new dev.hiconic.template.impl.RuntimeTemplateEvaluationContext(registry, output,
				StandardCharsets.UTF_8, true);
		var function = dev.hiconic.template.test.model.TestCompletedDescriptor.T.create();
		function.setValue("Ada");
		assertEquals("Ada", context.evaluate(function));
		var instruction = dev.hiconic.template.test.model.TestBlockInstruction.T.create();
		instruction.setCondition(true);
		context.evaluate(instruction);
		assertEquals("yes", output.toString(StandardCharsets.UTF_8));
	}

	@Test
	public void plateScriptBodiesCanImplementModeledFunctionsAndInstructions() {
		var registry = new dev.hiconic.template.impl.ConfigurableTemplateExpertRegistry();
		dev.hiconic.template.impl.StandardTemplateExperts.register(registry);
		registry.registerPlateScriptFunction(dev.hiconic.template.test.model.TestCompletedDescriptor.T, "input.value");
		registry.registerPlateScriptInstruction(dev.hiconic.template.test.model.TestBlockInstruction.T,
				"emit(input.condition ? \"yes\" : \"no\")");
		var output = new java.io.ByteArrayOutputStream();
		var context = new dev.hiconic.template.impl.RuntimeTemplateEvaluationContext(registry, output,
				StandardCharsets.UTF_8, false);
		var function = dev.hiconic.template.test.model.TestCompletedDescriptor.T.create();
		function.setValue("Ada");
		assertEquals("Ada", context.evaluate(function));
		var instruction = dev.hiconic.template.test.model.TestBlockInstruction.T.create();
		instruction.setCondition(true);
		context.evaluate(instruction);
		assertEquals("yes", output.toString(StandardCharsets.UTF_8));
	}

	@Test
	public void plateScriptImplementationMetadataIsDiscoveredFromExpertModel() {
		var oracle = new BasicModelOracle(dev.hiconic.template.test.model.TestCompletedDescriptor.T.getModel().getMetaModel());
		var modeledType = oracle.findEntityTypeOracle(dev.hiconic.template.test.model.TestCompletedDescriptor.T).asGmEntityType();
		var definition = dev.hiconic.template.model.meta.PlateScriptDefinition.T.create();
		definition.setSource("input.value");
		var parserRegistry = new dev.hiconic.template.impl.ConfigurableTemplateExpertRegistry();
		dev.hiconic.template.impl.StandardTemplateExperts.register(parserRegistry);
		var parserResolver = new dev.hiconic.template.impl.parser.StandardTemplateApiResolver(parserRegistry,
				dev.hiconic.template.test.model.TestCompletedDescriptor.T, "input", null);
		parserResolver.setSyntaxDialect(TemplateSyntaxDialect.MODERN);
		definition.setContent(parserResolver.resolveValue("input.value", null).get().value());
		modeledType.getMetaData().add(definition);
		try {
			var resolver = CmdResolverImpl.create(oracle).done();
			var registry = TemplateFactories.text().expertCmdResolver(resolver)
					.withRoot(dev.hiconic.template.test.model.TestPerson.T).registry();
			assertNotNull(registry.findVdEvaluator(dev.hiconic.template.test.model.TestCompletedDescriptor.T));
			assertTrue(registry.plateScriptImplementations().stream().anyMatch(implementation ->
					implementation.invocationType() == dev.hiconic.template.test.model.TestCompletedDescriptor.T
							&& "input.value".equals(implementation.source()) && implementation.content() != null));
			var output = new java.io.ByteArrayOutputStream();
			var context = new dev.hiconic.template.impl.RuntimeTemplateEvaluationContext(registry, output,
					StandardCharsets.UTF_8, false);
			var call = dev.hiconic.template.test.model.TestCompletedDescriptor.T.create();
			call.setValue("Ada");
			assertEquals("Ada", context.evaluate(call));
		} finally {
			modeledType.getMetaData().remove(definition);
		}
	}

	@Test
	public void temporalPropertiesHaveVisibleTypesAndStableFormattingThroughCalculationsAndPipes() {
		var resolver = CmdResolverImpl.create(new BasicModelOracle(TemporalTestInput.T.getModel().getMetaModel())).done();
		var property = TemporalTestInput.T.findProperty("birthday");
		assertNotNull(resolver.getModelOracle().findEntityTypeOracle(TemporalTestInput.T.getTypeSignature()));
		assertFalse(dev.hiconic.template.impl.TemplateTemporalProjection.isTemporal(TemporalTestInput.T));
		var metadata = resolver.getMetaData().lenient(true).entityType(TemporalTestInput.T).property(property);
		assertEquals(dev.hiconic.temporal.model.LocalDate.T,
				dev.hiconic.template.impl.TemplateTemporalProjection.effectiveType(property.getType(), metadata));
		var registry = new dev.hiconic.template.impl.ConfigurableTemplateExpertRegistry();
		dev.hiconic.template.impl.StandardTemplateExperts.register(registry);
		var expressionResolver = new dev.hiconic.template.impl.parser.StandardTemplateApiResolver(registry, TemporalTestInput.T, "input", resolver);
		var pathResult = expressionResolver.resolveValue("input.birthday", null).get();
		assertTrue(pathResult.value().getClass().getName(), pathResult.value() instanceof dev.hiconic.template.model.core.vd.TemplatePropertyPath);
		assertEquals(dev.hiconic.temporal.model.LocalDate.T, pathResult.type());
		var factory = TemplateFactories.text().syntaxDialect(TemplateSyntaxDialect.MODERN)
				.defaults(TemplateDefaults.builder().locale(Locale.GERMANY).zone(ZoneId.of("Europe/Berlin")).build())
				.cmdResolver(resolver)
				.withRoot(TemporalTestInput.T);
		var missingUnit = factory.parse("${input.birthday + TimeSpan{5}}");
		assertTrue(missingUnit.isUnsatisfied());
		assertTrue(missingUnit.whyUnsatisfied().stringify(), missingUnit.whyUnsatisfied().stringify().contains("TimeSpan requires a unit"));
		var unknownUnit = factory.parse("${input.birthday + TimeSpan{5, ::days}}");
		assertTrue(unknownUnit.isUnsatisfied());
		assertTrue(unknownUnit.whyUnsatisfied().stringify(), unknownUnit.whyUnsatisfied().stringify().contains("Unknown constant"));
		var qualifiedUnit = factory.parse("${input.birthday + TimeSpan{5, com.braintribe.model.time.TimeUnit::day}}");
		assertTrue(qualifiedUnit.isSatisfied() ? "" : qualifiedUnit.whyUnsatisfied().stringify(), qualifiedUnit.isSatisfied());
		TemporalTestInput input = TemporalTestInput.T.create();
		input.setBirthday(Date.from(Instant.parse("1982-04-17T00:00:00Z")));
		input.setMeeting(Date.from(Instant.parse("2026-07-10T12:00:00Z")));
		for (String source : java.util.List.of("${input.birthday}",
				"${input.birthday.minus(TimeSpan{5, ::day})}",
				"${input.birthday - TimeSpan{5, ::day}}",
				"${input.birthday | minus(TimeSpan{5, ::day})}")) {
			var parsed = factory.parse(source);
			assertTrue(source + ": " + (parsed.isSatisfied() ? "" : parsed.whyUnsatisfied().stringify()), parsed.isSatisfied());
			if (source.contains("minus")) {
				var root = parsed.get().rootNode();
				var output = (dev.hiconic.template.model.core.OutputNode) (root instanceof SequenceNode sequence ? sequence.getNodes().getFirst() : root);
				var html = (dev.hiconic.template.model.core.vd.UnaryOperation) dev.hiconic.template.model.core.OutputNode.output.property().getVdDirect(output);
				var format = (dev.hiconic.template.model.core.vd.member.TemporalFormat)
						html.entityType().findProperty("operand").getVdDirect(html);
				var receiver = format.entityType().findProperty("receiver").getVdDirect(format);
				assertEquals(source, dev.hiconic.temporal.model.LocalDate.T.getTypeSignature(),
						((dev.hiconic.template.model.core.vd.ExplicitlyTypedDescriptor) receiver).getTypeSignature());
			}
			assertEquals(source, source.equals("${input.birthday}") ? "17.04.1982" : "12.04.1982",
					parsed.get().evaluateToString(input));
		}
		var custom = factory.parse("${input.birthday | minus(TimeSpan{5, ::day}) | format(\"yyyy/MM/dd\")}");
		assertTrue(custom.isSatisfied() ? "" : custom.whyUnsatisfied().stringify(), custom.isSatisfied());
		assertEquals("1982/04/12", custom.get().evaluateToString(input));
		var html = TemplateFactories.html().syntaxDialect(TemplateSyntaxDialect.MODERN)
				.defaults(TemplateDefaults.builder().locale(Locale.GERMANY).zone(ZoneId.of("Europe/Berlin")).build())
				.cmdResolver(resolver).withRoot(TemporalTestInput.T);
		var automatic = html.parse("<p>${input.birthday}</p>");
		assertTrue(automatic.isSatisfied() ? "" : automatic.whyUnsatisfied().stringify(), automatic.isSatisfied());
		assertEquals("<p>17.04.1982</p>", automatic.get().evaluateToString(input));
		var formatted = html.parse("<p>${input.birthday.format(\"yyyy&MM\")}</p>");
		assertTrue(formatted.isSatisfied() ? "" : formatted.whyUnsatisfied().stringify(), formatted.isSatisfied());
		assertEquals("<p>1982&amp;04</p>", formatted.get().evaluateToString(input));
		var defaultMember = html.parse("<p>${input.birthday.format()}</p>");
		assertTrue(defaultMember.isSatisfied() ? "" : defaultMember.whyUnsatisfied().stringify(), defaultMember.isSatisfied());
		assertEquals("<p>17.04.1982</p>", defaultMember.get().evaluateToString(input));
		input.setMeeting(Date.from(Instant.parse("2026-03-29T00:30:00Z")));
		var calendar = factory.parse("${input.meeting.plusCalendar(DateOffset{1, ::day}).format(\"yyyy-MM-dd HH:mm\")}");
		assertTrue(calendar.isSatisfied() ? "" : calendar.whyUnsatisfied().stringify(), calendar.isSatisfied());
		assertEquals("2026-03-30 01:30", calendar.get().evaluateToString(input));
		var exact = factory.parse("${input.meeting.plus(TimeSpan{1, ::day}).format(\"yyyy-MM-dd HH:mm\")}");
		assertTrue(exact.isSatisfied() ? "" : exact.whyUnsatisfied().stringify(), exact.isSatisfied());
		assertEquals("2026-03-30 02:30", exact.get().evaluateToString(input));
	}
	@Test
	public void modernPropertyPathsAllowWhitespaceAroundAccessOperators() {
		var factory = TemplateFactories.text().syntaxDialect(TemplateSyntaxDialect.MODERN).withRoot(TestPerson.T);
		TestPerson person = TestPerson.T.create();
		person.setName("Ada");
		for (String expression : java.util.List.of("${input.name}", "${input. name}",
				"${input . name}", "${input.\nname}", "${input ?. name}")) {
			var parsed = factory.parse(expression);
			assertTrue(expression + ": " + (parsed.isSatisfied() ? "" : parsed.whyUnsatisfied().stringify()), parsed.isSatisfied());
			assertEquals(expression, "Ada", parsed.get().evaluateToString(person));
		}
		assertTrue(factory.parse("${input. noSuchProperty}").isUnsatisfied());
	}

	@Test
	public void resourceDataUrlEmbedsContentInHtmlAndRejectsBadMimeType() {
		var factory = TemplateFactories.html().syntaxDialect(TemplateSyntaxDialect.MODERN).withRoot(TemplateTestInput.T);
		var parsed = factory.parse("<img src=\"${input.logo.dataUrl()}\">");
		assertTrue(parsed.isSatisfied() ? "" : parsed.whyUnsatisfied().stringify(), parsed.isSatisfied());
		Resource logo = Resource.createTransient(() -> new ByteArrayInputStream("png".getBytes(StandardCharsets.UTF_8)));
		logo.setMimeType("image/png");
		TemplateTestInput input = TemplateTestInput.T.create();
		input.setLogo(logo);
		assertEquals("<img src=\"data:image/png;base64,cG5n\">", parsed.get().evaluateToString(input));
	}

	@Test
	public void dateSuffixWorksAsPositionalFunctionArgument() {
		var parsed = TemplateFactories.text().syntaxDialect(TemplateSyntaxDialect.MODERN)
				.withRoot(TemplateTestInput.T).parse("${formatDate(\"2026-07-10\"d, \"yyyy-MM-dd\")}");
		assertTrue(parsed.isSatisfied() ? "" : parsed.whyUnsatisfied().stringify(), parsed.isSatisfied());
		assertEquals("2026-07-10", parsed.get().evaluateToString(TemplateTestInput.T.create()));
	}

	@Test
	public void exactDateArithmeticAndTimeSpanAddition() {
		var factory = TemplateFactories.text().syntaxDialect(TemplateSyntaxDialect.MODERN).withRoot(TemplateTestInput.T);
		var added = factory.parse("${formatDate(\"2026-03-29T00:30:00Z\"d + TimeSpan{value: 2, unit: ::hour} + TimeSpan{value: 30, unit: ::minute}, \"yyyy-MM-dd HH:mm\", zone: \"Europe/Berlin\")}");
		assertTrue(added.isSatisfied() ? "" : added.whyUnsatisfied().stringify(), added.isSatisfied());
		assertEquals("2026-03-29 05:00", added.get().evaluateToString(TemplateTestInput.T.create()));
		var difference = factory.parse("${{ const diff = \"2026-03-29T03:00:00Z\"d - \"2026-03-29T00:30:00Z\"d; diff.value; }}");
		assertTrue(difference.isSatisfied() ? "" : difference.whyUnsatisfied().stringify(), difference.isSatisfied());
		assertEquals("9,000,000", difference.get().evaluateToString(TemplateTestInput.T.create()));
	}

	@Test
	public void calendarDayDiffersFromTwentyFourHoursAcrossDst() {
		var factory = TemplateFactories.text().syntaxDialect(TemplateSyntaxDialect.MODERN).withRoot(TemplateTestInput.T);
		var exact = factory.parse("${formatDate(\"2026-03-29T00:30:00Z\"d.plus(TimeSpan{value: 1, unit: ::day}), \"yyyy-MM-dd HH:mm\", zone: \"Europe/Berlin\")}");
		var calendar = factory.parse("${formatDate(\"2026-03-29T00:30:00Z\"d.plusCalendar(DateOffset{value: 1, offset: ::day}, \"Europe/Berlin\"), \"yyyy-MM-dd HH:mm\", zone: \"Europe/Berlin\")}");
		assertTrue(exact.isSatisfied() ? "" : exact.whyUnsatisfied().stringify(), exact.isSatisfied());
		assertTrue(calendar.isSatisfied() ? "" : calendar.whyUnsatisfied().stringify(), calendar.isSatisfied());
		assertEquals("2026-03-30 02:30", exact.get().evaluateToString(TemplateTestInput.T.create()));
		assertEquals("2026-03-30 01:30", calendar.get().evaluateToString(TemplateTestInput.T.create()));
	}

	@Test
	public void positionalTimeSpanAndCalendarOffsetsStayTyped() {
		var factory = TemplateFactories.text().syntaxDialect(TemplateSyntaxDialect.MODERN).withRoot(TemplateTestInput.T);
		var sum = factory.parse("${{ const span = TimeSpan{2, ::hour} + TimeSpan{30, ::minute}; span.value; }}");
		assertTrue(sum.isSatisfied() ? "" : sum.whyUnsatisfied().stringify(), sum.isSatisfied());
		assertEquals("150", sum.get().evaluateToString(TemplateTestInput.T.create()));
		var month = factory.parse("${formatDate(\"2026-01-31\"d.plusCalendar(DateOffset{1, ::month}, \"UTC\"), \"yyyy-MM-dd\", zone: \"UTC\")}");
		assertTrue(month.isSatisfied() ? "" : month.whyUnsatisfied().stringify(), month.isSatisfied());
		assertEquals("2026-02-28", month.get().evaluateToString(TemplateTestInput.T.create()));
		var back = factory.parse("${formatDate(\"2024-02-29\"d.minusCalendar(DateOffset{1, ::year}, \"UTC\"), \"yyyy-MM-dd\", zone: \"UTC\")}");
		assertTrue(back.isSatisfied() ? "" : back.whyUnsatisfied().stringify(), back.isSatisfied());
		assertEquals("2023-02-28", back.get().evaluateToString(TemplateTestInput.T.create()));
		var spanDifference = factory.parse("${{ const span = TimeSpan{2, ::hour} - TimeSpan{30, ::minute}; span.value; }}");
		assertTrue(spanDifference.isSatisfied() ? "" : spanDifference.whyUnsatisfied().stringify(), spanDifference.isSatisfied());
		assertEquals("90", spanDifference.get().evaluateToString(TemplateTestInput.T.create()));
		var dateMinusSpan = factory.parse("${formatDate(\"2026-03-29T00:30:00Z\"d - TimeSpan{30, ::minute}, \"yyyy-MM-dd HH:mm\", zone: \"Europe/Berlin\")}");
		assertTrue(dateMinusSpan.isSatisfied() ? "" : dateMinusSpan.whyUnsatisfied().stringify(), dateMinusSpan.isSatisfied());
		assertEquals("2026-03-29 01:00", dateMinusSpan.get().evaluateToString(TemplateTestInput.T.create()));
		var dateMinusMember = factory.parse("${formatDate(\"2026-03-29T00:30:00Z\"d.minus(TimeSpan{30, ::minute}), \"yyyy-MM-dd HH:mm\", zone: \"Europe/Berlin\")}");
		assertTrue(dateMinusMember.isSatisfied() ? "" : dateMinusMember.whyUnsatisfied().stringify(), dateMinusMember.isSatisfied());
		assertEquals("2026-03-29 01:00", dateMinusMember.get().evaluateToString(TemplateTestInput.T.create()));
		var dateDifferenceMember = factory.parse("${{ const span = \"2026-03-29T03:00:00Z\"d.difference(\"2026-03-29T00:30:00Z\"d); span.value; }}");
		assertTrue(dateDifferenceMember.isSatisfied() ? "" : dateDifferenceMember.whyUnsatisfied().stringify(), dateDifferenceMember.isSatisfied());
		assertEquals("9,000,000", dateDifferenceMember.get().evaluateToString(TemplateTestInput.T.create()));
	}

	@Test
	public void temporalErrorsStayReasoned() {
		assertTrue(TemplateTimeOperations.shift(new Date(0), TimeSpan.create(1, TimeUnit.microSecond), false).isUnsatisfied());
		DateOffset day = DateOffset.T.create();
		day.setValue(1);
		day.setOffset(DateOffsetUnit.day);
		assertTrue(TemplateTimeOperations.calendarShift(new Date(0), day, "invalid/zone", false).isUnsatisfied());
	}
	@Test
	public void modeledMemberFunctionsBindReceiverAndCollectionTypeVariables() {
		var modern = TemplateFactories.text().syntaxDialect(TemplateSyntaxDialect.MODERN).withRoot(TestPerson.T);
		var text = modern.parse("${input.name.length()} / ${input.name.contains(\"Ada\") ? \"yes\" : \"no\"}");
		assertTrue(text.isSatisfied() ? "" : text.whyUnsatisfied().stringify(), text.isSatisfied());
		TestPerson person = TestPerson.T.create(); person.setName("Ada");
		assertEquals("3 / yes", text.get().evaluateToString(person));
		assertEquals("yes", modern.parse("${input.name.contains(text: \"Ada\") ? \"yes\" : \"no\"}").get()
				.evaluateToString(person));
		var list = modern.parse("${let values: list<string> = [\"one\"]; values.add(\"two\"); values.get(1)}");
		assertTrue(list.isSatisfied() ? "" : list.whyUnsatisfied().stringify(), list.isSatisfied());
		assertEquals("two", list.get().evaluateToString(person));
		assertEquals("one", modern.parse("${let values: list<string> = [\"one\"]; values.insert(0, \"zero\"); values.remove(\"zero\"); values[0]}")
				.get().evaluateToString(person));
		var map = modern.parse("${let values: map<string, integer> = {\"one\": 1}; values.put(\"two\", 2); values.get(\"two\")}");
		assertTrue(map.isSatisfied() ? "" : map.whyUnsatisfied().stringify(), map.isSatisfied());
		assertEquals("2", map.get().evaluateToString(person));
		var indexedList = modern.parse("${let values: list<string> = [\"one\"]; values[0] = \"two\"; values[0]}");
		assertTrue(indexedList.isSatisfied() ? "" : indexedList.whyUnsatisfied().stringify(), indexedList.isSatisfied());
		assertEquals("two", indexedList.get().evaluateToString(person));
		var indexedMap = modern.parse("${let values: map<string, integer> = {}; values[\"one\"] = 7; values[\"one\"]}");
		assertTrue(indexedMap.isSatisfied() ? "" : indexedMap.whyUnsatisfied().stringify(), indexedMap.isSatisfied());
		assertEquals("7", indexedMap.get().evaluateToString(person));
		assertEquals("2", modern.parse("${let n = -2; n.abs()}").get().evaluateToString(person));
		assertEquals("2", modern.parse("${let labels: set<string> = [\"one\"]; labels.add(\"two\"); labels.size()}").get().evaluateToString(person));
		assertTrue(modern.parse("${size(input.tags)}").isUnsatisfied());
		assertTrue(modern.parse("${(append input.tags \"x\")}").isUnsatisfied());
		assertTrue(modern.parse("${contains(input.tags, \"x\")}").isUnsatisfied());
		assertTrue(modern.parse("${listAdd(input.tags, \"x\")}").isUnsatisfied());
		assertFalse(modern.registry().valueDescriptorTypes().contains(dev.hiconic.template.model.core.vd.member.ListAdd.T));
		assertTrue(modern.parse("${input.name.contains(1)}").isUnsatisfied());
		assertTrue(modern.parse("${input.name.contains()}").isUnsatisfied());
		assertTrue(modern.parse("${let values: list<string> = [\"one\"]; values[0] = 3}").isUnsatisfied());
		var custom = TemplateFactories.text().syntaxDialect(TemplateSyntaxDialect.MODERN)
				.configure(registry -> {
					var definition = dev.hiconic.template.model.core.MemberFunctionDefinition.T.create();
					definition.setFunctionId("test.person.name"); definition.setName("name");
					definition.setReceiverType(dev.hiconic.template.api.MemberFunctionTypes.exact(TestPerson.T.getTypeSignature()));
					definition.setResultType(dev.hiconic.template.api.MemberFunctionTypes.exact("string"));
					definition.setParameters(java.util.List.of());
					definition.setReceiverProperty("receiver");
					definition.setSource("invalid source that must not be parsed");
					var bodyResolver = new dev.hiconic.template.impl.parser.StandardTemplateApiResolver(
							(dev.hiconic.template.impl.ConfigurableTemplateExpertRegistry) registry,
							TestPersonMemberName.T, "input", null);
					bodyResolver.setSyntaxDialect(TemplateSyntaxDialect.MODERN);
					definition.setContent(bodyResolver.resolveValue("\"person:\" + input.receiver.name", null).get().value());
					registry.registerMemberFunction(TestPersonMemberName.T, definition);
					var read = dev.hiconic.template.model.core.MemberFunctionDefinition.T.create();
					read.setFunctionId("test.person.index.read"); read.setName("get"); read.setOperator("[]");
					read.setReceiverType(dev.hiconic.template.api.MemberFunctionTypes.exact(TestPerson.T.getTypeSignature()));
					read.setResultType(dev.hiconic.template.api.MemberFunctionTypes.exact("string"));
					var key = dev.hiconic.template.model.core.MemberFunctionParameter.T.create();
					key.setName("key"); key.setPropertyName("key"); key.setType(dev.hiconic.template.api.MemberFunctionTypes.exact("string"));
					read.setParameters(java.util.List.of(key));
					read.setReceiverProperty("receiver"); read.setOperatorProperties(java.util.List.of("key"));
					read.setSource("input.key == \"name\" ? input.receiver.name : \"\"");
					registry.registerMemberFunction(TestPersonMemberRead.T, read);
				}).withRoot(TestPerson.T);
		assertEquals("person:Ada / Ada", custom.parse("${input.name()} / ${input.name}").get().evaluateToString(person));
		assertEquals("Ada", custom.parse("${input[\"name\"]}").get().evaluateToString(person));
	}
	@Test
	public void modernTypedLiteralsUseTheExistingModelTypes() {
		var modern = TemplateFactories.text().syntaxDialect(TemplateSyntaxDialect.MODERN).withRoot(TestPerson.T);
		var inferred = modern.parse("${const person: TestPerson = { name: \"Ada\", address: { city: \"Berlin\" }, tags: [\"one\", \"two\"] }; person.address.city}");
		assertTrue(inferred.isSatisfied() ? "" : inferred.whyUnsatisfied().stringify(), inferred.isSatisfied());
		assertEquals("Berlin", inferred.get().evaluateToString(TestPerson.T.create()));

		var explicit = modern.parse("${const person = TestPerson { name: \"Ada\", address: TestAddress { city: \"Berlin\" } }; person.name}");
		assertTrue(explicit.isSatisfied() ? "" : explicit.whyUnsatisfied().stringify(), explicit.isSatisfied());
		assertEquals("Ada", explicit.get().evaluateToString(TestPerson.T.create()));

		var collections = modern.parse("${const labels: list<string> = [\"one\", \"two\"]; labels[1]}");
		assertTrue(collections.isSatisfied() ? "" : collections.whyUnsatisfied().stringify(), collections.isSatisfied());
		assertEquals("two", collections.get().evaluateToString(TestPerson.T.create()));
		var map = modern.parse("${const prices: map<string, integer> = { \"book\": 12, \"pen\": 3 }; prices[\"pen\"]}");
		assertTrue(map.isSatisfied() ? "" : map.whyUnsatisfied().stringify(), map.isSatisfied());
		assertEquals("3", map.get().evaluateToString(TestPerson.T.create()));
		var scopedMap = modern.parse("${const prices: map<string, integer> = { \"book\": 12 }; prices[\"book\"]}");
		assertTrue(scopedMap.isSatisfied() ? "" : scopedMap.whyUnsatisfied().stringify(), scopedMap.isSatisfied());
		assertEquals("12", scopedMap.get().evaluateToString(TestPerson.T.create()));
		var set = modern.parse("${const labels: set<string> = [\"new\", \"reviewed\"]; \"ok\"}");
		assertTrue(set.isSatisfied() ? "" : set.whyUnsatisfied().stringify(), set.isSatisfied());
		assertEquals("ok", set.get().evaluateToString(TestPerson.T.create()));
		assertTrue(modern.parse("${const person: TestPerson = { name: 7 }; person.name}").isUnsatisfied());
	}

	@Test
	public void modernFunctionCallsShareTheClassicModelAndKeepThePipe() {
		var classic = TemplateFactories.text().withRoot(String.class);
		var modern = TemplateFactories.text().syntaxDialect(TemplateSyntaxDialect.MODERN).withRoot(String.class);
		var legacy = classic.parse("${(add 2 (add 1 2))}");
		var contemporary = modern.parse("${add(2, add(1, 2))}");
		assertTrue(contemporary.isSatisfied() ? "" : contemporary.whyUnsatisfied().stringify(), contemporary.isSatisfied());
		assertEquals(legacy.get().rootNode().entityType(), contemporary.get().rootNode().entityType());
		assertEquals("5", contemporary.get().evaluateToString("ignored"));
		assertEquals("5", modern.parse("${2 | add(3)}").get().evaluateToString("ignored"));
		assertEquals("5", modern.parse("${add(left: 2, right: 3)}").get().evaluateToString("ignored"));
		assertEquals("ignored", modern.parse("${input}").get().evaluateToString("ignored"));
		assertTrue(classic.parse("${add(2, 3)}").isUnsatisfied());
	}

	@Test
	public void modernOperatorsBlocksAndControlForms() {
		var modern = TemplateFactories.text().syntaxDialect(TemplateSyntaxDialect.MODERN).withRoot(String.class);
		assertEquals("7", modern.parse("${1 + 2 * 3}").get().evaluateToString("ignored"));
		assertEquals("Hello world", modern.parse("${\"Hello \" + \"world\"}").get().evaluateToString("ignored"));
		assertEquals("Items: 3", modern.parse("${\"Items: \" + 3}").get().evaluateToString("ignored"));
		assertEquals("world!", modern.parse("${input + \"!\"}").get().evaluateToString("world"));
		assertEquals("Hello Ada", modern.parse("${concat(\"Hello\", \" \", \"Ada\")}").get().evaluateToString("ignored"));
		assertTrue(modern.parse("${\"items: \" + list<string>[\"a\"]}").isUnsatisfied());
		assertEquals("9", modern.parse("${(1 + 2) * 3}").get().evaluateToString("ignored"));
		assertEquals("true", modern.parse("${(2 > 1) && (3 < 4) ? \"true\" : \"false\"}").get().evaluateToString("ignored"));
		assertEquals("false", modern.parse("${!true ? \"true\" : \"false\"}").get().evaluateToString("ignored"));
		assertEquals("3", modern.parse("${false ? 2 : 3}").get().evaluateToString("ignored"));
		assertTrue(modern.parse("${if(false, 2, 3)}").isUnsatisfied());
		assertEquals("x", modern.parse("${if (true) { emit(\"x\"); }}").get().evaluateToString("ignored"));
		assertEquals("x", modern.parse("%{ if (true) { emit(\"x\"); } }").get().evaluateToString("ignored"));
		assertEquals("b", modern.parse("${true ? (false ? \"a\" : \"b\") : \"c\"}").get().evaluateToString("ignored"));
		assertEquals("b", modern.parse("${true ? false ? \"a\" : \"b\" : \"c\"}").get().evaluateToString("ignored"));
		assertEquals("5", modern.parse("${let n = 2; n + 3;}").get().evaluateToString("ignored"));
		assertEquals("5", modern.parse("${const n = 2; n + 3;}").get().evaluateToString("ignored"));
		assertEquals("5", modern.parse("${const n = 2; n + 3}").get().evaluateToString("ignored"));
		assertEquals("a;b", modern.parse("${\"a;b\"}").get().evaluateToString("ignored"));
		assertTrue(modern.parse("${const n = 2; n}${n}").isUnsatisfied());
		assertEquals("Hello", modern.parse("%(var(message, string, value: \"Hello\"))${message}").get()
				.evaluateToString("ignored"));
		assertEquals("Hello", modern.parse("%(const message = \"Hello\")${message}").get()
				.evaluateToString("ignored"));
		assertEquals("Other", modern.parse("%(let message: string = \"Hello\")%{message = \"Other\";}${message}")
				.get().evaluateToString("ignored"));
		assertTrue(modern.parse("%(const message = \"Hello\")%{message = \"Other\";}").isUnsatisfied());
		assertTrue(modern.parse("%(const message = \"Hello\")%(const message = \"Other\")").isUnsatisfied());
		assertTrue(modern.parse("%{ let message = \"Hello\"; }${message}").isUnsatisfied());
		assertEquals("yes", modern.parse("%(if(true))yes%(else)no%(end)").get().evaluateToString("ignored"));
		assertEquals("AdaGrace", modern.parse("%(forEach(list<string>[\"Ada\", \"Grace\"], name))${name}%(end)")
				.get().evaluateToString("ignored"));
		assertEquals("AdaGrace", modern.parse("%(forEach(const name in list<string>[\"Ada\", \"Grace\"]))${name}%(end)")
				.get().evaluateToString("ignored"));
		assertEquals("AdaGrace", modern.parse("%(foreach (const name of list<string>[\"Ada\", \"Grace\"]))${name}%(end)")
				.get().evaluateToString("ignored"));
		assertTrue(modern.parse("%(foreach (const name in list<string>[\"Ada\"]))${name}%(end)").isUnsatisfied());
		assertEquals("a1", modern.parse("%(const items: map<string,integer> = {\"a\": 1})%(forEachEntry(items, key: key, value: value))${key}${value}%(end)")
				.get().evaluateToString("ignored"));
		assertEquals("<b>Ada</b>", modern.parse("%(declareInstruction(greet, {name string}))<b>${name}</b>%(end)%(greet(\"Ada\"))")
				.get().evaluateToString("ignored"));
		assertEquals("01", modern.parse("%(repeat(2, index))${index}%(end)").get().evaluateToString("ignored"));
		assertEquals("two", modern.parse("%(switch(2))%(case(1))one%(case(2))two%(default)other%(end)")
				.get().evaluateToString("ignored"));
		assertTrue(modern.parse("${const n = 2; n = 3; n}").isUnsatisfied());
		assertEquals("xx", modern.parse("%{ repeat(2) { emit(\"x\"); } }").get().evaluateToString("ignored"));
		assertEquals("yes", modern.parse("%{ if (true) { emit(\"yes\"); } else { emit(\"no\"); } }").get().evaluateToString("ignored"));
		assertEquals("two", modern.parse("%{ switch (2) { case 1: emit(\"one\"); case 2: emit(\"two\"); default: emit(\"other\"); } }").get().evaluateToString("ignored"));
		assertTrue(TemplateFactories.text().withRoot(String.class).parse("%{ emit(\"x\"); }").isUnsatisfied());
		var sequence = TemplateFactories.text().syntaxDialect(TemplateSyntaxDialect.MODERN)
				.withRootType(com.braintribe.model.generic.GMF.getTypeReflection().getListType(
						com.braintribe.model.generic.reflection.SimpleTypes.TYPE_STRING));
		assertEquals("ab", sequence.parse("%{ foreach (item of input) { emit(item); } }").get()
				.evaluateToString(java.util.List.of("a", "b")));
		assertEquals("[a][b]", sequence.parse("%{ foreach (item of input) { let label = item; emit(\"[\"); emit(label); emit(\"]\"); } }").get()
				.evaluateToString(java.util.List.of("a", "b")));
		assertEquals("[a][b]", sequence.parse("%{ foreach (item of input) { const label = item; emit(\"[\"); emit(label); emit(\"]\"); } }").get()
				.evaluateToString(java.util.List.of("a", "b")));
		assertEquals("ab", sequence.parse("%{ foreach (const item of input) { emit(item); } }").get()
				.evaluateToString(java.util.List.of("a", "b")));
		assertEquals("Ada Grace ", sequence.parse("%{ foreach (const word of list<string>[\"Ada\" \"Grace\"]) { emit(word + \" \" ); } }").get()
				.evaluateToString(java.util.List.of("a", "b")));
		assertEquals("xx", sequence.parse("%{ foreach (let item of input) { item = \"x\"; emit(item); } }").get()
				.evaluateToString(java.util.List.of("a", "b")));
		assertTrue(sequence.parse("%{ foreach (const item of input) { item = \"changed\"; } }").isUnsatisfied());
		assertEquals("ab", sequence.parse("%(for-each input item)${item}%(end)").get()
				.evaluateToString(java.util.List.of("a", "b")));
		assertEquals("ab", sequence.parse("%(forEach input item)${item}%(end)").get()
				.evaluateToString(java.util.List.of("a", "b")));
		assertEquals("ab", sequence.parse("%(forEach(input, item))${item}%(end)").get()
				.evaluateToString(java.util.List.of("a", "b")));
		assertEquals("ab", sequence.parse("%{ forEach(input, item, emit(item)); }").get()
				.evaluateToString(java.util.List.of("a", "b")));
		var htmlSequence = TemplateFactories.html().syntaxDialect(TemplateSyntaxDialect.MODERN)
				.withRootType(com.braintribe.model.generic.GMF.getTypeReflection().getListType(
						com.braintribe.model.generic.reflection.SimpleTypes.TYPE_STRING));
		var instructionHtml = htmlSequence.parseHtml("<ul><li>%(forEach(input, item))</li><li>${item}</li><li>%(end)</li></ul>");
		assertTrue(instructionHtml.isSatisfied() ? "" : instructionHtml.whyUnsatisfied().stringify(), instructionHtml.isSatisfied());
		assertEquals("<ul><li>a</li><li>b</li></ul>", instructionHtml.get().evaluateToString(java.util.List.of("a", "b")));
		var modernHtml = TemplateFactories.html().syntaxDialect(TemplateSyntaxDialect.MODERN).withRoot(String.class);
		var htmlSource = "<article><p>${const n = 2; n + 3;}</p><p>%{ if (true) { emit(\"ready\"); } }</p></article>";
		var parsedHtml = modernHtml.parse(htmlSource);
		assertTrue(parsedHtml.isSatisfied() ? "" : parsedHtml.whyUnsatisfied().stringify(), parsedHtml.isSatisfied());
		assertEquals("<article><p>5</p><p>ready</p></article>", parsedHtml.get().evaluateToString("ignored"));
		var exampleHtml = modernHtml.parse("<article><p>Names: %{ foreach (const word of list<string>[\"Ada\" \"Grace\"]) { emit(word + \" \" ); } }</p></article>");
		assertTrue(exampleHtml.isSatisfied() ? "" : exampleHtml.whyUnsatisfied().stringify(), exampleHtml.isSatisfied());
		assertEquals("<article><p>Names: Ada Grace </p></article>", exampleHtml.get().evaluateToString("ignored"));
		var decimal = TemplateFactories.text().syntaxDialect(TemplateSyntaxDialect.MODERN)
				.withRoot(java.math.BigDecimal.class).parse("${input > 20 ? \"High value\" : \"Standard\"}");
		assertTrue(decimal.isSatisfied() ? "" : decimal.whyUnsatisfied().stringify(), decimal.isSatisfied());
		assertEquals("High value", decimal.get().evaluateToString(new java.math.BigDecimal("23.00")));
	}

	@Test
	public void registeredDirectiveCanOpenAndBindABlockWithoutParserChanges() {
		DirectiveFormDefinition form = DirectiveFormDefinition.T.create();
		form.setName("iterate");
		form.setDescriptorType(ForEach.T.getTypeSignature());
		form.setBlockStart(true);
		var factory = TemplateFactories.text().configure(registry -> registry.registerDirectiveForm(form))
				.withRoot(TemplateTestInput.T);
		TemplateTestInput input = TemplateTestInput.T.create();
		TestPerson ada = TestPerson.T.create();
		ada.setName("Ada");
		input.setPersons(java.util.List.of(ada));
		Maybe<Template<TemplateTestInput>> result = factory.parse("%(iterate input.persons person)${person.name}%(end)");
		assertTrue(result.isSatisfied() ? "" : result.whyUnsatisfied().stringify(), result.isSatisfied());
		assertEquals("Ada", result.get().evaluateToString(input));
	}

	@Test
	public void expressionFormCatalogCarriesScopeAndBindingSemantics() {
		var forms = StandardExpressionFormSemantics.standardDefinitions().stream()
				.collect(java.util.stream.Collectors.toMap(form -> form.getName(), form -> form));
		assertTrue(forms.get("block").getOpensScope());
		assertTrue(forms.get("block").getAllowsDeclarations());
		assertEquals("remainder", forms.get("let").getBinding().getLifetime());
		assertEquals(Integer.valueOf(0), forms.get("let").getBinding().getNameArgument());
		assertTrue(forms.get("for-each").getAllowsBreak());
		assertEquals("body", forms.get("for-each").getBinding().getLifetime());
		assertEquals(Integer.valueOf(1), forms.get("for-each").getBinding().getNameArgument());
		assertEquals("element", forms.get("map").getBinding().getTypeProjection());
	}

	@Test
	public void registeredFormCanOpenADeclarationScopeWithoutParserChanges() {
		ExpressionFormDefinition form = ExpressionFormDefinition.T.create();
		form.setName("scope-example");
		form.setDescriptorType(ExpressionBlock.T.getTypeSignature());
		form.setOpensScope(true);
		form.setAllowsDeclarations(true);
		var factory = TemplateFactories.text().configure(registry -> registry.registerExpressionForm(form, (source, context) -> {
			String body = source.substring("(scope-example".length(), source.length() - 1).trim();
			int firstEnd = body.indexOf(')') + 1;
			context.enterScope(form);
			try {
				Maybe<ExpressionFormExpert.Result> first = context.parseValue(body.substring(0, firstEnd));
				if (first.isUnsatisfied()) return first;
				Maybe<ExpressionFormExpert.Result> last = context.parseValue(body.substring(firstEnd).trim());
				if (last.isUnsatisfied()) return last;
				ExpressionBlock block = ExpressionBlock.T.create();
				block.setExpressions(java.util.List.of(first.get().value(), last.get().value()));
				block.setTypeSignature(last.get().type().getTypeSignature());
				return Maybe.complete(new ExpressionFormExpert.Result(block, last.get().type()));
			} finally {
				context.exitScope();
			}
		})).withRoot(String.class);
		Maybe<Template<String>> result = factory.parse("${(scope-example (let n 2) (add n 3))}");
		assertTrue(result.isSatisfied() ? "" : result.whyUnsatisfied().stringify(), result.isSatisfied());
		assertEquals("5", result.get().evaluateToString("ignored"));
		assertTrue(factory.parse("${(scope-example (let n 2) n)}${n}").isUnsatisfied());
	}

	@Test
	public void emitUsesTheActiveSinkWithoutProducingAnotherValue() {
		var text = TemplateFactories.text().withRoot(String.class);
		Maybe<Template<String>> nested = text.parse("${((emit \"A\") \"B\")}");
		assertTrue(nested.isSatisfied() ? "" : nested.whyUnsatisfied().stringify(), nested.isSatisfied());
		assertEquals("AB", nested.get().evaluateToString("ignored"));
		assertEquals("AA", text.parse("${(repeat 2 (emit \"A\"))}").get().evaluateToString("ignored"));
		assertEquals("A", text.parse("${(if true (emit \"A\") (emit \"B\"))}").get().evaluateToString("ignored"));
		assertTrue(text.parse("${(concat (emit \"A\") \"B\")}").isUnsatisfied());
		var html = TemplateFactories.html().withRoot(String.class);
		assertEquals("before&lt;x&gt;after", html.parse("before%((emit \"<x>\"))after")
				.get().evaluateToString("ignored"));
	}

	@Test
	public void expressionBlockBindsLocallyAndReturnsLastValue() {
		var factory = TemplateFactories.text().withRoot(String.class);
		Maybe<Template<String>> result = factory.parse("${((let amount 2) (add amount 3))}");
		assertTrue(result.isSatisfied() ? "" : result.whyUnsatisfied().stringify(), result.isSatisfied());
		assertEquals("5", result.get().evaluateToString("ignored"));
		assertTrue(factory.parse("${((let amount 2) amount)}${amount}").isUnsatisfied());
		Maybe<Template<String>> silent = factory.parse("before%((let amount 2) (add amount 3))after");
		assertTrue(silent.isSatisfied() ? "" : silent.whyUnsatisfied().stringify(), silent.isSatisfied());
		assertEquals("beforeafter", silent.get().evaluateToString("ignored"));
	}

	@Test
	public void expressionConditionalEvaluatesOnlyItsSelectedBranch() {
		var factory = TemplateFactories.text().withRoot(String.class);
		Maybe<Template<String>> result = factory.parse("${(if true \"yes\" \"no\")}");
		assertTrue(result.isSatisfied() ? "" : result.whyUnsatisfied().stringify(), result.isSatisfied());
		assertEquals("yes", result.get().evaluateToString("ignored"));
		assertTrue(factory.parse("${(if true input.missing \"no\")}").isUnsatisfied());
		assertTrue(factory.parse("${(if true \"yes\" input.missing)}").isUnsatisfied());
	}

	@Test
	public void expressionForEachBindsItsElementAndReturnsResults() {
		var factory = TemplateFactories.text().withRoot(TemplateTestInput.T);
		Maybe<Template<TemplateTestInput>> result = factory.parse(
				"${(for-each input.persons person person.name)}");
		assertTrue(result.isSatisfied() ? "" : result.whyUnsatisfied().stringify(), result.isSatisfied());
		TemplateTestInput input = TemplateTestInput.T.create();
		TestPerson ada = TestPerson.T.create();
		ada.setName("Ada");
		TestPerson bob = TestPerson.T.create();
		bob.setName("Bob");
		input.setPersons(java.util.List.of(ada, bob));
		assertEquals("Bob", result.get().evaluateToString(input));
		assertTrue(factory.parse("${(for-each input.persons person person.name)}${person}").isUnsatisfied());
	}

	@Test
	public void expressionLoopsReturnValuesWithoutWritingTemplateContent() {
		var factory = TemplateFactories.text().withRoot(String.class);
		Maybe<Template<String>> mapped = factory.parse(
				"${(size (map list<integer>[1 2 3] item (+ item 1)))}");
		assertTrue(mapped.isSatisfied() ? "" : mapped.whyUnsatisfied().stringify(), mapped.isSatisfied());
		assertEquals("3", mapped.get().evaluateToString("ignored"));
		Maybe<Template<String>> repeat = factory.parse("${(repeat 3 (+ 2 1))}");
		assertTrue(repeat.isSatisfied() ? "" : repeat.whyUnsatisfied().stringify(), repeat.isSatisfied());
		assertEquals("3", repeat.get().evaluateToString("ignored"));
		Maybe<Template<String>> whileLoop = factory.parse(
				"${((let index 0) (while (< index 3) (set index (+ index 1))) index)}");
		assertTrue(whileLoop.isSatisfied() ? "" : whileLoop.whyUnsatisfied().stringify(), whileLoop.isSatisfied());
		assertEquals("3", whileLoop.get().evaluateToString("ignored"));
		assertTrue(factory.parse("${(repeat 3 index index)}").isUnsatisfied());
		assertTrue(factory.parse("${(repeat 3 i index: i)}${i}").isUnsatisfied());
		assertEquals("2", factory.parse("${(repeat 3 i index: i)}").get().evaluateToString("ignored"));
		assertEquals("", factory.parse("${(repeat 0 42)}").get().evaluateToString("ignored"));
		assertEquals("", factory.parse("${(while false 42)}").get().evaluateToString("ignored"));
		assertTrue(factory.parse("${(while 1 2)}").isUnsatisfied());
	}

	@Test
	public void modernMapKeepsItsBodyAsOneExpression() {
		var factory = TemplateFactories.text().syntaxDialect(TemplateSyntaxDialect.MODERN).withRoot(String.class);
		var mapped = factory.parse("<p>${map(list<integer>[1, 2], item, item + 1).size()}</p>");
		assertTrue(mapped.isSatisfied() ? "" : mapped.whyUnsatisfied().stringify(), mapped.isSatisfied());
		assertEquals("<p>2</p>", mapped.get().evaluateToString("ignored"));
	}

	@Test
	public void switchExpressionSelectsOneTypedBranch() {
		var factory = TemplateFactories.text().withRoot(String.class);
		Maybe<Template<String>> byCase = factory.parse(
				"${(switch 2 (case 1 \"one\") (case 2 \"two\") (default \"other\"))}");
		assertTrue(byCase.isSatisfied() ? "" : byCase.whyUnsatisfied().stringify(), byCase.isSatisfied());
		assertEquals("two", byCase.get().evaluateToString("ignored"));
		Maybe<Template<String>> byCondition = factory.parse(
				"${(switch 2 (when (> 2 1) \"yes\") (default \"no\"))}");
		assertTrue(byCondition.isSatisfied() ? "" : byCondition.whyUnsatisfied().stringify(), byCondition.isSatisfied());
		assertEquals("yes", byCondition.get().evaluateToString("ignored"));
		assertTrue(factory.parse("${(switch 2 (case 2 \"two\"))}").isUnsatisfied());
		assertTrue(factory.parse("${(switch 2 (case 2 \"two\") (default 3))}").isUnsatisfied());
		assertTrue(factory.parse("${(switch 2 (case \"wrong\" \"two\") (default \"other\"))}").isUnsatisfied());
	}

	@Test
	public void expressionLoopControlIsScopedToItsNearestLoop() {
		var factory = TemplateFactories.text().withRoot(String.class);
		Maybe<Template<String>> breakLoop = factory.parse(
				"${((let n 0) (repeat 5 ((set n (+ n 1)) (if (= n 3) (break) n))) n)}");
		assertTrue(breakLoop.isSatisfied() ? "" : breakLoop.whyUnsatisfied().stringify(), breakLoop.isSatisfied());
		assertEquals("3", breakLoop.get().evaluateToString("ignored"));
		Maybe<Template<String>> continueLoop = factory.parse(
				"${((let n 0) (let kept 0) (repeat 5 ((set n (+ n 1)) (if (< n 3) (continue) (set kept (+ kept 1))))) kept)}");
		assertTrue(continueLoop.isSatisfied() ? "" : continueLoop.whyUnsatisfied().stringify(), continueLoop.isSatisfied());
		assertEquals("3", continueLoop.get().evaluateToString("ignored"));
		Maybe<Template<String>> nested = factory.parse(
				"${((let n 0) (repeat 2 ((repeat 3 ((set n (+ n 1)) (break))) (set n (+ n 10)))) n)}");
		assertTrue(nested.isSatisfied() ? "" : nested.whyUnsatisfied().stringify(), nested.isSatisfied());
		assertEquals("22", nested.get().evaluateToString("ignored"));
		assertTrue(factory.parse("${(break)}").isUnsatisfied());
		assertTrue(factory.parse("${(continue)}").isUnsatisfied());
	}

	@Test
	public void expressionAssignmentPreservesStaticType() {
		var factory = TemplateFactories.text().withRoot(String.class);
		Maybe<Template<String>> result = factory.parse(
				"${((let total 1) (set total (add total 2)) total)}");
		assertTrue(result.isSatisfied() ? "" : result.whyUnsatisfied().stringify(), result.isSatisfied());
		assertEquals("3", result.get().evaluateToString("ignored"));
		assertTrue(factory.parse("${((let total 1) (set total \"wrong\") total)}").isUnsatisfied());
	}

	@Test
	public void arithmeticSymbolsAliasTheNamedBinaryOperations() {
		var factory = TemplateFactories.text().withRoot(String.class);
		for (String expression : java.util.List.of("(+ 2 3)", "(- 8 3)", "(* 1 5)", "(/ 10 2)")) {
			Maybe<Template<String>> result = factory.parse("${" + expression + "}");
			assertTrue(expression + ": " + (result.isSatisfied() ? "" : result.whyUnsatisfied().stringify()),
					result.isSatisfied());
			assertEquals("5", result.get().evaluateToString("ignored"));
		}
	}

	@Test
	public void comparisonSymbolsAliasTheNamedBinaryOperations() {
		var factory = TemplateFactories.text().withRoot(String.class);
		for (String expression : java.util.List.of("(= 2 2)", "(/= 2 3)", "(< 2 3)", "(<= 2 2)",
				"(> 3 2)", "(>= 3 3)")) {
			Maybe<Template<String>> result = factory.parse("${(if " + expression + " \"true\" \"false\")}");
			assertTrue(expression + ": " + (result.isSatisfied() ? "" : result.whyUnsatisfied().stringify()),
					result.isSatisfied());
			assertEquals("true", result.get().evaluateToString("ignored"));
		}
	}

	@Test
	public void collectionEditsAreTypedLanguageExpressions() {
		var factory = TemplateFactories.text().withRoot(String.class);
		String list = "${((let items list<string>[\"a\"]) (append items \"b\") "
				+ "(insert items 1 \"middle\") (remove items \"a\") (remove-at items 0) (size items))}";
		Maybe<Template<String>> result = factory.parse(list);
		assertTrue(result.isSatisfied() ? "" : result.whyUnsatisfied().stringify(), result.isSatisfied());
		assertEquals("1", result.get().evaluateToString("ignored"));
		result = factory.parse("${((let items set<string>[\"a\"]) (add-to-set items \"b\") (size items))}");
		assertTrue(result.isSatisfied() ? "" : result.whyUnsatisfied().stringify(), result.isSatisfied());
		assertEquals("2", result.get().evaluateToString("ignored"));
		result = factory.parse("${((let items map<string,string>{\"a\": \"x\"}) "
				+ "(put items \"b\" \"y\") (remove items \"a\") (size items))}");
		assertTrue(result.isSatisfied() ? "" : result.whyUnsatisfied().stringify(), result.isSatisfied());
		assertEquals("1", result.get().evaluateToString("ignored"));
		assertTrue(factory.parse("${((let items list<string>[]) (append items 42) (size items))}").isUnsatisfied());
		assertTrue(factory.parse("${(append input \"x\")}").isUnsatisfied());
	}

	@Test
	public void typedFactoryExposesConfiguredDefaultsToCustomSinks() {
		var defaults = TemplateDefaults.builder().locale(Locale.GERMANY)
				.zone(ZoneId.of("Europe/Berlin")).datePattern("dd.MM.yyyy").build();
		var factory = TemplateFactories.text().defaults(defaults).withRoot(String.class);

		assertEquals(defaults, factory.defaults());
		assertEquals("de-DE", factory.defaults().getLocale());
		assertEquals("Europe/Berlin", factory.defaults().getZoneId());
	}

	@Test
	public void variableDeclarationIsStaticallyVisibleAndExecutesAtRuntime() {
		Maybe<Template<String>> maybe = TemplateFactories.html()
				.withRoot(String.class)
				.parse("%(var greeting string value: \"Hello\")${greeting}");

		assertTrue(maybe.isSatisfied() ? "" : maybe.whyUnsatisfied().stringify(), maybe.isSatisfied());
		assertEquals("Hello", maybe.get().evaluateToString("ignored"));
	}

	@Test
	public void variableDeclarationRejectsForwardReferenceAndInstructionSigil() {
		Maybe<Template<String>> forward = TemplateFactories.html()
				.withRoot(String.class)
				.parse("${greeting}%(var greeting string value: \"Hello\")");
		Maybe<Template<String>> percent = TemplateFactories.html()
				.withRoot(String.class)
				.parse("%(gt 1 0)");

		assertTrue(forward.isUnsatisfied());
		assertTrue(percent.isUnsatisfied());
	}

	@Test
	public void variablesFollowLexicalRuntimeBlockScopes() {
		String source = "%(if true)%(var local string value: \"a\")${local}%(end)"
				+ "%(if true)%(var local string value: \"b\")${local}%(end)";
		Maybe<Template<String>> maybe = TemplateFactories.html().withRoot(String.class).parse(source);

		assertTrue(maybe.isSatisfied() ? "" : maybe.whyUnsatisfied().stringify(), maybe.isSatisfied());
		assertEquals("ab", maybe.get().evaluateToString("ignored"));
	}

	@Test
	public void setMutatesNearestVisibleVariableWithStaticTypeChecking() {
		String source = "%(var greeting string value: \"Hello\")${greeting}"
				+ "%(set greeting \"World\")${greeting}";
		Maybe<Template<String>> maybe = TemplateFactories.html().withRoot(String.class).parse(source);
		Maybe<Template<String>> wrongType = TemplateFactories.html().withRoot(String.class)
				.parse("%(var greeting string value: \"Hello\")%(set greeting 42)");
		Maybe<Template<String>> unknown = TemplateFactories.html().withRoot(String.class)
				.parse("%(set missing \"value\")");

		assertTrue(maybe.isSatisfied() ? "" : maybe.whyUnsatisfied().stringify(), maybe.isSatisfied());
		assertEquals("HelloWorld", maybe.get().evaluateToString("ignored"));
		assertTrue(wrongType.isUnsatisfied());
		assertTrue(unknown.isUnsatisfied());
	}

	@Test
	public void infersVariableTypesAndSetAcceptsNaturalExpressions() {
		String source = "%(var greeting value: input.name)"
				+ "%(set greeting (concat greeting \"!\"))${greeting}";
		Maybe<Template<TestPerson>> maybe = TemplateFactories.html().withRoot(TestPerson.T).parse(source);
		TestPerson input = TestPerson.T.create();
		input.setName("Ada");

		assertTrue(maybe.isSatisfied() ? "" : maybe.whyUnsatisfied().stringify(), maybe.isSatisfied());
		assertEquals("Ada!", maybe.get().evaluateToString(input));
	}

	@Test
	public void variablesCannotShadowVisibleBindingsButMayRepeatInDisjointBlocks() {
		Maybe<Template<String>> shadow = TemplateFactories.html().withRoot(String.class)
				.parse("%(var value string value: \"a\")%(if true)%(var value string value: \"b\")%(end)");
		Maybe<Template<String>> disjoint = TemplateFactories.html().withRoot(String.class)
				.parse("%(if true)%(var value string value: \"a\")%(end)"
						+ "%(if true)%(var value string value: \"b\")%(end)");

		assertTrue(shadow.isUnsatisfied());
		assertTrue(disjoint.isSatisfied() ? "" : disjoint.whyUnsatisfied().stringify(), disjoint.isSatisfied());
	}

	@Test
	public void setWritesTypedPropertyPathsButReadonlyRootsRemainProtected() {
		String source = "%(var person value: input)%(set person.address.city \"Vienna\")${person.address.city}";
		Maybe<Template<TestPerson>> maybe = TemplateFactories.html().withRoot(TestPerson.T).parse(source);
		Maybe<Template<TestPerson>> readonly = TemplateFactories.html().withRoot(TestPerson.T)
				.parse("%(set input.name \"changed\")");
		TestPerson input = TestPerson.T.create();
		TestAddress address = TestAddress.T.create();
		input.setAddress(address);

		assertTrue(maybe.isSatisfied() ? "" : maybe.whyUnsatisfied().stringify(), maybe.isSatisfied());
		assertEquals("Vienna", maybe.get().evaluateToString(input));
		assertEquals("Vienna", address.getCity());
		assertTrue(readonly.isUnsatisfied());
	}

	@Test
	public void strictAndOptionalRValuePathsHaveControlledNullSemantics() {
		Maybe<Template<TestPerson>> strict = TemplateFactories.html().withRoot(TestPerson.T)
				.parse("${input.address.city}");
		Maybe<Template<TestPerson>> optional = TemplateFactories.html().withRoot(TestPerson.T)
				.parse("%(var city string value: \"fallback\")%(set city input.address?.city)");
		TestPerson input = TestPerson.T.create();

		assertTrue(strict.isSatisfied() ? "" : strict.whyUnsatisfied().stringify(), strict.isSatisfied());
		assertTrue(optional.isSatisfied() ? "" : optional.whyUnsatisfied().stringify(), optional.isSatisfied());
		try {
			strict.get().evaluateToString(input);
			throw new AssertionError("Expected a modeled null-path reason");
		} catch (ReasonException e) {
			assertTrue(e.getReason() instanceof NullPathElement);
			NullPathElement nullPath = (NullPathElement) e.getReason();
			assertEquals("city", nullPath.getSegment());
			assertEquals("input.address.city", nullPath.getPath());
			assertNotNull(nullPath.getRange());
			assertEquals(16, nullPath.getRange().getStart().getOffset());
		}
		assertEquals("", optional.get().evaluateToString(input));
	}

	@Test
	public void readsWritesAndOptionallyNavigatesListAndMapAccesses() {
		String declarations = "%(var values list<string> value: list<string>[\"a\" \"b\"])"
				+ "%(var keyed map<string,string> value: map<string,string>{\"x\": \"one\"})"
				+ "%(var index integer value: 1)";
		Maybe<Template<String>> read = TemplateFactories.html().withRoot(String.class)
				.parse(declarations + "${values[index]}:${keyed[\"x\"]}");
		Maybe<Template<String>> write = TemplateFactories.html().withRoot(String.class)
				.parse(declarations + "%(set values[1] \"c\")%(set keyed[\"x\"] \"two\")"
						+ "${values[1]}:${keyed[\"x\"]}");
		Maybe<Template<String>> optional = TemplateFactories.html().withRoot(String.class)
				.parse(declarations + "before${values?[9]}after");
		Maybe<Template<String>> optionalMissingKey = TemplateFactories.html().withRoot(String.class)
				.parse(declarations + "before${keyed?[\"missing\"]}after");
		Maybe<Template<String>> presentNullValue = TemplateFactories.html().withRoot(String.class)
				.parse("%(var keyed map<string,string> value: map<string,string>{\"x\": null})"
						+ "before${keyed[\"x\"]}after");
		Maybe<Template<String>> wrongIndex = TemplateFactories.html().withRoot(String.class)
				.parse(declarations + "${values[\"x\"]}");
		Maybe<Template<String>> optionalWrite = TemplateFactories.html().withRoot(String.class)
				.parse(declarations + "%(set values?[9] \"x\")");
		String strictSource = declarations + "${values[9]}";
		Maybe<Template<String>> strict = TemplateFactories.html().withRoot(String.class).parse(strictSource);
		String strictMapSource = declarations + "${keyed[\"missing\"]}";
		Maybe<Template<String>> strictMap = TemplateFactories.html().withRoot(String.class).parse(strictMapSource);

		assertTrue(read.isSatisfied() ? "" : read.whyUnsatisfied().stringify(), read.isSatisfied());
		assertTrue(write.isSatisfied() ? "" : write.whyUnsatisfied().stringify(), write.isSatisfied());
		assertTrue(optional.isSatisfied() ? "" : optional.whyUnsatisfied().stringify(), optional.isSatisfied());
		assertTrue(optionalMissingKey.isSatisfied() ? "" : optionalMissingKey.whyUnsatisfied().stringify(),
				optionalMissingKey.isSatisfied());
		assertTrue(presentNullValue.isSatisfied() ? "" : presentNullValue.whyUnsatisfied().stringify(),
				presentNullValue.isSatisfied());
		assertEquals("b:one", read.get().evaluateToString("ignored"));
		assertEquals("c:two", write.get().evaluateToString("ignored"));
		assertEquals("beforeafter", optional.get().evaluateToString("ignored"));
		assertEquals("beforeafter", optionalMissingKey.get().evaluateToString("ignored"));
		assertEquals("beforeafter", presentNullValue.get().evaluateToString("ignored"));
		assertTrue(wrongIndex.isUnsatisfied());
		assertTrue(optionalWrite.isUnsatisfied());
		assertTrue(strict.isSatisfied() ? "" : strict.whyUnsatisfied().stringify(), strict.isSatisfied());
		assertTrue(strictMap.isSatisfied() ? "" : strictMap.whyUnsatisfied().stringify(), strictMap.isSatisfied());
		try {
			strict.get().evaluateToString("ignored");
			throw new AssertionError("Expected a modeled list-bounds reason");
		} catch (ReasonException e) {
			assertTrue(e.getReason() instanceof PathEvaluationError);
			PathEvaluationError error = (PathEvaluationError) e.getReason();
			assertEquals("values[9]", error.getPath());
			assertEquals("[9]", error.getSegment());
			assertEquals(strictSource.lastIndexOf("[9]"), error.getRange().getStart().getOffset());
			assertEquals(strictSource.lastIndexOf("[9]") + 3, error.getRange().getEnd().getOffset());
		}
		try {
			strictMap.get().evaluateToString("ignored");
			throw new AssertionError("Expected a modeled missing-map-key reason");
		} catch (ReasonException e) {
			assertTrue(e.getReason() instanceof PathEvaluationError);
			PathEvaluationError error = (PathEvaluationError) e.getReason();
			assertEquals("keyed[\"missing\"]", error.getPath());
			assertEquals("[\"missing\"]", error.getSegment());
			assertEquals(strictMapSource.lastIndexOf("[\"missing\"]"), error.getRange().getStart().getOffset());
		}
	}

	@Test
	public void collectionExpressionsMaterializeRecursivelyAndPreserveKinds() {
		String source = "%(var values list<string> value: [input \"b\"])"
				+ "%(var keyed map<string,string> value: map<string,string>{input: (concat input \"!\")})"
				+ "${values[0]}:${values[1]}:${keyed[input]}:"
				+ "%(var unique set<string> value: set<string>[input input \"b\"])"
				+ "%(for-each unique item)${item}%(end)"
				+ ":${(concat list<object>[list<string>[input]])}";
		Maybe<Template<String>> maybe = TemplateFactories.html().withRoot(String.class).parse(source);

		assertTrue(maybe.isSatisfied() ? "" : maybe.whyUnsatisfied().stringify(), maybe.isSatisfied());
		assertEquals("x:b:x!:xb:[x]", maybe.get().evaluateToString("x"));
	}

	@Test
	public void mapForEachAndVariadicSetsKeepTheirReflectedTypes() {
		String source = "%(var keyed map<string,string> value: map<string,string>{\"a\": \"one\" \"b\": \"two\"})"
				+ "%(for-each-entry keyed key: key value: value)${key}:${value};%(end)"
				+ "|%(for-each-entry keyed key: onlyKey)${onlyKey}%(end)"
				+ "|%(for-each-entry keyed value: onlyValue)${onlyValue}%(end)|"
				+ "%(declare-instruction unique {values set<string>})"
				+ "%(for-each values value)${value}%(end)%(end)"
				+ "%(unique input input \"z\")";
		Maybe<Template<String>> maybe = TemplateFactories.html().withRoot(String.class).parse(source);
		Maybe<Template<String>> duplicateMap = TemplateFactories.html().withRoot(String.class)
				.parse("%(var keyed map<string,string> value: map<string,string>{\"x\": \"one\" \"x\": \"two\"})");
		Maybe<Template<String>> mapThroughOrdinaryForEach = TemplateFactories.html().withRoot(String.class)
				.parse("%(var keyed map<string,string> value: map<string,string>{\"x\": \"one\"})"
						+ "%(for-each keyed entry)${entry}%(end)");

		assertTrue(maybe.isSatisfied() ? "" : maybe.whyUnsatisfied().stringify(), maybe.isSatisfied());
		assertEquals("a:one;b:two;|ab|onetwo|xz", maybe.get().evaluateToString("x"));
		assertTrue(duplicateMap.isUnsatisfied());
		assertTrue(mapThroughOrdinaryForEach.isUnsatisfied());
	}

	@Test
	public void collectionMutationStatementsAreTypedAndEvaluateNaturally() {
		String source = "%(var values list<string> value: [\"b\"])"
				+ "%(insert values 0 \"a\")"
				+ "%(append values (concat \"c\"))"
				+ "%(remove values \"b\")"
				+ "%(for-each values value)${value}%(end)"
				+ "%(var tags set<string> value: set<string>[\"x\"])"
				+ "%(add tags \"y\")%(remove tags \"x\")"
				+ "%(for-each tags tag)${tag}%(end)"
				+ "%(var lookup map<string,string> value: map<string,string>{})"
				+ "%(put lookup \"a\" \"A\")%(put lookup \"b\" \"B\")%(remove lookup \"a\")"
				+ "${lookup[\"b\"]}";
		Maybe<Template<String>> maybe = TemplateFactories.html().withRoot(String.class).parse(source);

		assertTrue(maybe.isSatisfied() ? "" : maybe.whyUnsatisfied().stringify(), maybe.isSatisfied());
		assertEquals("acyB", maybe.get().evaluateToString("ignored"));

		Maybe<Template<TestPerson>> pathMutation = TemplateFactories.html().withRoot(TestPerson.T)
				.parse("%(var person value: input)%(append person.tags \"b\")"
						+ "%(for-each person.tags tag)${tag}%(end)");
		TestPerson person = TestPerson.T.create();
		person.setTags(new ArrayList<>(java.util.List.of("a")));
		assertTrue(pathMutation.isSatisfied() ? "" : pathMutation.whyUnsatisfied().stringify(), pathMutation.isSatisfied());
		assertEquals("ab", pathMutation.get().evaluateToString(person));
	}

	@Test
	public void removeAtMutatesListsByIndex() {
		String source = "%(var values list<string> value: [\"a\" \"drop\" \"b\"])"
				+ "%(remove-at values 1)"
				+ "%(for-each values value)${value}%(end)";
		Maybe<Template<String>> maybe = TemplateFactories.html().withRoot(String.class).parse(source);

		assertTrue(maybe.isSatisfied() ? "" : maybe.whyUnsatisfied().stringify(), maybe.isSatisfied());
		assertEquals("ab", maybe.get().evaluateToString("ignored"));
	}

	@Test
	public void collectionValueDescriptorsAreTypedAndEvaluateNaturally() {
		String source = "%(var values list<string> value: [\"a\" \"b\"])"
				+ "%(var tags set<string> value: set<string>[\"x\"])"
				+ "%(var lookup map<string,integer> value: map<string,integer>{\"a\": 1 \"b\": 2})"
				+ "%(if (eq (size values) 2))L%(end)"
				+ "%(if (contains values \"b\"))C%(end)"
				+ "%(if (contains tags \"x\"))S%(end)"
				+ "%(if (contains-key lookup \"a\"))K%(end)"
				+ "%(if (contains-value lookup 2))V%(end)";
		Maybe<Template<String>> maybe = TemplateFactories.html().withRoot(String.class).parse(source);
		Maybe<Template<String>> wrongElement = TemplateFactories.html().withRoot(String.class)
				.parse("%(var values list<string> value: [])%(if (contains values 1))x%(end)");
		Maybe<Template<String>> wrongKey = TemplateFactories.html().withRoot(String.class)
				.parse("%(var lookup map<string,integer> value: map<string,integer>{})"
						+ "%(if (contains-key lookup 1))x%(end)");

		assertTrue(maybe.isSatisfied() ? "" : maybe.whyUnsatisfied().stringify(), maybe.isSatisfied());
		assertEquals("LCSKV", maybe.get().evaluateToString("ignored"));
		assertTrue(wrongElement.isUnsatisfied());
		assertTrue(wrongElement.whyUnsatisfied().stringify(),
				wrongElement.whyUnsatisfied().stringify().contains("expects string"));
		assertTrue(wrongKey.isUnsatisfied());
		assertTrue(wrongKey.whyUnsatisfied().stringify(),
				wrongKey.whyUnsatisfied().stringify().contains("expects string"));
	}

	@Test
	public void repeatAndWhileEvaluateLoopBlocks() {
		Maybe<Template<String>> repeat = TemplateFactories.html().withRoot(String.class)
				.parse("%(repeat 3 i)${i}%(end)");
		Maybe<Template<String>> repeatWithoutIndex = TemplateFactories.html().withRoot(String.class)
				.parse("%(repeat 3)X%(end)");
		Maybe<Template<String>> whileLoop = TemplateFactories.html().withRoot(String.class)
				.parse("%(var i integer value: 0)%(while (lt i 3))${i}%(set i (add i 1))%(end)");

		assertTrue(repeat.isSatisfied() ? "" : repeat.whyUnsatisfied().stringify(), repeat.isSatisfied());
		assertEquals("012", repeat.get().evaluateToString("ignored"));
		assertTrue(repeatWithoutIndex.isSatisfied() ? "" : repeatWithoutIndex.whyUnsatisfied().stringify(),
				repeatWithoutIndex.isSatisfied());
		assertEquals("XXX", repeatWithoutIndex.get().evaluateToString("ignored"));
		assertTrue(whileLoop.isSatisfied() ? "" : whileLoop.whyUnsatisfied().stringify(), whileLoop.isSatisfied());
		assertEquals("012", whileLoop.get().evaluateToString("ignored"));
	}

	@Test
	public void breakAndContinueAreConsumedByNearestLoopCapability() {
		Maybe<Template<String>> breakLoop = TemplateFactories.html().withRoot(String.class)
				.parse("%(var values list<string> value: [\"a\" \"b\" \"c\"])"
						+ "%(for-each values value)${value}%(if (eq value \"b\"))%(break)%(end)X%(end)");
		Maybe<Template<String>> continueLoop = TemplateFactories.html().withRoot(String.class)
				.parse("%(var values list<string> value: [\"a\" \"b\" \"c\"])"
						+ "%(for-each values value)%(if (eq value \"b\"))%(continue)%(end)${value}%(end)");

		assertTrue(breakLoop.isSatisfied() ? "" : breakLoop.whyUnsatisfied().stringify(), breakLoop.isSatisfied());
		assertEquals("aXb", breakLoop.get().evaluateToString("ignored"));
		assertTrue(continueLoop.isSatisfied() ? "" : continueLoop.whyUnsatisfied().stringify(), continueLoop.isSatisfied());
		assertEquals("ac", continueLoop.get().evaluateToString("ignored"));
	}

	@Test
	public void breakAndContinueRequireMatchingEnclosingBlockCapability() {
		Maybe<Template<String>> lonelyBreak = TemplateFactories.html().withRoot(String.class).parse("%(break)");
		Maybe<Template<String>> lonelyContinue = TemplateFactories.html().withRoot(String.class).parse("%(continue)");
		Maybe<Template<String>> continueInIfOnly = TemplateFactories.html().withRoot(String.class)
				.parse("%(if true)%(continue)%(end)");

		assertTrue(lonelyBreak.isUnsatisfied());
		assertTrue(lonelyBreak.whyUnsatisfied().stringify(),
				lonelyBreak.whyUnsatisfied().stringify().contains("enclosing breakable block"));
		assertTrue(lonelyContinue.isUnsatisfied());
		assertTrue(lonelyContinue.whyUnsatisfied().stringify(),
				lonelyContinue.whyUnsatisfied().stringify().contains("enclosing continuable block"));
		assertTrue(continueInIfOnly.isUnsatisfied());
		assertTrue(continueInIfOnly.whyUnsatisfied().stringify(),
				continueInIfOnly.whyUnsatisfied().stringify().contains("enclosing continuable block"));
	}

	@Test
	public void collectionMutationsRejectWrongKindsAndValuesDuringParsing() {
		Maybe<Template<String>> wrongKind = TemplateFactories.html().withRoot(String.class)
				.parse("%(var values list<string> value: [])%(add values \"x\")");
		Maybe<Template<String>> wrongValue = TemplateFactories.html().withRoot(String.class)
				.parse("%(var values list<string> value: [])%(append values 42)");

		assertTrue(wrongKind.isUnsatisfied());
		assertTrue(wrongKind.whyUnsatisfied().stringify(),
				wrongKind.whyUnsatisfied().stringify().contains("target has incompatible type list<string>"));
		assertTrue(wrongValue.isUnsatisfied());
		assertTrue(wrongValue.whyUnsatisfied().stringify(),
				wrongValue.whyUnsatisfied().stringify().contains("expects string"));
	}

	@Test
	public void constraintErrorsPointAtTheExactNestedArgument() {
		String source = "%(var fixture\n  value: (ConstraintFixture \"A\" 5))";
		Maybe<Template<TestPerson>> parsed = metadataFactory().withRoot(TestPerson.T).parse(source);

		assertTrue(parsed.isUnsatisfied());
		TemplateParseError error = findParseError(parsed.whyUnsatisfied(), "Var.value.code");
		assertNotNull(error);
		assertEquals(source.indexOf("\"A\""), error.getRange().getStart().getOffset());
		assertEquals(source.indexOf("\"A\"") + 3, error.getRange().getEnd().getOffset());
		assertEquals(2, error.getRange().getStart().getLine());
	}

	@Test
	public void statementInstructionsStripOnlyStatementOnlyLinesByDefault() {
		String lines = "%(var value string value: \"a\")\nbefore\n  %(set value \"b\")\nafter:${value}";
		String inline = "%(var value string value: \"a\")before %(set value \"b\") after:${value}";
		Maybe<Template<String>> lineTemplate = TemplateFactories.html().withRoot(String.class).parse(lines);
		Maybe<Template<String>> inlineTemplate = TemplateFactories.html().withRoot(String.class).parse(inline);

		assertTrue(lineTemplate.isSatisfied() ? "" : lineTemplate.whyUnsatisfied().stringify(), lineTemplate.isSatisfied());
		assertTrue(inlineTemplate.isSatisfied() ? "" : inlineTemplate.whyUnsatisfied().stringify(), inlineTemplate.isSatisfied());
		assertEquals("beforeafter:b", lineTemplate.get().evaluateToString("ignored"));
		assertEquals("before  after:b", inlineTemplate.get().evaluateToString("ignored"));
	}

	@Test
	public void bindsInferredEntityAndMapLiteralsAndAppliesWhitespacePolicy() {
		String source = "%(declare-instruction use-map {values map<string,integer>})mapped%(end)"
				+ "before\n%(use-map {\"one\": 1} "
				+ "whitespace: {before: ::trimLine after: ::trimLine})\nafter";
		Maybe<Template<String>> maybe = TemplateFactories.html()
				.withRoot(String.class)
				.parse(source);

		assertTrue(maybe.isSatisfied() ? "" : maybe.whyUnsatisfied().stringify(), maybe.isSatisfied());
		assertEquals("beforemappedafter", maybe.get().evaluateToString("ignored"));
	}

	@Test
	public void supportsInferredAndExplicitCollectionLiteralsWithControlledNesting() {
		String source = "%(declare-instruction list-use {values list<string>})L%(end)"
				+ "%(declare-instruction set-use {values set<string>})S%(end)"
				+ "%(declare-instruction object-use {value object})O%(end)"
				+ "%(list-use [\"a\" \"b\"])"
				+ "%(set-use [\"a\" \"b\"])"
				+ "%(object-use set<string>[\"a\" \"b\"])"
				+ "%(object-use [list<string>[\"nested\"]])";
		Maybe<Template<String>> maybe = TemplateFactories.html().withRoot(String.class).parse(source);
		String forbidden = "%(declare-instruction nested {values list<list<string>>})x%(end)"
				+ "%(nested [[\"a\"]])";
		Maybe<Template<String>> nested = TemplateFactories.html().withRoot(String.class).parse(forbidden);

		assertTrue(maybe.isSatisfied() ? "" : maybe.whyUnsatisfied().stringify(), maybe.isSatisfied());
		assertEquals("LSOO", maybe.get().evaluateToString("ignored"));
		assertTrue(nested.isUnsatisfied());
	}

	@Test
	public void validatesKnownDirectValuesAgainstPropertyMetadataAfterCompletion() {
		TemplateFactory factory = metadataFactory();
		Maybe<Template<TestPerson>> valid = factory.withRoot(TestPerson.T)
				.parse("%(var fixture value: (ConstraintFixture \"AB\" 5 dynamic: input.name))");
		String[] invalid = {
				"%(var fixture value: (ConstraintFixture score: 5))",
				"%(var fixture value: (ConstraintFixture \"Ab\" 5))",
				"%(var fixture value: (ConstraintFixture \"A\" 5))",
				"%(var fixture value: (ConstraintFixture \"ABCDE\" 5))",
				"%(var fixture value: (ConstraintFixture \"AB\" 0))",
				"%(var fixture value: (ConstraintFixture \"AB\" 10))"
		};

		assertTrue(valid.isSatisfied() ? "" : valid.whyUnsatisfied().stringify(), valid.isSatisfied());
		for (String source : invalid) {
			Maybe<Template<TestPerson>> parsed = factory.withRoot(TestPerson.T).parse(source);
			assertTrue("Expected metadata violation for " + source, parsed.isUnsatisfied());
			String reason = parsed.whyUnsatisfied().stringify();
			assertTrue(reason, reason.contains("Constraint violation at Var.value."));
		}
	}

	@Test
	public void nullIsAnOrdinaryLiteralControlledByMandatoryAndPropertyNullability() {
		TemplateFactory factory = metadataFactory();
		Maybe<Template<String>> variableAndCollection = factory.withRoot(String.class)
				.parse("%(var value string value: null)%(var values list<string> value: list<string>[null \"a\"])");
		Maybe<Template<String>> nullOutput = factory.withRoot(String.class).parse("before${null}after");
		Maybe<Template<String>> nullableProperty = factory.withRoot(String.class)
				.parse("%(var fixture value: (ConstraintFixture \"AB\" null))");
		Maybe<Template<String>> mandatory = factory.withRoot(String.class)
				.parse("%(var fixture value: (ConstraintFixture null 5))");

		assertTrue(variableAndCollection.isSatisfied() ? "" : variableAndCollection.whyUnsatisfied().stringify(),
				variableAndCollection.isSatisfied());
		assertTrue(nullOutput.isSatisfied() ? "" : nullOutput.whyUnsatisfied().stringify(), nullOutput.isSatisfied());
		assertEquals("beforeafter", nullOutput.get().evaluateToString("input"));
		assertTrue(nullableProperty.isSatisfied() ? "" : nullableProperty.whyUnsatisfied().stringify(),
				nullableProperty.isSatisfied());
		assertTrue(mandatory.isUnsatisfied());
	}

	@Test
	public void htmlFactoryParsesTypedTemplateAndEvaluatesToString() {
		Maybe<Template<TemplateTestInput>> maybe = TemplateFactories.html()
				.withRoot(TemplateTestInput.T)
				.parse("Hello ${input.title}! ${input.birthday | (format-date \"yyyy-MM-dd\")}");

		assertTrue(maybe.isSatisfied() ? "" : maybe.whyUnsatisfied().stringify(), maybe.isSatisfied());
		Template<TemplateTestInput> template = maybe.get();
		assertTrue(template.rootNode() instanceof SequenceNode);

		TemplateTestInput input = TemplateTestInput.T.create();
		input.setTitle("<Dirk>");
		input.setBirthday(Date.from(Instant.parse("2026-07-10T00:00:00Z")));

		assertEquals("Hello &lt;Dirk&gt;! 2026-07-10", template.evaluateToString(input));
	}

	@Test
	public void classLiteralRootInfersModelTypeAndDefaultEscapes() {
		Maybe<Template<String>> maybe = TemplateFactories.html()
				.withRoot(String.class)
				.parse("${input}");

		assertTrue(maybe.isSatisfied() ? "" : maybe.whyUnsatisfied().stringify(), maybe.isSatisfied());
		assertEquals("&lt;Dirk&gt;", maybe.get().evaluateToString("<Dirk>"));
	}

	@Test
	public void noEscapeIsAllowedByDefaultButStillExplicitInTheModel() {
		Maybe<Template<String>> maybe = TemplateFactories.html()
				.withRoot(String.class)
				.parse("${input | (no-esc)}");

		assertTrue(maybe.isSatisfied() ? "" : maybe.whyUnsatisfied().stringify(), maybe.isSatisfied());
		assertEquals("<Dirk>", maybe.get().evaluateToString("<Dirk>"));
	}

	@Test
	public void modernEscapeNamesAreConsistentAndStringContextsRemainDistinct() {
		var factory = TemplateFactories.text().syntaxDialect(TemplateSyntaxDialect.MODERN).withRoot(String.class);
		for (String name : java.util.List.of("htmlEsc", "xmlEsc", "jsonEsc", "cssEsc",
				"javaStrEsc", "jsStrEsc", "urlEsc", "noEsc")) {
			var parsed = factory.parse("${input." + name + "()}");
			assertTrue(name + ": " + (parsed.isSatisfied() ? "" : parsed.whyUnsatisfied().stringify()), parsed.isSatisfied());
		}
		assertEquals("<", factory.parse("${input.javaStrEsc()}").get().evaluateToString("<"));
		assertEquals("\\u003C", factory.parse("${input.jsStrEsc()}").get().evaluateToString("<"));
		var html = TemplateFactories.html().syntaxDialect(TemplateSyntaxDialect.MODERN)
				.withRoot(String.class).parse("<p>${input.htmlEsc()}</p>");
		assertTrue(html.isSatisfied() ? "" : html.whyUnsatisfied().stringify(), html.isSatisfied());
		assertEquals("<p>&lt;Dirk&gt;</p>", html.get().evaluateToString("<Dirk>"));
	}

	@Test
	public void rawDateFormattingIsAvailableAsAMember() {
		var factory = TemplateFactories.text().syntaxDialect(TemplateSyntaxDialect.MODERN).withRoot(Date.class);
		var parsed = factory.parse("${input.format(\"yyyy-MM-dd\", zone: \"UTC\")}");
		assertTrue(parsed.isSatisfied() ? "" : parsed.whyUnsatisfied().stringify(), parsed.isSatisfied());
		assertEquals("2026-07-10", parsed.get().evaluateToString(Date.from(Instant.parse("2026-07-10T00:00:00Z"))));
	}

	@Test
	public void pipelineFeedsTheOrdinaryPositionalAndVariadicBinder() {
		Maybe<Template<String>> maybe = TemplateFactories.html()
				.withRoot(String.class)
				.parse("${1 | (add 2)}:${input | (concat \"b\" \"c\")}");

		assertTrue(maybe.isSatisfied() ? "" : maybe.whyUnsatisfied().stringify(), maybe.isSatisfied());
		assertEquals("3:abc", maybe.get().evaluateToString("a"));
	}

	@Test
	public void castIsAnOrdinaryValueDescriptorPipelineStage() {
		Maybe<Template<String>> maybe = TemplateFactories.html()
				.withRoot(String.class)
				.parse("${input | (cast string)}");

		assertTrue(maybe.isSatisfied() ? "" : maybe.whyUnsatisfied().stringify(), maybe.isSatisfied());
		assertEquals("value", maybe.get().evaluateToString("value"));
	}

	@Test
	public void reflectedTypeDescriptorsDistinguishDeclaredAndRuntimeTypes() {
		String source = "%(var value object value: input)"
				+ "%(if (assignable-to (declared-type-of value) object))D%(end)"
				+ "%(if (eq (type-of value) (type string)))R%(end)"
				+ "%(if (is value string))I%(end)"
				+ "%(if (assignable-to (type-of value) object))A%(end)"
				+ "%(if (ne (type-of value) (T integer)))N%(end)"
				+ "%(var values list<string> value: [input])"
				+ "%(if (eq (type-of values) (type list<string>)))C%(end)"
				+ "%(var reflected object value: (T string))"
				+ "%(if (eq reflected (type string)))T%(end)";
		Maybe<Template<String>> maybe = TemplateFactories.html().withRoot(String.class).parse(source);

		assertTrue(maybe.isSatisfied() ? "" : maybe.whyUnsatisfied().stringify(), maybe.isSatisfied());
		assertEquals("DRIANCT", maybe.get().evaluateToString("x"));
	}

	@Test
	public void reflectedRuntimeTypeTreatsNullExplicitly() {
		Maybe<Template<String>> isNull = TemplateFactories.html().withRoot(String.class)
				.parse("%(var value object value: null)%(if (is value string))wrong%(else)false%(end)");
		Maybe<Template<String>> typeOfNull = TemplateFactories.html().withRoot(String.class)
				.parse("%(var value object value: null)"
						+ "%(if (eq (type-of value) (type string)))wrong%(end)");

		assertTrue(isNull.isSatisfied() ? "" : isNull.whyUnsatisfied().stringify(), isNull.isSatisfied());
		assertTrue(typeOfNull.isSatisfied() ? "" : typeOfNull.whyUnsatisfied().stringify(), typeOfNull.isSatisfied());
		assertEquals("false", isNull.get().evaluateToString("ignored"));
		try {
			typeOfNull.get().evaluateToString("ignored");
			throw new AssertionError("Expected type-of null to fail");
		} catch (ReasonException e) {
			assertTrue(e.getReason().stringify(), e.getReason().stringify().contains("no concrete runtime type"));
		}
	}

	@Test
	public void explicitTypeReferenceRejectsUnknownType() {
		Maybe<Template<String>> maybe = TemplateFactories.html().withRoot(String.class)
				.parse("%(var reflected object value: (type no.such.Type))");

		assertTrue(maybe.isUnsatisfied());
		assertTrue(maybe.whyUnsatisfied().stringify(),
				maybe.whyUnsatisfied().stringify().contains("Unknown type reference: no.such.Type"));
	}

	@Test
	public void explicitTypeReferenceConsumesItsCompleteScalarRemainder() {
		String source = "%(var strings object value: (type list< string >))"
				+ "%(var mapping object value: (T map< string, integer >))"
				+ "%(if (eq strings (type list<string>)))L%(end)"
				+ "%(if (eq mapping (T map<string,integer>)))M%(end)";
		Maybe<Template<String>> maybe = TemplateFactories.html().withRoot(String.class).parse(source);

		assertTrue(maybe.isSatisfied() ? "" : maybe.whyUnsatisfied().stringify(), maybe.isSatisfied());
		assertEquals("LM", maybe.get().evaluateToString("ignored"));
	}

	@Test
	public void defaultDateFormattingUsesConfiguredZone() {
		Date instant = Date.from(Instant.parse("2026-07-09T23:30:00Z"));

		Maybe<Template<Date>> utc = TemplateFactories.html()
				.defaultZone(ZoneId.of("UTC"))
				.withRoot(Date.class)
				.parse("${input}");
		Maybe<Template<Date>> berlin = TemplateFactories.html()
				.defaultZone(ZoneId.of("Europe/Berlin"))
				.withRoot(Date.class)
				.parse("${input}");

		assertTrue(utc.isSatisfied() ? "" : utc.whyUnsatisfied().stringify(), utc.isSatisfied());
		assertTrue(berlin.isSatisfied() ? "" : berlin.whyUnsatisfied().stringify(), berlin.isSatisfied());
		assertEquals("2026-07-09", utc.get().evaluateToString(instant));
		assertEquals("2026-07-10", berlin.get().evaluateToString(instant));
	}

	@Test
	public void explicitDateZoneOverridesConfiguredDefaultZone() {
		Date instant = Date.from(Instant.parse("2026-07-09T23:30:00Z"));

		Maybe<Template<Date>> maybe = TemplateFactories.html()
				.defaultZone(ZoneId.of("UTC"))
				.withRoot(Date.class)
				.parse("${input | (format-date \"yyyy-MM-dd HH:mm\" zone: Europe/Berlin)}");

		assertTrue(maybe.isSatisfied() ? "" : maybe.whyUnsatisfied().stringify(), maybe.isSatisfied());
		assertEquals("2026-07-10 01:30", maybe.get().evaluateToString(instant));
	}

	@Test
	public void defaultNumberFormattingUsesConfiguredLocaleAndPattern() {
		Maybe<Template<Double>> maybe = TemplateFactories.html()
				.defaultLocale(Locale.GERMANY)
				.defaultNumberFormat("#,##0.00")
				.withRoot(Double.class)
				.parse("${input}");

		assertTrue(maybe.isSatisfied() ? "" : maybe.whyUnsatisfied().stringify(), maybe.isSatisfied());
		assertEquals("1.234,50", maybe.get().evaluateToString(1234.5d));
		var modern = TemplateFactories.html().syntaxDialect(TemplateSyntaxDialect.MODERN)
				.defaultLocale(Locale.GERMANY).defaultNumberFormat("#,##0.00").withRoot(Double.class);
		var implicit = modern.parse("<p>${input}</p>");
		assertTrue(implicit.isSatisfied() ? "" : implicit.whyUnsatisfied().stringify(), implicit.isSatisfied());
		assertEquals("<p>1.234,50</p>", implicit.get().evaluateToString(1234.5d));
		var member = modern.parse("<p>${input.format(\"0.0'&'\")}</p>");
		assertTrue(member.isSatisfied() ? "" : member.whyUnsatisfied().stringify(), member.isSatisfied());
		assertEquals("<p>1234,5&amp;</p>", member.get().evaluateToString(1234.5d));
	}

	@Test
	public void ambiguousDefaultMemberConversionsRequireAnExplicitChoice() {
		var factory = TemplateFactories.html().configure(registry -> {
			var definition = dev.hiconic.template.model.core.MemberFunctionDefinition.T.create();
			definition.setFunctionId("test.number.alternativeFormat");
			definition.setName("alternativeFormat");
			definition.setReceiverProperty("receiver");
			definition.setReceiverType(dev.hiconic.template.api.MemberFunctionTypes.number());
			definition.setResultType(dev.hiconic.template.api.MemberFunctionTypes.exact("string"));
			definition.setParameters(java.util.List.of());
			definition.setDefaultConversion(true);
			registry.registerMemberFunction(dev.hiconic.template.model.core.vd.member.NumberAbs.T,
					definition, (context, call) -> Maybe.complete("alternative"));
		}).syntaxDialect(TemplateSyntaxDialect.MODERN).withRoot(Double.class);
		var parsed = factory.parse("${input}");
		assertTrue(parsed.isUnsatisfied());
		assertTrue(parsed.whyUnsatisfied().stringify(),
				parsed.whyUnsatisfied().stringify().contains("Ambiguous default value conversion"));
	}

	@Test
	public void explicitNumberFormattingOverridesConfiguredDefaults() {
		Maybe<Template<Double>> maybe = TemplateFactories.html()
				.defaultLocale(Locale.US)
				.defaultNumberFormat("0")
				.withRoot(Double.class)
				.parse("${input | (format-number \"#,##0.00\" locale: de-DE)}");

		assertTrue(maybe.isSatisfied() ? "" : maybe.whyUnsatisfied().stringify(), maybe.isSatisfied());
		assertEquals("1.234,50", maybe.get().evaluateToString(1234.5d));
	}

	@Test
	public void parsesFromReader() throws Exception {
		Maybe<Template<String>> maybe = TemplateFactories.html()
				.withRoot(String.class)
				.parse(new StringReader("Hello ${input}"));

		assertTrue(maybe.isSatisfied() ? "" : maybe.whyUnsatisfied().stringify(), maybe.isSatisfied());
		assertEquals("Hello &lt;Dirk&gt;", maybe.get().evaluateToString("<Dirk>"));
	}

	@Test
	public void evaluatesConcatValueDescriptorFromTemplateExpression() {
		Maybe<Template<TemplateTestInput>> maybe = TemplateFactories.html()
				.withRoot(TemplateTestInput.T)
				.parse("${(concat \"Hello \" input.title \"!\")}");

		assertTrue(maybe.isSatisfied() ? "" : maybe.whyUnsatisfied().stringify(), maybe.isSatisfied());
		TemplateTestInput input = TemplateTestInput.T.create();
		input.setTitle("<Dirk>");
		assertEquals("Hello &lt;Dirk&gt;!", maybe.get().evaluateToString(input));
	}

	@Test
	public void declaredInstructionSeesParametersAndCanBeInvokedLater() {
		String source = "%(declare-instruction greet {name string})"
				+ "<b>${name}</b>"
				+ "%(end)"
				+ "<h1>%(greet \"Dirk\")</h1>";

		Maybe<Template<TemplateTestInput>> maybe = TemplateFactories.html()
				.withRoot(TemplateTestInput.T)
				.parse(source);

		assertTrue(maybe.isSatisfied() ? "" : maybe.whyUnsatisfied().stringify(), maybe.isSatisfied());
		assertEquals("<h1><b>Dirk</b></h1>", maybe.get().evaluateToString(TemplateTestInput.T.create()));
	}

	@Test
	public void declaredInstructionBodyIsRelativeAndIndentedAtCallSite() {
		String source = "%(declare-instruction card {name string})\n"
				+ "\t<div>\n"
				+ "\t\t<label>${name}</label>\n"
				+ "\t</div>\n"
				+ "%(end)\n"
				+ "<section>\n"
				+ "\t%(card \"Elli\")\n"
				+ "</section>";

		Maybe<Template<TemplateTestInput>> maybe = TemplateFactories.html()
				.withRoot(TemplateTestInput.T)
				.parse(source);

		assertTrue(maybe.isSatisfied() ? "" : maybe.whyUnsatisfied().stringify(), maybe.isSatisfied());
		assertEquals("<section>\n"
				+ "\t<div>\n"
				+ "\t\t<label>Elli</label>\n"
				+ "\t</div>\n"
				+ "</section>", maybe.get().evaluateToString(TemplateTestInput.T.create()));
	}

	@Test
	public void declaredInstructionInlineCallDoesNotReindentItsBody() {
		String source = "%(declare-instruction card {name string})\n"
				+ "\t<div>\n"
				+ "\t\t${name}\n"
				+ "\t</div>\n"
				+ "%(end)\n"
				+ "prefix:%(card \"Elli\")";

		Maybe<Template<TemplateTestInput>> maybe = TemplateFactories.html()
				.withRoot(TemplateTestInput.T)
				.parse(source);

		assertTrue(maybe.isSatisfied() ? "" : maybe.whyUnsatisfied().stringify(), maybe.isSatisfied());
		assertEquals("prefix:<div>\n"
				+ "\tElli\n"
				+ "</div>", maybe.get().evaluateToString(TemplateTestInput.T.create()));
	}

	@Test
	public void blockDirectiveWhitespaceIsStructuralAndCrlfSafe() {
		String source = "%(declare-instruction node {person TestPerson})\n"
				+ "<div>\n"
				+ "\t<label>${person.name}</label>\n"
				+ "\t%(for-each person.friends friend)\n"
				+ "\t\t<span>${friend.name}</span>\n"
				+ "\t%(end)\n"
				+ "</div>\n"
				+ "%(end)\n"
				+ "%(node input)";
		source = source.replace("\n", "\r\n");
		Maybe<Template<TestPerson>> maybe = TemplateFactories.html()
				.withRoot(TestPerson.T)
				.parse(source);
		TestPerson dirk = TestPerson.T.create();
		TestPerson peter = TestPerson.T.create();
		dirk.setName("Dirk");
		peter.setName("Peter");
		dirk.setFriends(new LinkedHashSet<>(java.util.List.of(peter)));
		peter.setFriends(new LinkedHashSet<>());

		assertTrue(maybe.isSatisfied() ? "" : maybe.whyUnsatisfied().stringify(), maybe.isSatisfied());
		assertEquals(("<div>\n"
				+ "\t<label>Dirk</label>\n"
				+ "\t<span>Peter</span>\n"
				+ "</div>").replace("\n", "\r\n"), maybe.get().evaluateToString(dirk));

		dirk.setFriends(new LinkedHashSet<>());
		assertEquals(("<div>\n"
				+ "\t<label>Dirk</label>\n"
				+ "</div>").replace("\n", "\r\n"), maybe.get().evaluateToString(dirk));
	}

	@Test
	public void variableAndParameterDeclarationsShareTheSymbolTypePrefix() {
		String source = "%(var empty string)${empty}"
				+ "%(var inferred value: \"inferred\")${inferred}"
				+ "%(var explicit string value: \"explicit\")${explicit}";
		Maybe<Template<String>> maybe = TemplateFactories.html().withRoot(String.class).parse(source);
		Maybe<Template<String>> positionalValue = TemplateFactories.html().withRoot(String.class)
				.parse("%(var invalid \"value\")");

		assertTrue(maybe.isSatisfied() ? "" : maybe.whyUnsatisfied().stringify(), maybe.isSatisfied());
		assertEquals("inferredexplicit", maybe.get().evaluateToString("ignored"));
		assertTrue(positionalValue.isUnsatisfied());
	}

	@Test
	public void declaredInstructionParametersSupportTypedAndInferredDefaults() {
		String source = "%(declare-instruction greet"
				+ " {name string}"
				+ " {punctuation string default: \"!\"}"
				+ " {suffix default: \".\"})"
				+ "${name}${punctuation}${suffix}%(end)"
				+ "%(greet \"Hi\")%(greet \"Hello\" \"?\" suffix: \"!\")";
		Maybe<Template<String>> maybe = TemplateFactories.html().withRoot(String.class).parse(source);
		Maybe<Template<String>> contradiction = TemplateFactories.html().withRoot(String.class)
				.parse("%(declare-instruction broken {value string required: true default: \"x\"})%(end)");

		assertTrue(maybe.isSatisfied() ? "" : maybe.whyUnsatisfied().stringify(), maybe.isSatisfied());
		assertEquals("Hi!.Hello?!", maybe.get().evaluateToString("ignored"));
		assertTrue(contradiction.isUnsatisfied());
	}

	@Test
	public void parameterDefaultsPreserveNullAndEvaluateValueDescriptorsAtTheCallSite() {
		String source = "%(declare-instruction defaults"
				+ " {optional string required: false}"
				+ " {nullable string default: null}"
				+ " {dynamic string default: input})"
				+ "before${optional}${nullable}${dynamic}after%(end)"
				+ "%(defaults)";
		Maybe<Template<String>> maybe = TemplateFactories.html().withRoot(String.class).parse(source);

		assertTrue(maybe.isSatisfied() ? "" : maybe.whyUnsatisfied().stringify(), maybe.isSatisfied());
		assertEquals("beforecall-siteafter", maybe.get().evaluateToString("call-site"));
	}

	@Test
	public void declaredInstructionCanInvokeItself() {
		String source = "%(declare-instruction countdown {done boolean})"
				+ "%(if done)done%(else)%(countdown true)%(end)"
				+ "%(end)%(countdown false)";

		Maybe<Template<TemplateTestInput>> maybe = TemplateFactories.html()
				.withRoot(TemplateTestInput.T)
				.parse(source);

		assertTrue(maybe.isSatisfied() ? "" : maybe.whyUnsatisfied().stringify(), maybe.isSatisfied());
		assertEquals("done", maybe.get().evaluateToString(TemplateTestInput.T.create()));
	}

	@Test
	public void declaredInstructionsCanReferenceEachOtherForward() {
		String source = "%(declare-instruction first {done boolean})"
				+ "%(if done)first%(else)%(second true)%(end)%(end)"
				+ "%(declare-instruction second {done boolean})"
				+ "%(if done)mutual%(else)%(first true)%(end)%(end)"
				+ "%(first false)";

		Maybe<Template<TemplateTestInput>> maybe = TemplateFactories.html()
				.withRoot(TemplateTestInput.T)
				.parse(source);

		assertTrue(maybe.isSatisfied() ? "" : maybe.whyUnsatisfied().stringify(), maybe.isSatisfied());
		assertEquals("mutual", maybe.get().evaluateToString(TemplateTestInput.T.create()));
	}

	@Test
	public void namedTemplateDelegatesAreTypedInstructions() {
		TemplateFactory factory = TemplateFactories.html();
		Maybe<Template<TestPerson>> card = factory.withRoot(TestPerson.T)
				.parse("<b>${input.name}</b>");
		assertTrue(card.isSatisfied() ? "" : card.whyUnsatisfied().stringify(), card.isSatisfied());

		TemplateFactory withCard = factory.withTemplate("person-card", card.get());
		Maybe<Template<TestPerson>> master = withCard.withRoot(TestPerson.T)
				.parse("<p>%(person-card input)</p>");
		Maybe<Template<TestPerson>> wrong = withCard.withRoot(TestPerson.T)
				.parse("%(person-card \"not a person\")");

		TestPerson ada = TestPerson.T.create();
		ada.setName("Ada");

		assertTrue(master.isSatisfied() ? "" : master.whyUnsatisfied().stringify(), master.isSatisfied());
		assertEquals("<p><b>Ada</b></p>", master.get().evaluateToString(ada));
		assertTrue(wrong.isUnsatisfied());
		assertTrue(wrong.whyUnsatisfied().stringify(),
				wrong.whyUnsatisfied().stringify().contains("Argument 'input' expects "
						+ TestPerson.T.getTypeSignature()));
	}

	@Test
	public void unknownDeclaredInstructionInsideBlockDoesNotHideParentEndMarker() {
		String source = "%(declare-instruction node {done boolean})"
				+ "%(if done)done%(else)%(nodes true)%(end)"
				+ "%(end)%(node false)";

		Maybe<Template<TemplateTestInput>> maybe = TemplateFactories.html()
				.withRoot(TemplateTestInput.T)
				.parse(source);

		assertTrue(maybe.isUnsatisfied());
		String reason = maybe.whyUnsatisfied().stringify();
		assertTrue(reason, reason.contains("Unknown declared instruction: nodes"));
		assertTrue(reason, !reason.contains("Missing '%(end)'"));
		assertTrue(reason, !reason.contains("Missing block end after invalid directive"));
	}

	@Test
	public void invalidDeclaredInstructionArgumentInsideNestedBlockDoesNotHideParentEndMarker() {
		String source = "%(declare-instruction node {person TestPerson} {depth integer})"
				+ "%(for-each person.friends friend)"
				+ "%(node friend (add depth \"1\"))"
				+ "%(end)"
				+ "%(end)"
				+ "%(node input 0)";

		Maybe<Template<TestPerson>> maybe = TemplateFactories.html()
				.withRoot(TestPerson.T)
				.parse(source);

		assertTrue(maybe.isUnsatisfied());
		String reason = maybe.whyUnsatisfied().stringify();
		assertTrue(reason, reason.contains("expects integer but got string"));
		assertTrue(reason, !reason.contains("Missing '%(end)'"));
		assertTrue(reason, !reason.contains("Missing block end after invalid directive"));
	}

	private static TemplateFactory metadataFactory() {
		GmMetaModel model = ConstraintFixture.T.getModel().getMetaModel();
		var resolver = CmdResolverImpl.create(new BasicModelOracle(model)).done();
		return TemplateFactories.html().cmdResolver(resolver);
	}

	private static TemplateParseError findParseError(Reason reason, String modelPath) {
		if (reason instanceof TemplateParseError parseError && modelPath.equals(parseError.getModelPath()))
			return parseError;
		for (Reason nested : reason.getReasons()) {
			TemplateParseError found = findParseError(nested, modelPath);
			if (found != null) return found;
		}
		return null;
	}
}

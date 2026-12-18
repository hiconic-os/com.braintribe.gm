package dev.hiconic.template.impl;

import com.braintribe.model.generic.reflection.SimpleTypes;

import dev.hiconic.template.api.TemplateExpertRegistry;
import dev.hiconic.template.impl.node.ArgumentedNodeEvaluator;
import dev.hiconic.template.impl.node.BreakEvaluator;
import dev.hiconic.template.impl.node.CommentNodeEvaluator;
import dev.hiconic.template.impl.node.CollectionMutationEvaluator;
import dev.hiconic.template.impl.node.ContinueEvaluator;
import dev.hiconic.template.impl.node.DeclareInstructionEvaluator;
import dev.hiconic.template.impl.node.ErrorNodeEvaluator;
import dev.hiconic.template.impl.node.ForEachEvaluator;
import dev.hiconic.template.impl.node.ForEachEntryEvaluator;
import dev.hiconic.template.impl.node.IfEvaluator;
import dev.hiconic.template.impl.node.InvokeInstructionEvaluator;
import dev.hiconic.template.impl.node.OutputNodeEvaluator;
import dev.hiconic.template.impl.node.RenderTemplateEvaluator;
import dev.hiconic.template.impl.node.SequenceNodeEvaluator;
import dev.hiconic.template.impl.node.SetEvaluator;
import dev.hiconic.template.impl.node.SwitchEvaluator;
import dev.hiconic.template.impl.node.TextNodeEvaluator;
import dev.hiconic.template.impl.node.VarEvaluator;
import dev.hiconic.template.impl.node.WhileEvaluator;
import dev.hiconic.template.impl.node.RepeatEvaluator;
import dev.hiconic.template.impl.transform.CssEscaper;
import dev.hiconic.template.impl.transform.FormatDateConversion;
import dev.hiconic.template.impl.transform.FormatNumberConversion;
import dev.hiconic.template.impl.transform.HtmlEscaper;
import dev.hiconic.template.impl.transform.JavaLiteralEscaper;
import dev.hiconic.template.impl.transform.JavaScriptEscaper;
import dev.hiconic.template.impl.transform.JsonEscaper;
import dev.hiconic.template.impl.transform.NoEscapeConversion;
import dev.hiconic.template.impl.transform.UrlComponentEscaper;
import dev.hiconic.template.impl.transform.XmlEscaper;
import dev.hiconic.template.impl.vd.AddEvaluator;
import dev.hiconic.template.impl.vd.AndEvaluator;
import dev.hiconic.template.impl.vd.ConcatEvaluator;
import dev.hiconic.template.impl.vd.ContainsEvaluator;
import dev.hiconic.template.impl.vd.ContainsKeyEvaluator;
import dev.hiconic.template.impl.vd.ContainsValueEvaluator;
import dev.hiconic.template.impl.vd.DivideEvaluator;
import dev.hiconic.template.impl.vd.EqEvaluator;
import dev.hiconic.template.impl.vd.GeEvaluator;
import dev.hiconic.template.impl.vd.GtEvaluator;
import dev.hiconic.template.impl.vd.LeEvaluator;
import dev.hiconic.template.impl.vd.LikeEvaluator;
import dev.hiconic.template.impl.vd.LtEvaluator;
import dev.hiconic.template.impl.vd.MultiplyEvaluator;
import dev.hiconic.template.impl.vd.NeEvaluator;
import dev.hiconic.template.impl.vd.NotEvaluator;
import dev.hiconic.template.impl.vd.OrEvaluator;
import dev.hiconic.template.impl.vd.SizeEvaluator;
import dev.hiconic.template.impl.vd.SubtractEvaluator;
import dev.hiconic.template.impl.vd.ConversionEvaluator;
import dev.hiconic.template.impl.vd.CastEvaluator;
import dev.hiconic.template.impl.vd.AssignableToEvaluator;
import dev.hiconic.template.impl.vd.DeclaredTypeOfEvaluator;
import dev.hiconic.template.impl.vd.IsEvaluator;
import dev.hiconic.template.impl.vd.TypeOfEvaluator;
import dev.hiconic.template.model.core.ArgumentedNode;
import dev.hiconic.template.model.core.CommentNode;
import dev.hiconic.template.model.core.ErrorNode;
import dev.hiconic.template.model.core.OutputNode;
import dev.hiconic.template.model.core.SequenceNode;
import dev.hiconic.template.model.core.TextNode;
import dev.hiconic.template.model.core.decl.DeclareInstruction;
import dev.hiconic.template.model.core.decl.Var;
import dev.hiconic.template.model.core.instr.Break;
import dev.hiconic.template.model.core.instr.Continue;
import dev.hiconic.template.model.core.instr.ForEach;
import dev.hiconic.template.model.core.instr.ForEachEntry;
import dev.hiconic.template.model.core.instr.If;
import dev.hiconic.template.model.core.instr.InvokeInstruction;
import dev.hiconic.template.model.core.instr.Repeat;
import dev.hiconic.template.model.core.instr.RenderTemplate;
import dev.hiconic.template.model.core.instr.Set;
import dev.hiconic.template.model.core.instr.Switch;
import dev.hiconic.template.model.core.instr.While;
import dev.hiconic.template.model.core.output.CssEsc;
import dev.hiconic.template.model.core.output.CssOutput;
import dev.hiconic.template.model.core.output.FormatDate;
import dev.hiconic.template.model.core.output.FormatNumber;
import dev.hiconic.template.model.core.output.HtmlEsc;
import dev.hiconic.template.model.core.output.HtmlOutput;
import dev.hiconic.template.model.core.output.JavaStrEsc;
import dev.hiconic.template.model.core.output.JavaLiteralOutput;
import dev.hiconic.template.model.core.output.JsStrEsc;
import dev.hiconic.template.model.core.output.JavaScriptOutput;
import dev.hiconic.template.model.core.output.JsonEsc;
import dev.hiconic.template.model.core.output.JsonOutput;
import dev.hiconic.template.model.core.output.NoEsc;
import dev.hiconic.template.model.core.output.RawOutput;
import dev.hiconic.template.model.core.output.UrlEsc;
import dev.hiconic.template.model.core.output.UrlComponentOutput;
import dev.hiconic.template.model.core.output.XmlEsc;
import dev.hiconic.template.model.core.output.XmlOutput;
import dev.hiconic.template.model.core.vd.Add;
import dev.hiconic.template.model.core.vd.And;
import dev.hiconic.template.model.core.vd.Concat;
import dev.hiconic.template.model.core.vd.Contains;
import dev.hiconic.template.model.core.vd.ContainsKey;
import dev.hiconic.template.model.core.vd.ContainsValue;
import dev.hiconic.template.model.core.vd.Divide;
import dev.hiconic.template.model.core.vd.Eq;
import dev.hiconic.template.model.core.vd.Ge;
import dev.hiconic.template.model.core.vd.Gt;
import dev.hiconic.template.model.core.vd.Le;
import dev.hiconic.template.model.core.vd.Like;
import dev.hiconic.template.model.core.vd.Lt;
import dev.hiconic.template.model.core.vd.Multiply;
import dev.hiconic.template.model.core.vd.Ne;
import dev.hiconic.template.model.core.vd.Not;
import dev.hiconic.template.model.core.vd.Or;
import dev.hiconic.template.model.core.vd.Size;
import dev.hiconic.template.model.core.vd.Subtract;
import dev.hiconic.template.model.core.vd.Cast;
import dev.hiconic.template.model.core.vd.AssignableTo;
import dev.hiconic.template.model.core.vd.DeclaredTypeOf;
import dev.hiconic.template.model.core.vd.Is;
import dev.hiconic.template.model.core.vd.TypeOf;

public final class StandardTemplateExperts {
	private StandardTemplateExperts() {
	}

	public static void register(TemplateExpertRegistry registry) {
		registerHtml(registry);
	}

	public static void registerBase(TemplateExpertRegistry registry) {
		registerNodes(registry);
		registerConversions(registry);
		registerValueDescriptors(registry);
		StandardMemberFunctions.register(registry);
	}

	public static void registerHtml(TemplateExpertRegistry registry) {
		registerBase(registry);
		registerHtmlDefaults(registry);
	}

	public static void registerXml(TemplateExpertRegistry registry) {
		registerBase(registry);
		registerXmlDefaults(registry);
	}

	public static void registerJson(TemplateExpertRegistry registry) {
		registerBase(registry);
		registerJsonDefaults(registry);
	}

	public static void registerCss(TemplateExpertRegistry registry) {
		registerBase(registry);
		registerCssDefaults(registry);
	}

	public static void registerJavaScript(TemplateExpertRegistry registry) {
		registerBase(registry);
		registerJavaScriptDefaults(registry);
	}

	public static void registerUrlComponent(TemplateExpertRegistry registry) {
		registerBase(registry);
		registerUrlComponentDefaults(registry);
	}

	public static void registerHtmlDefaults(TemplateExpertRegistry registry) {
		registerDateDefaults(registry);
		registry.registerDefaultConversion(HtmlEsc.T, SimpleTypes.TYPE_STRING, HtmlOutput.T, new HtmlEscaper());
	}

	public static void registerXmlDefaults(TemplateExpertRegistry registry) {
		registerDateDefaults(registry);
		registry.registerDefaultConversion(XmlEsc.T, SimpleTypes.TYPE_STRING, XmlOutput.T, new XmlEscaper());
	}

	public static void registerJsonDefaults(TemplateExpertRegistry registry) {
		registerDateDefaults(registry);
		registry.registerDefaultConversion(JsonEsc.T, SimpleTypes.TYPE_STRING, JsonOutput.T, new JsonEscaper());
	}

	public static void registerCssDefaults(TemplateExpertRegistry registry) {
		registerDateDefaults(registry);
		registry.registerDefaultConversion(CssEsc.T, SimpleTypes.TYPE_STRING, CssOutput.T, new CssEscaper());
	}

	public static void registerJavaScriptDefaults(TemplateExpertRegistry registry) {
		registerDateDefaults(registry);
		registry.registerDefaultConversion(JsStrEsc.T, SimpleTypes.TYPE_STRING, JavaScriptOutput.T, new JavaScriptEscaper());
	}

	public static void registerUrlComponentDefaults(TemplateExpertRegistry registry) {
		registerDateDefaults(registry);
		registry.registerDefaultConversion(UrlEsc.T, SimpleTypes.TYPE_STRING, UrlComponentOutput.T, new UrlComponentEscaper());
	}

	/**
	 * Plain-text defaults: date/number formatting like the escaping factories, but the default string
	 * conversion is non-escaping ({@code String -> RawOutput}). For sinks that hold literal text and
	 * must not HTML-escape (e.g. a Word document run); useful for any plain-text templating.
	 */
	public static void registerTextDefaults(TemplateExpertRegistry registry) {
		registerDateDefaults(registry);
		registry.registerDefaultConversion(NoEsc.T, SimpleTypes.TYPE_STRING, RawOutput.T, new NoEscapeConversion());
	}

	private static void registerNodes(TemplateExpertRegistry registry) {
		registry.registerEvaluator(TextNode.T, new TextNodeEvaluator());
		registry.registerEvaluator(CommentNode.T, new CommentNodeEvaluator());
		registry.registerEvaluator(ErrorNode.T, new ErrorNodeEvaluator());
		registry.registerEvaluator(SequenceNode.T, new SequenceNodeEvaluator());
		registry.registerEvaluator(OutputNode.T, new OutputNodeEvaluator());
		registry.registerEvaluator(ArgumentedNode.T, new ArgumentedNodeEvaluator());
		registry.registerEvaluator(If.T, new IfEvaluator());
		registry.registerEvaluator(ForEach.T, new ForEachEvaluator());
		registry.registerEvaluator(ForEachEntry.T, new ForEachEntryEvaluator());
		registry.registerEvaluator(While.T, new WhileEvaluator());
		registry.registerEvaluator(Repeat.T, new RepeatEvaluator());
		registry.registerEvaluator(RenderTemplate.T, new RenderTemplateEvaluator());
		registry.registerEvaluator(Set.T, new SetEvaluator());
		registry.registerEvaluator(dev.hiconic.template.model.core.instr.EvaluateExpression.T,
				new dev.hiconic.template.impl.node.EvaluateExpressionEvaluator());
		registry.registerEvaluator(dev.hiconic.template.model.core.instr.Append.T, new CollectionMutationEvaluator<>());
		registry.registerEvaluator(dev.hiconic.template.model.core.instr.Insert.T, new CollectionMutationEvaluator<>());
		registry.registerEvaluator(dev.hiconic.template.model.core.instr.Add.T, new CollectionMutationEvaluator<>());
		registry.registerEvaluator(dev.hiconic.template.model.core.instr.Put.T, new CollectionMutationEvaluator<>());
		registry.registerEvaluator(dev.hiconic.template.model.core.instr.Remove.T, new CollectionMutationEvaluator<>());
		registry.registerEvaluator(dev.hiconic.template.model.core.instr.RemoveAt.T, new CollectionMutationEvaluator<>());
		registry.registerEvaluator(Break.T, new BreakEvaluator());
		registry.registerEvaluator(Continue.T, new ContinueEvaluator());
		registry.registerEvaluator(Var.T, new VarEvaluator());
		registry.registerEvaluator(DeclareInstruction.T, new DeclareInstructionEvaluator());
		registry.registerEvaluator(Switch.T, new SwitchEvaluator());
		registry.registerEvaluator(InvokeInstruction.T, new InvokeInstructionEvaluator());
	}

	private static void registerConversions(TemplateExpertRegistry registry) {
		registry.registerConversion(HtmlEsc.T, SimpleTypes.TYPE_STRING, HtmlOutput.T, new HtmlEscaper());
		registry.registerConversion(XmlEsc.T, SimpleTypes.TYPE_STRING, XmlOutput.T, new XmlEscaper());
		registry.registerConversion(JavaStrEsc.T, SimpleTypes.TYPE_STRING, JavaLiteralOutput.T, new JavaLiteralEscaper());
		registry.registerConversion(JsStrEsc.T, SimpleTypes.TYPE_STRING, JavaScriptOutput.T, new JavaScriptEscaper());
		registry.registerConversion(JsonEsc.T, SimpleTypes.TYPE_STRING, JsonOutput.T, new JsonEscaper());
		registry.registerConversion(CssEsc.T, SimpleTypes.TYPE_STRING, CssOutput.T, new CssEscaper());
		registry.registerConversion(UrlEsc.T, SimpleTypes.TYPE_STRING, UrlComponentOutput.T, new UrlComponentEscaper());
		registry.registerConversion(NoEsc.T, SimpleTypes.TYPE_STRING, RawOutput.T, new NoEscapeConversion());
		registry.registerConversion(FormatDate.T, SimpleTypes.TYPE_DATE, SimpleTypes.TYPE_STRING, new FormatDateConversion());
		for (var temporalType : java.util.List.of(dev.hiconic.temporal.model.Date.T,
				dev.hiconic.temporal.model.LocalDate.T, dev.hiconic.temporal.model.Time.T,
				dev.hiconic.temporal.model.LocalTime.T, dev.hiconic.temporal.model.DateTime.T,
				dev.hiconic.temporal.model.LocalDateTime.T))
			registry.registerConversion(FormatDate.T, temporalType, SimpleTypes.TYPE_STRING,
					new dev.hiconic.template.impl.transform.FormatTemporalConversion());
		registerNumberConversions(registry, false);
	}

	private static void registerDateDefaults(TemplateExpertRegistry registry) {
		registry.registerDefaultConversion(FormatDate.T, SimpleTypes.TYPE_DATE, SimpleTypes.TYPE_STRING, new FormatDateConversion());
		for (var temporalType : java.util.List.of(dev.hiconic.temporal.model.Date.T,
				dev.hiconic.temporal.model.LocalDate.T, dev.hiconic.temporal.model.Time.T,
				dev.hiconic.temporal.model.LocalTime.T, dev.hiconic.temporal.model.DateTime.T,
				dev.hiconic.temporal.model.LocalDateTime.T))
			registry.registerDefaultConversion(FormatDate.T, temporalType, SimpleTypes.TYPE_STRING,
					new dev.hiconic.template.impl.transform.FormatTemporalConversion());
		registerNumberConversions(registry, true);
	}

	private static void registerNumberConversions(TemplateExpertRegistry registry, boolean defaultConversion) {
		FormatNumberConversion conversion = new FormatNumberConversion();
		if (defaultConversion) {
			registry.registerDefaultConversion(FormatNumber.T, SimpleTypes.TYPE_INTEGER, SimpleTypes.TYPE_STRING, conversion);
			registry.registerDefaultConversion(FormatNumber.T, SimpleTypes.TYPE_LONG, SimpleTypes.TYPE_STRING, conversion);
			registry.registerDefaultConversion(FormatNumber.T, SimpleTypes.TYPE_FLOAT, SimpleTypes.TYPE_STRING, conversion);
			registry.registerDefaultConversion(FormatNumber.T, SimpleTypes.TYPE_DOUBLE, SimpleTypes.TYPE_STRING, conversion);
			registry.registerDefaultConversion(FormatNumber.T, SimpleTypes.TYPE_DECIMAL, SimpleTypes.TYPE_STRING, conversion);
		} else {
			registry.registerConversion(FormatNumber.T, SimpleTypes.TYPE_INTEGER, SimpleTypes.TYPE_STRING, conversion);
			registry.registerConversion(FormatNumber.T, SimpleTypes.TYPE_LONG, SimpleTypes.TYPE_STRING, conversion);
			registry.registerConversion(FormatNumber.T, SimpleTypes.TYPE_FLOAT, SimpleTypes.TYPE_STRING, conversion);
			registry.registerConversion(FormatNumber.T, SimpleTypes.TYPE_DOUBLE, SimpleTypes.TYPE_STRING, conversion);
			registry.registerConversion(FormatNumber.T, SimpleTypes.TYPE_DECIMAL, SimpleTypes.TYPE_STRING, conversion);
		}
	}

	private static void registerValueDescriptors(TemplateExpertRegistry registry) {
		registry.registerVdEvaluator(dev.hiconic.template.model.core.vd.ExpressionBlock.T,
				new dev.hiconic.template.impl.vd.ExpressionBlockEvaluator());
		registry.registerVdEvaluator(dev.hiconic.template.model.core.vd.Bind.T,
				new dev.hiconic.template.impl.vd.BindEvaluator());
		registry.registerVdEvaluator(dev.hiconic.template.model.core.vd.TernaryConditional.T,
				new dev.hiconic.template.impl.vd.TernaryConditionalEvaluator());
		registry.registerVdEvaluator(dev.hiconic.template.model.core.vd.If.T,
				new dev.hiconic.template.impl.vd.IfEvaluator());
		registry.registerVdEvaluator(dev.hiconic.template.model.core.vd.Each.T,
				new dev.hiconic.template.impl.vd.EachEvaluator());
		registry.registerVdEvaluator(dev.hiconic.template.model.core.vd.EmitValue.T,
				new dev.hiconic.template.impl.vd.EmitValueEvaluator());
		registry.registerVdEvaluator(dev.hiconic.template.model.core.vd.MapValue.T,
				new dev.hiconic.template.impl.vd.MapValueEvaluator());
		registry.registerVdEvaluator(dev.hiconic.template.model.core.vd.WhileValue.T,
				new dev.hiconic.template.impl.vd.WhileValueEvaluator());
		registry.registerVdEvaluator(dev.hiconic.template.model.core.vd.RepeatValue.T,
				new dev.hiconic.template.impl.vd.RepeatValueEvaluator());
		registry.registerVdEvaluator(dev.hiconic.template.model.core.vd.SwitchValue.T,
				new dev.hiconic.template.impl.vd.SwitchValueEvaluator());
		registry.registerVdEvaluator(dev.hiconic.template.model.core.vd.LoopBreak.T,
				new dev.hiconic.template.impl.vd.LoopControlEvaluator<>());
		registry.registerVdEvaluator(dev.hiconic.template.model.core.vd.LoopContinue.T,
				new dev.hiconic.template.impl.vd.LoopControlEvaluator<>());
		registry.registerVdEvaluator(dev.hiconic.template.model.core.vd.Assign.T,
				new dev.hiconic.template.impl.vd.AssignEvaluator());
		registry.registerVdEvaluator(dev.hiconic.template.model.core.vd.AppendValue.T,
				new dev.hiconic.template.impl.vd.CollectionEditEvaluator<>());
		registry.registerVdEvaluator(dev.hiconic.template.model.core.vd.InsertValue.T,
				new dev.hiconic.template.impl.vd.CollectionEditEvaluator<>());
		registry.registerVdEvaluator(dev.hiconic.template.model.core.vd.AddToSet.T,
				new dev.hiconic.template.impl.vd.CollectionEditEvaluator<>());
		registry.registerVdEvaluator(dev.hiconic.template.model.core.vd.PutValue.T,
				new dev.hiconic.template.impl.vd.CollectionEditEvaluator<>());
		registry.registerVdEvaluator(dev.hiconic.template.model.core.vd.RemoveValue.T,
				new dev.hiconic.template.impl.vd.CollectionEditEvaluator<>());
		registry.registerVdEvaluator(dev.hiconic.template.model.core.vd.RemoveAtValue.T,
				new dev.hiconic.template.impl.vd.CollectionEditEvaluator<>());
		registry.registerVdEvaluator(And.T, new AndEvaluator());
		registry.registerVdEvaluator(Or.T, new OrEvaluator());
		registry.registerVdEvaluator(Not.T, new NotEvaluator());
		registry.registerVdEvaluator(Eq.T, new EqEvaluator());
		registry.registerVdEvaluator(Ne.T, new NeEvaluator());
		registry.registerVdEvaluator(Gt.T, new GtEvaluator());
		registry.registerVdEvaluator(Ge.T, new GeEvaluator());
		registry.registerVdEvaluator(Lt.T, new LtEvaluator());
		registry.registerVdEvaluator(Le.T, new LeEvaluator());
		registry.registerVdEvaluator(Like.T, new LikeEvaluator());
		registry.registerVdEvaluator(Concat.T, new ConcatEvaluator());
		registry.registerVdEvaluator(Size.T, new SizeEvaluator());
		registry.registerVdEvaluator(Contains.T, new ContainsEvaluator());
		registry.registerVdEvaluator(ContainsKey.T, new ContainsKeyEvaluator());
		registry.registerVdEvaluator(ContainsValue.T, new ContainsValueEvaluator());
		registry.registerVdEvaluator(Add.T, new AddEvaluator());
		registry.registerVdEvaluator(Subtract.T, new SubtractEvaluator());
		registry.registerVdEvaluator(Multiply.T, new MultiplyEvaluator());
		registry.registerVdEvaluator(Divide.T, new DivideEvaluator());
		registry.registerVdEvaluator(HtmlEsc.T, new ConversionEvaluator<>(registry));
		registry.registerVdEvaluator(XmlEsc.T, new ConversionEvaluator<>(registry));
		registry.registerVdEvaluator(JavaStrEsc.T, new ConversionEvaluator<>(registry));
		registry.registerVdEvaluator(JsStrEsc.T, new ConversionEvaluator<>(registry));
		registry.registerVdEvaluator(JsonEsc.T, new ConversionEvaluator<>(registry));
		registry.registerVdEvaluator(CssEsc.T, new ConversionEvaluator<>(registry));
		registry.registerVdEvaluator(UrlEsc.T, new ConversionEvaluator<>(registry));
		registry.registerVdEvaluator(NoEsc.T, new ConversionEvaluator<>(registry));
		registry.registerVdEvaluator(FormatDate.T, new ConversionEvaluator<>(registry));
		registry.registerVdEvaluator(FormatNumber.T, new ConversionEvaluator<>(registry));
		registry.registerVdEvaluator(Cast.T, new CastEvaluator());
		registry.registerVdEvaluator(TypeOf.T, new TypeOfEvaluator());
		registry.registerVdEvaluator(DeclaredTypeOf.T, new DeclaredTypeOfEvaluator());
		registry.registerVdEvaluator(Is.T, new IsEvaluator());
		registry.registerVdEvaluator(AssignableTo.T, new AssignableToEvaluator());
	}
}

package dev.hiconic.template.impl.parser;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.braintribe.model.generic.reflection.EntityType;

import dev.hiconic.template.model.core.DirectiveFormDefinition;
import dev.hiconic.template.model.core.ExpressionBindingDefinition;
import dev.hiconic.template.model.core.decl.DeclareInstruction;
import dev.hiconic.template.model.core.decl.Var;
import dev.hiconic.template.model.core.instr.BlockNode;
import dev.hiconic.template.model.core.instr.Break;
import dev.hiconic.template.model.core.instr.Continue;
import dev.hiconic.template.model.core.instr.ForEach;
import dev.hiconic.template.model.core.instr.ForEachEntry;
import dev.hiconic.template.model.core.instr.If;
import dev.hiconic.template.model.core.instr.RenderTemplate;
import dev.hiconic.template.model.core.instr.Repeat;
import dev.hiconic.template.model.core.instr.Switch;
import dev.hiconic.template.model.core.instr.While;

/** Standard directive vocabulary; the parser consumes only these modeled structural facts. */
public final class StandardDirectiveForms {
	private StandardDirectiveForms() {}

	public static List<DirectiveFormDefinition> definitions() {
		Map<String, DirectiveFormDefinition> forms = new LinkedHashMap<>();
		add(forms, "if", If.T);
		add(forms, "foreach", ForEach.T, binding(1, 0, "element", "block"));
		add(forms, "forEachEntry", ForEachEntry.T);
		add(forms, "while", While.T);
		add(forms, "repeat", Repeat.T);
		add(forms, "renderTemplate", RenderTemplate.T);
		add(forms, "switch", Switch.T);
		add(forms, "break", Break.T);
		add(forms, "continue", Continue.T);
		add(forms, "let", Var.T);
		add(forms, "const", Var.T);
		add(forms, "declareInstruction", DeclareInstruction.T).setPredeclare(true);
		for (String name : List.of("end", "else", "empty", "default", "case", "when"))
			marker(forms, name, name.equals("end"));
		return List.copyOf(forms.values());
	}

	private static DirectiveFormDefinition add(Map<String, DirectiveFormDefinition> forms, String name, EntityType<?> type) {
		return add(forms, name, type, null);
	}

	private static DirectiveFormDefinition add(Map<String, DirectiveFormDefinition> forms, String name,
			EntityType<?> type, ExpressionBindingDefinition binding) {
		DirectiveFormDefinition form = DirectiveFormDefinition.T.create();
		form.setName(name);
		form.setDescriptorType(type.getTypeSignature());
		form.setBlockStart(BlockNode.T.isAssignableFrom(type));
		form.setBinding(binding);
		forms.put(name, form);
		return form;
	}

	private static void marker(Map<String, DirectiveFormDefinition> forms, String name, boolean endsBlock) {
		DirectiveFormDefinition form = DirectiveFormDefinition.T.create();
		form.setName(name);
		form.setBlockMarker(true);
		form.setEndsBlock(endsBlock);
		forms.put(name, form);
	}

	private static ExpressionBindingDefinition binding(int name, int source, String projection, String lifetime) {
		ExpressionBindingDefinition binding = ExpressionBindingDefinition.T.create();
		binding.setNameArgument(name);
		binding.setSourceArgument(source);
		binding.setTypeProjection(projection);
		binding.setLifetime(lifetime);
		return binding;
	}
}

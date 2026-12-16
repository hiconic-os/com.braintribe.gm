package dev.hiconic.template.impl.vd;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.braintribe.gm.model.reason.Maybe;
import com.braintribe.gm.model.reason.essential.InvalidArgument;
import com.braintribe.model.generic.reflection.Property;
import com.braintribe.model.generic.value.ValueDescriptor;

import dev.hiconic.template.api.TemplateEvaluationContext;
import dev.hiconic.template.api.VdEvaluator;
import dev.hiconic.template.impl.TemplateValues;
import dev.hiconic.template.model.core.instr.PropertyAssignmentTarget;
import dev.hiconic.template.model.core.instr.VariableAssignmentTarget;
import dev.hiconic.template.model.core.vd.AddToSet;
import dev.hiconic.template.model.core.vd.AppendValue;
import dev.hiconic.template.model.core.vd.CollectionEdit;
import dev.hiconic.template.model.core.vd.InsertValue;
import dev.hiconic.template.model.core.vd.PutValue;
import dev.hiconic.template.model.core.vd.RemoveAtValue;
import dev.hiconic.template.model.core.vd.RemoveValue;

public class CollectionEditEvaluator<N extends CollectionEdit> implements VdEvaluator<N, Object> {
	@Override
	@SuppressWarnings({"rawtypes", "unchecked"})
	public Maybe<Object> transform(TemplateEvaluationContext context, N edit) {
		Object target = edit.getTarget() instanceof VariableAssignmentTarget variable
				? context.getVariable(variable.getSymbol())
				: edit.getTarget() instanceof PropertyAssignmentTarget property
						? context.evaluate(property.getPath()) : null;
		if (target == null)
			return Maybe.empty(InvalidArgument.create("Collection mutation target is null or unsupported"));
		Object value = argument(context, edit, CollectionEdit.value.property());
		Object key = argument(context, edit, CollectionEdit.key.property());
		Object index = argument(context, edit, CollectionEdit.index.property());
		if (edit instanceof AppendValue && target instanceof List list) list.add(value);
		else if (edit instanceof InsertValue && target instanceof List list && index instanceof Integer i) {
			if (i < 0 || i > list.size()) return Maybe.empty(InvalidArgument.create("Insert index out of bounds: " + i));
			list.add(i, value);
		} else if (edit instanceof AddToSet && target instanceof Set set) set.add(value);
		else if (edit instanceof PutValue && target instanceof Map map) map.put(key, value);
		else if (edit instanceof RemoveAtValue && target instanceof List list && index instanceof Integer i) {
			if (i < 0 || i >= list.size()) return Maybe.empty(InvalidArgument.create("Remove index out of bounds: " + i));
			list.remove((int) i);
		} else if (edit instanceof RemoveValue && target instanceof Map map) map.remove(value);
		else if (edit instanceof RemoveValue && target instanceof Collection collection) collection.remove(value);
		else return Maybe.empty(InvalidArgument.create("Unsupported collection mutation target"));
		return Maybe.complete(target);
	}

	private static Object argument(TemplateEvaluationContext context, CollectionEdit edit, Property property) {
		ValueDescriptor descriptor = property.getVdDirect(edit);
		return TemplateValues.evaluate(context, descriptor == null ? property.getDirect(edit) : descriptor);
	}
}

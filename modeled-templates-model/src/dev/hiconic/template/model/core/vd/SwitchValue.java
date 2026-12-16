package dev.hiconic.template.model.core.vd;

import java.util.List;

import com.braintribe.model.generic.annotation.meta.Alias;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.generic.reflection.PropertyLiteral;

/** Selects one expression branch and returns its value. */
@Alias("switch")
public interface SwitchValue extends ControlFlowExpression {
	EntityType<SwitchValue> T = EntityTypes.T(SwitchValue.class);
	PropertyLiteral selector = PropertyLiteral.of(T, "selector");

	Object getSelector();
	void setSelector(Object selector);
	List<SwitchChoice> getChoices();
	void setChoices(List<SwitchChoice> choices);
}

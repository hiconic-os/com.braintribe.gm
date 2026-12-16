package dev.hiconic.template.model.core.vd;

import com.braintribe.model.generic.GenericEntity;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.generic.reflection.PropertyLiteral;

/** One typed branch of a value-producing switch expression. */
public interface SwitchChoice extends GenericEntity {
	EntityType<SwitchChoice> T = EntityTypes.T(SwitchChoice.class);
	PropertyLiteral match = PropertyLiteral.of(T, "match");
	PropertyLiteral result = PropertyLiteral.of(T, "result");

	SwitchChoiceKind getKind();
	void setKind(SwitchChoiceKind kind);
	Object getMatch();
	void setMatch(Object match);
	Object getResult();
	void setResult(Object result);
}

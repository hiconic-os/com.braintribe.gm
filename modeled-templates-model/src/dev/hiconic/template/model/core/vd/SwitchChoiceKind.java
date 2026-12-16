package dev.hiconic.template.model.core.vd;

import com.braintribe.model.generic.base.EnumBase;
import com.braintribe.model.generic.reflection.EnumType;
import com.braintribe.model.generic.reflection.EnumTypes;

public enum SwitchChoiceKind implements EnumBase<SwitchChoiceKind> {
	CASE,
	WHEN,
	DEFAULT;

	public static final EnumType<SwitchChoiceKind> T = EnumTypes.T(SwitchChoiceKind.class);

	@Override
	public EnumType<SwitchChoiceKind> type() {
		return T;
	}
}

package dev.hiconic.template.api;

import dev.hiconic.template.model.core.MemberFunctionDefinition;
import dev.hiconic.template.model.core.vd.MemberCall;
import com.braintribe.model.generic.reflection.EntityType;

public record MemberFunctionBinding(MemberFunctionDefinition definition,
		EntityType<? extends MemberCall> invocationType) {}

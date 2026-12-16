package dev.hiconic.template.test.model;

import com.braintribe.model.generic.annotation.meta.PositionalArguments;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import dev.hiconic.template.model.core.vd.MemberCall;

@PositionalArguments("receiver")
public interface TestPersonMemberName extends MemberCall {
	EntityType<TestPersonMemberName> T = EntityTypes.T(TestPersonMemberName.class);
	TestPerson getReceiver();
	void setReceiver(TestPerson receiver);
}

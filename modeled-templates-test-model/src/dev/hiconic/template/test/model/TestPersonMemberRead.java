package dev.hiconic.template.test.model;

import com.braintribe.model.generic.annotation.meta.PositionalArguments;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import dev.hiconic.template.model.core.vd.MemberCall;

@PositionalArguments({"receiver", "key"})
public interface TestPersonMemberRead extends MemberCall {
	EntityType<TestPersonMemberRead> T = EntityTypes.T(TestPersonMemberRead.class);
	TestPerson getReceiver();
	void setReceiver(TestPerson receiver);
	String getKey();
	void setKey(String key);
}

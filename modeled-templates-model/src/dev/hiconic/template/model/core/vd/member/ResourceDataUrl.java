package dev.hiconic.template.model.core.vd.member;

import com.braintribe.model.generic.annotation.meta.PositionalArguments;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.generic.reflection.PropertyLiteral;
import com.braintribe.model.resource.Resource;

import dev.hiconic.template.model.core.vd.MemberCall;

/** A resource's contents encoded as a data URL. */
@PositionalArguments({"receiver"})
public interface ResourceDataUrl extends MemberCall {
    EntityType<ResourceDataUrl> T = EntityTypes.T(ResourceDataUrl.class);
    PropertyLiteral receiver = PropertyLiteral.of(T, "receiver");

    Resource getReceiver();
    void setReceiver(Resource receiver);
}

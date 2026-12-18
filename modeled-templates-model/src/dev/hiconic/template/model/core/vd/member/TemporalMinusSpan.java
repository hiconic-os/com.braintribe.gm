package dev.hiconic.template.model.core.vd.member;

import com.braintribe.model.generic.annotation.meta.PositionalArguments;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;

@PositionalArguments({"receiver", "span"})
public interface TemporalMinusSpan extends TemporalSpanCall {
    EntityType<TemporalMinusSpan> T = EntityTypes.T(TemporalMinusSpan.class);
}

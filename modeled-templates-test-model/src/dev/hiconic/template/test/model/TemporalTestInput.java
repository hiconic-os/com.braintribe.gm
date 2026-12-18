package dev.hiconic.template.test.model;

import com.braintribe.model.generic.GenericEntity;
import com.braintribe.model.generic.annotation.meta.Temporal;
import com.braintribe.model.generic.annotation.meta.TemporalType;
import com.braintribe.model.generic.annotation.meta.TimeZoneless;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;

public interface TemporalTestInput extends GenericEntity {
    EntityType<TemporalTestInput> T = EntityTypes.T(TemporalTestInput.class);

    @Temporal(TemporalType.DATE)
    @TimeZoneless
    java.util.Date getBirthday();
    void setBirthday(java.util.Date value);

    @Temporal(TemporalType.TIMESTAMP)
    java.util.Date getMeeting();
    void setMeeting(java.util.Date value);

    java.util.Date getUnspecified();
    void setUnspecified(java.util.Date value);
}

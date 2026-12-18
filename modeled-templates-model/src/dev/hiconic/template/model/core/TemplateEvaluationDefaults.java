package dev.hiconic.template.model.core;

import com.braintribe.model.generic.GenericEntity;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.EntityTypes;
import com.braintribe.model.generic.reflection.PropertyLiteral;

public interface TemplateEvaluationDefaults extends GenericEntity {
	EntityType<TemplateEvaluationDefaults> T = EntityTypes.T(TemplateEvaluationDefaults.class);

	PropertyLiteral locale = PropertyLiteral.of(T, "locale");
	PropertyLiteral zoneId = PropertyLiteral.of(T, "zoneId");
	PropertyLiteral datePattern = PropertyLiteral.of(T, "datePattern");
	PropertyLiteral temporalDatePattern = PropertyLiteral.of(T, "temporalDatePattern");
	PropertyLiteral temporalTimePattern = PropertyLiteral.of(T, "temporalTimePattern");
	PropertyLiteral temporalDateTimePattern = PropertyLiteral.of(T, "temporalDateTimePattern");
	PropertyLiteral numberPattern = PropertyLiteral.of(T, "numberPattern");

	String getLocale();
	void setLocale(String locale);

	String getZoneId();
	void setZoneId(String zoneId);

	String getDatePattern();
	void setDatePattern(String datePattern);
	String getTemporalDatePattern();
	void setTemporalDatePattern(String pattern);
	String getTemporalTimePattern();
	void setTemporalTimePattern(String pattern);
	String getTemporalDateTimePattern();
	void setTemporalDateTimePattern(String pattern);

	String getNumberPattern();
	void setNumberPattern(String numberPattern);
}

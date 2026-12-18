package dev.hiconic.template.impl;

import java.time.ZoneId;

import com.braintribe.gm.model.reason.Maybe;
import com.braintribe.gm.model.reason.ReasonException;
import com.braintribe.gm.model.reason.essential.InvalidArgument;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.GenericModelType;
import com.braintribe.model.generic.reflection.SimpleTypes;
import com.braintribe.model.meta.data.constraint.DateClipping;
import com.braintribe.model.meta.data.prompt.Temporal;
import com.braintribe.model.meta.data.prompt.TemporalType;
import com.braintribe.model.meta.data.prompt.TimeZoneless;
import com.braintribe.model.processing.meta.cmd.builders.PropertyMdResolver;
import com.braintribe.model.time.DateOffsetUnit;

import dev.hiconic.temporal.model.TemporalValue;
import com.braintribe.model.time.TimeSpan;
import com.braintribe.model.time.DateOffset;

/** The declared, visible template type of a persisted Date property. */
public final class TemplateTemporalProjection {
    private TemplateTemporalProjection() {}

    public static GenericModelType effectiveType(GenericModelType propertyType, PropertyMdResolver metadata) {
        if (propertyType != SimpleTypes.TYPE_DATE) return propertyType;
        TemporalType temporal = temporal(metadata);
        boolean local = metadata != null && metadata.is(TimeZoneless.T);
        return switch (temporal) {
            case DATE -> local ? dev.hiconic.temporal.model.LocalDate.T : dev.hiconic.temporal.model.Date.T;
            case TIME -> local ? dev.hiconic.temporal.model.LocalTime.T : dev.hiconic.temporal.model.Time.T;
            case TIMESTAMP -> local ? dev.hiconic.temporal.model.LocalDateTime.T : dev.hiconic.temporal.model.DateTime.T;
        };
    }

    private static TemporalType temporal(PropertyMdResolver metadata) {
        if (metadata == null) return TemporalType.TIMESTAMP;
        Temporal declared = metadata.meta(Temporal.T).exclusive();
        if (declared != null) return declared.getTemporalType();
        DateClipping clipping = metadata.meta(DateClipping.T).exclusive();
        if (clipping != null) {
            if (clipping.getLower() == DateOffsetUnit.day) return TemporalType.DATE;
            if (clipping.getUpper() == DateOffsetUnit.hour) return TemporalType.TIME;
        }
        return TemporalType.TIMESTAMP;
    }

    public static Object read(Object value, GenericModelType effectiveType, ZoneId zone) {
        if (value == null || !(value instanceof java.util.Date date) || !(effectiveType instanceof EntityType<?> type)
                || !isTemporal(type)) return value;
        TemporalValue result = (TemporalValue) type.create();
        result.setValue(new java.util.Date(date.getTime()));
        if (!isLocal(type)) result.setZoneId(zone.getId());
        return result;
    }

    public static Object write(Object value, GenericModelType effectiveType) {
        if (value == null || !(effectiveType instanceof EntityType<?> type)
                || !isTemporal(type)) return value;
        if (!(value instanceof TemporalValue temporal) || !type.isInstance(value))
            throw new ReasonException(InvalidArgument.create("Expected " + type.getTypeSignature() + " for temporal property"));
        if (temporal.getValue() == null)
            throw new ReasonException(InvalidArgument.create("Temporal value has no date value"));
        return new java.util.Date(temporal.getValue().getTime());
    }

    public static boolean isLocal(GenericModelType type) {
        return type == dev.hiconic.temporal.model.LocalDate.T || type == dev.hiconic.temporal.model.LocalTime.T
                || type == dev.hiconic.temporal.model.LocalDateTime.T;
    }

    public static boolean isTemporal(GenericModelType type) {
        return type instanceof EntityType<?> entityType
                && TemporalValue.class.isAssignableFrom(entityType.getJavaType());
    }

    public static Maybe<TemporalValue> shift(TemporalValue value, TimeSpan span, boolean subtract) {
        if (value == null || value.getValue() == null)
            return Maybe.empty(com.braintribe.gm.model.reason.essential.InvalidArgument.create("Temporal value is missing"));
        Maybe<java.util.Date> shifted = TemplateTimeOperations.shift(value.getValue(), span, subtract);
        if (shifted.isUnsatisfied()) return Maybe.empty(shifted.whyUnsatisfied());
        TemporalValue result = (TemporalValue) value.entityType().create();
        result.setValue(shifted.get());
        result.setZoneId(value.getZoneId());
        return Maybe.complete(result);
    }

    public static Maybe<TemporalValue> calendarShift(TemporalValue value, DateOffset offset, boolean subtract) {
        if (value == null || value.getValue() == null)
            return Maybe.empty(InvalidArgument.create("Temporal value is missing"));
        String zone = value.getZoneId() == null ? "UTC" : value.getZoneId();
        Maybe<java.util.Date> shifted = TemplateTimeOperations.calendarShift(value.getValue(), offset, zone, subtract);
        if (shifted.isUnsatisfied()) return Maybe.empty(shifted.whyUnsatisfied());
        TemporalValue result = (TemporalValue) value.entityType().create();
        result.setValue(shifted.get());
        result.setZoneId(value.getZoneId());
        return Maybe.complete(result);
    }
}

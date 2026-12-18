package dev.hiconic.template.impl.transform;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.Locale;

import com.braintribe.gm.model.reason.Maybe;
import com.braintribe.gm.model.reason.essential.InvalidArgument;

import dev.hiconic.temporal.model.TemporalValue;
import dev.hiconic.template.api.TemplateDefaults;
import dev.hiconic.template.api.TemplateEvaluationContext;
import dev.hiconic.template.api.ValueConversion;
import dev.hiconic.template.model.core.output.FormatDate;

/** Output conversion driven by the value's modeled temporal type. */
public final class FormatTemporalConversion implements ValueConversion<TemporalValue, FormatDate, String> {
    @Override
    public Maybe<String> convert(TemplateEvaluationContext context, TemporalValue input, FormatDate params) {
        if (input == null || input.getValue() == null) return Maybe.complete("");
        try {
            return Maybe.complete(format(context, input, params));
        } catch (IllegalArgumentException | java.time.DateTimeException e) {
            return Maybe.empty(InvalidArgument.create("Invalid temporal format or zone: " + e.getMessage()));
        }
    }

    private String format(TemplateEvaluationContext context, TemporalValue input, FormatDate params) {
        Locale locale = TemplateDefaults.locale(params.getLocale(), context.resolvedDefaults().locale());
        Kind kind = kind(input);
        String pattern = params.getPattern();
        if (pattern == null || pattern.isBlank()) {
            var defaults = context.resolvedDefaults().model();
            pattern = switch (kind) {
                case DATE -> defaults.getTemporalDatePattern();
                case TIME -> defaults.getTemporalTimePattern();
                case DATE_TIME -> defaults.getTemporalDateTimePattern();
            };
        }
        DateTimeFormatter formatter = pattern == null || pattern.isBlank()
                ? switch (kind) {
                    case DATE -> DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM);
                    case TIME -> DateTimeFormatter.ofLocalizedTime(FormatStyle.MEDIUM);
                    case DATE_TIME -> DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM);
                }
                : DateTimeFormatter.ofPattern(pattern);
        ZoneId zone = input.getZoneId() == null ? ZoneId.of("UTC") : ZoneId.of(input.getZoneId());
        return formatter.withLocale(locale).withZone(zone).format(input.getValue().toInstant());
    }

    private static Kind kind(TemporalValue value) {
        if (value instanceof dev.hiconic.temporal.model.Date || value instanceof dev.hiconic.temporal.model.LocalDate)
            return Kind.DATE;
        if (value instanceof dev.hiconic.temporal.model.Time || value instanceof dev.hiconic.temporal.model.LocalTime)
            return Kind.TIME;
        return Kind.DATE_TIME;
    }

    private enum Kind { DATE, TIME, DATE_TIME }
}

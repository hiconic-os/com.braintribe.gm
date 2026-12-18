package dev.hiconic.template.impl;

import java.math.BigDecimal;
import java.time.DateTimeException;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Date;

import com.braintribe.gm.model.reason.Maybe;
import com.braintribe.gm.model.reason.essential.InvalidArgument;
import com.braintribe.model.time.DateOffset;
import com.braintribe.model.time.TimeSpan;
import com.braintribe.model.time.TimeUnit;

/** Time-line arithmetic and explicitly zoned calendar arithmetic for templates. */
public final class TemplateTimeOperations {
    private TemplateTimeOperations() {}

    public static Maybe<Date> shift(Date date, TimeSpan span, boolean subtract) {
        if (date == null || span == null) return invalid("Date and TimeSpan must be present");
        try {
            long millis = millis(span).longValueExact();
            return Maybe.complete(new Date(subtract ? Math.subtractExact(date.getTime(), millis)
                    : Math.addExact(date.getTime(), millis)));
        } catch (ArithmeticException | IllegalArgumentException e) {
            return invalid("TimeSpan cannot be applied to a millisecond-precision Date: " + e.getMessage());
        }
    }

    public static Maybe<TimeSpan> difference(Date left, Date right) {
        if (left == null || right == null) return invalid("Both dates must be present");
        try {
            long delta = Math.subtractExact(left.getTime(), right.getTime());
            double value = delta;
            if (BigDecimal.valueOf(value).compareTo(BigDecimal.valueOf(delta)) != 0)
                return invalid("Date difference cannot be represented without loss of precision");
            return Maybe.complete(TimeSpan.create(value, TimeUnit.milliSecond));
        } catch (ArithmeticException e) {
            return invalid("Date difference is outside the supported range");
        }
    }

    public static Maybe<TimeSpan> combine(TimeSpan left, TimeSpan right, boolean subtract) {
        if (left == null || right == null || left.getUnit() == null || right.getUnit() == null)
            return invalid("Both TimeSpans must have a value and unit");
        try {
            TimeUnit unit = left.getUnit().ordinal() <= right.getUnit().ordinal() ? left.getUnit() : right.getUnit();
            BigDecimal resultMillis = subtract ? millis(left).subtract(millis(right)) : millis(left).add(millis(right));
            BigDecimal result = resultMillis.divide(millisPerUnit(unit));
            double value = result.doubleValue();
            if (!Double.isFinite(value) || BigDecimal.valueOf(value).compareTo(result) != 0)
                return invalid("TimeSpan result cannot be represented without loss of precision");
            return Maybe.complete(TimeSpan.create(value, unit));
        } catch (IllegalArgumentException e) {
            return invalid(e.getMessage());
        }
    }

    public static Maybe<Date> calendarShift(Date date, DateOffset offset, String zone, boolean subtract) {
        if (date == null || offset == null || offset.getOffset() == null || zone == null || zone.isBlank())
            return invalid("Date, calendar offset and zone must be present");
        try {
            ZonedDateTime local = date.toInstant().atZone(ZoneId.of(zone));
            long amount = subtract ? -(long) offset.getValue() : offset.getValue();
            ZonedDateTime shifted = switch (offset.getOffset()) {
                case year -> local.plusYears(amount);
                case month -> local.plusMonths(amount);
                case day -> local.plusDays(amount);
                case hour -> local.plusHours(amount);
                case minute -> local.plusMinutes(amount);
                case second -> local.plusSeconds(amount);
                case millisecond -> local.plusNanos(Math.multiplyExact(amount, 1_000_000L));
            };
            return Maybe.complete(Date.from(shifted.toInstant()));
        } catch (DateTimeException | ArithmeticException e) {
            return invalid("Invalid calendar shift: " + e.getMessage());
        }
    }

    private static BigDecimal millis(TimeSpan span) {
        if (span.getUnit() == null || !Double.isFinite(span.getValue()))
            throw new IllegalArgumentException("TimeSpan requires a finite value and unit");
        BigDecimal value = BigDecimal.valueOf(span.getValue());
        return value.multiply(millisPerUnit(span.getUnit()));
    }

    private static BigDecimal millisPerUnit(TimeUnit unit) {
        return switch (unit) {
            case day -> BigDecimal.valueOf(86_400_000L);
            case hour -> BigDecimal.valueOf(3_600_000L);
            case minute -> BigDecimal.valueOf(60_000L);
            case second -> BigDecimal.valueOf(1_000L);
            case milliSecond -> BigDecimal.ONE;
            case microSecond -> new BigDecimal("0.001");
            case nanoSecond -> new BigDecimal("0.000001");
            case planckTime -> throw new IllegalArgumentException("Planck time is unsupported in templates");
        };
    }

    private static <T> Maybe<T> invalid(String message) {
        return Maybe.empty(InvalidArgument.create(message));
    }
}

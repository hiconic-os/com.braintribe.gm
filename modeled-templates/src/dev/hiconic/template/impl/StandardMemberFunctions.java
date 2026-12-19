package dev.hiconic.template.impl;

import java.math.BigDecimal;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Date;

import com.braintribe.gm.model.reason.Maybe;
import com.braintribe.gm.model.reason.essential.InvalidArgument;
import com.braintribe.gm.model.reason.essential.InternalError;
import com.braintribe.model.generic.reflection.EntityType;
import com.braintribe.model.generic.reflection.Property;
import com.braintribe.model.generic.reflection.SimpleTypes;
import com.braintribe.model.generic.value.ValueDescriptor;
import com.braintribe.model.resource.Resource;
import com.braintribe.model.time.DateOffset;
import com.braintribe.model.time.TimeSpan;

import dev.hiconic.template.api.MemberFunctionExpert;
import dev.hiconic.template.api.MemberFunctionTypes;
import dev.hiconic.template.api.TemplateEvaluationContext;
import dev.hiconic.template.api.TemplateExpertRegistry;
import dev.hiconic.template.model.core.MemberFunctionDefinition;
import dev.hiconic.template.model.core.MemberFunctionParameter;
import dev.hiconic.template.model.core.MemberTypePattern;
import dev.hiconic.template.model.core.vd.MemberCall;
import dev.hiconic.template.model.core.vd.member.*;

/** A small standard library. The registration is the single source for parsing and Explate. */
public final class StandardMemberFunctions {
    private StandardMemberFunctions() {}
    private static final int MAX_DATA_URL_BYTES = 16 * 1024 * 1024;
    /** Legacy collection operations whose modern spelling is a member call. */
    public static boolean supersedesGlobal(EntityType<?> type) {
        return type == dev.hiconic.template.model.core.vd.Size.T
                || type == dev.hiconic.template.model.core.vd.Contains.T
                || type == dev.hiconic.template.model.core.vd.ContainsKey.T
                || type == dev.hiconic.template.model.core.vd.ContainsValue.T
                || dev.hiconic.template.model.core.vd.CollectionEdit.T.isAssignableFrom(type);
    }

    public static boolean supersedesGlobal(String name) {
        return java.util.Set.of("size", "contains", "containsKey", "containsValue", "contains-key",
                "contains-value", "append", "insert", "addToSet", "add-to-set", "put", "remove",
                "removeAt", "remove-at").contains(name);
    }
    private static final MemberTypePattern STRING = MemberFunctionTypes.exact(SimpleTypes.TYPE_STRING.getTypeSignature());
    private static final MemberTypePattern INTEGER = MemberFunctionTypes.exact(SimpleTypes.TYPE_INTEGER.getTypeSignature());
    private static final MemberTypePattern BOOLEAN = MemberFunctionTypes.exact(SimpleTypes.TYPE_BOOLEAN.getTypeSignature());
    private static final MemberTypePattern DATE = MemberFunctionTypes.exact(SimpleTypes.TYPE_DATE.getTypeSignature());
    private static final MemberTypePattern SPAN = MemberFunctionTypes.exact(TimeSpan.T.getTypeSignature());
    private static final MemberTypePattern OFFSET = MemberFunctionTypes.exact(DateOffset.T.getTypeSignature());
    private static final MemberTypePattern T = MemberFunctionTypes.variable("T");
    private static final MemberTypePattern K = MemberFunctionTypes.variable("K");
    private static final MemberTypePattern V = MemberFunctionTypes.variable("V");

    public static void register(TemplateExpertRegistry registry) {
        for (var temporalType : java.util.List.of(dev.hiconic.temporal.model.Date.T,
                dev.hiconic.temporal.model.LocalDate.T, dev.hiconic.temporal.model.Time.T,
                dev.hiconic.temporal.model.LocalTime.T, dev.hiconic.temporal.model.DateTime.T,
                dev.hiconic.temporal.model.LocalDateTime.T)) {
            MemberTypePattern exactTemporal = MemberFunctionTypes.exact(temporalType.getTypeSignature());
            String id = temporalType.getShortName();
            register(registry, TemporalPlusSpan.T, "temporal." + id + ".plus", "plus", exactTemporal, exactTemporal,
                    null, false, "Move the temporal value by an exact TimeSpan.",
                    (c, call) -> asObject(TemplateTemporalProjection.shift(
                            (dev.hiconic.temporal.model.TemporalValue) value(c, call, "receiver"),
                            (TimeSpan) value(c, call, "span"), false)), parameter("span", SPAN));
            register(registry, TemporalMinusSpan.T, "temporal." + id + ".minus", "minus", exactTemporal, exactTemporal,
                    null, false, "Move the temporal value backwards by an exact TimeSpan.",
                    (c, call) -> asObject(TemplateTemporalProjection.shift(
                            (dev.hiconic.temporal.model.TemporalValue) value(c, call, "receiver"),
                            (TimeSpan) value(c, call, "span"), true)), parameter("span", SPAN));
            registerDefault(registry, TemporalFormat.T, "temporal." + id + ".format", "format", exactTemporal, STRING, null, false,
                    "Format a temporal value with an optional pattern; its type determines date, time and zone semantics.",
                    (context, call) -> asObject(new dev.hiconic.template.impl.transform.FormatTemporalConversion().convert(
                            context, (dev.hiconic.temporal.model.TemporalValue) value(context, call, "receiver"),
                            formatParams((String) value(context, call, "pattern"), (String) value(context, call, "locale")))),
                    optionalParameter("pattern", STRING), optionalParameter("locale", STRING));
            if (temporalType == dev.hiconic.temporal.model.Date.T || temporalType == dev.hiconic.temporal.model.LocalDate.T
                    || temporalType == dev.hiconic.temporal.model.DateTime.T || temporalType == dev.hiconic.temporal.model.LocalDateTime.T) {
                register(registry, TemporalPlusCalendar.T, "temporal." + id + ".plusCalendar", "plusCalendar",
                        exactTemporal, exactTemporal, null, false, "Move by calendar units in the value's zone.",
                        (c, call) -> asObject(TemplateTemporalProjection.calendarShift(
                                (dev.hiconic.temporal.model.TemporalValue) value(c, call, "receiver"),
                                (DateOffset) value(c, call, "offset"), false)), parameter("offset", OFFSET));
                register(registry, TemporalMinusCalendar.T, "temporal." + id + ".minusCalendar", "minusCalendar",
                        exactTemporal, exactTemporal, null, false, "Move backwards by calendar units in the value's zone.",
                        (c, call) -> asObject(TemplateTemporalProjection.calendarShift(
                                (dev.hiconic.temporal.model.TemporalValue) value(c, call, "receiver"),
                                (DateOffset) value(c, call, "offset"), true)), parameter("offset", OFFSET));
            }
        }
        register(registry, DatePlusSpan.T, "date.plus", "plus", DATE, DATE, null, false,
                "Move a date by an exact TimeSpan.",
                (c, call) -> asObject(TemplateTimeOperations.shift((Date) value(c, call, "receiver"),
                        (TimeSpan) value(c, call, "span"), false)), parameter("span", SPAN));
        register(registry, DateMinusSpan.T, "date.minus", "minus", DATE, DATE, null, false,
                "Move a date backwards by an exact TimeSpan.",
                (c, call) -> asObject(TemplateTimeOperations.shift((Date) value(c, call, "receiver"),
                        (TimeSpan) value(c, call, "span"), true)), parameter("span", SPAN));
        register(registry, DateFormat.T, "date.format", "format", DATE, STRING, null, false,
                "Format a raw Date with an optional pattern, locale, zone, and temporal shape.",
                (context, call) -> asObject(new dev.hiconic.template.impl.transform.FormatDateConversion().convert(
                        context, (Date) value(context, call, "receiver"), dateFormatParams(call, context))),
                optionalParameter("pattern", STRING), optionalParameter("locale", STRING),
                optionalParameter("zone", STRING), optionalParameter("zoneId", STRING),
                optionalParameter("temporal", STRING));
        register(registry, DateDifference.T, "date.difference", "difference", DATE, SPAN, null, false,
                "Exact time elapsed between two dates.",
                (c, call) -> asObject(TemplateTimeOperations.difference((Date) value(c, call, "receiver"),
                        (Date) value(c, call, "other"))), parameter("other", DATE));
        register(registry, DatePlusCalendar.T, "date.plusCalendar", "plusCalendar", DATE, DATE, null, false,
                "Move a date by calendar units in an explicit time zone.",
                (c, call) -> asObject(TemplateTimeOperations.calendarShift((Date) value(c, call, "receiver"),
                        (DateOffset) value(c, call, "offset"), (String) value(c, call, "zone"), false)),
                parameter("offset", OFFSET), parameter("zone", STRING));
        register(registry, DateMinusCalendar.T, "date.minusCalendar", "minusCalendar", DATE, DATE, null, false,
                "Move a date backwards by calendar units in an explicit time zone.",
                (c, call) -> asObject(TemplateTimeOperations.calendarShift((Date) value(c, call, "receiver"),
                        (DateOffset) value(c, call, "offset"), (String) value(c, call, "zone"), true)),
                parameter("offset", OFFSET), parameter("zone", STRING));
        register(registry, StringLength.T, "string.length", "length", STRING, INTEGER, null, false,
                "Number of characters in the string.", (c, call) -> Maybe.complete(((String) value(c, call, "receiver")).length()));
        register(registry, StringContains.T, "string.contains", "contains", STRING, BOOLEAN, null, false,
                "Whether the string contains the given text.", (c, call) -> Maybe.complete(((String) value(c, call, "receiver"))
                        .contains((String) value(c, call, "text"))), parameter("text", STRING));
        register(registry, StringHtmlEsc.T, "string.htmlEsc", "htmlEsc", STRING,
                MemberFunctionTypes.exact(dev.hiconic.template.model.core.output.HtmlOutput.T.getTypeSignature()), null, false,
                "Escape text for HTML content.", (c, call) -> asObject(new dev.hiconic.template.impl.transform.HtmlEscaper()
                        .convert(c, (String) value(c, call, "receiver"), dev.hiconic.template.model.core.output.HtmlEsc.T.create())));
        register(registry, StringXmlEsc.T, "string.xmlEsc", "xmlEsc", STRING,
                MemberFunctionTypes.exact(dev.hiconic.template.model.core.output.XmlOutput.T.getTypeSignature()), null, false,
                "Escape text for XML content.", (c, call) -> asObject(new dev.hiconic.template.impl.transform.XmlEscaper()
                        .convert(c, (String) value(c, call, "receiver"), dev.hiconic.template.model.core.output.XmlEsc.T.create())));
        register(registry, StringJsonEsc.T, "string.jsonEsc", "jsonEsc", STRING,
                MemberFunctionTypes.exact(dev.hiconic.template.model.core.output.JsonOutput.T.getTypeSignature()), null, false,
                "Escape text for JSON string content.", (c, call) -> asObject(new dev.hiconic.template.impl.transform.JsonEscaper()
                        .convert(c, (String) value(c, call, "receiver"), dev.hiconic.template.model.core.output.JsonEsc.T.create())));
        register(registry, StringCssEsc.T, "string.cssEsc", "cssEsc", STRING,
                MemberFunctionTypes.exact(dev.hiconic.template.model.core.output.CssOutput.T.getTypeSignature()), null, false,
                "Escape text for CSS content.", (c, call) -> asObject(new dev.hiconic.template.impl.transform.CssEscaper()
                        .convert(c, (String) value(c, call, "receiver"), dev.hiconic.template.model.core.output.CssEsc.T.create())));
        register(registry, StringJavaStrEsc.T, "string.javaStrEsc", "javaStrEsc", STRING,
                MemberFunctionTypes.exact(dev.hiconic.template.model.core.output.JavaLiteralOutput.T.getTypeSignature()), null, false,
                "Escape a Java string literal's content.", (c, call) -> asObject(new dev.hiconic.template.impl.transform.JavaLiteralEscaper()
                        .convert(c, (String) value(c, call, "receiver"), dev.hiconic.template.model.core.output.JavaStrEsc.T.create())));
        register(registry, StringJsStrEsc.T, "string.jsStrEsc", "jsStrEsc", STRING,
                MemberFunctionTypes.exact(dev.hiconic.template.model.core.output.JavaScriptOutput.T.getTypeSignature()), null, false,
                "Escape JavaScript string content.", (c, call) -> asObject(new dev.hiconic.template.impl.transform.JavaScriptEscaper()
                        .convert(c, (String) value(c, call, "receiver"), dev.hiconic.template.model.core.output.JsStrEsc.T.create())));
        register(registry, StringUrlEsc.T, "string.urlEsc", "urlEsc", STRING,
                MemberFunctionTypes.exact(dev.hiconic.template.model.core.output.UrlComponentOutput.T.getTypeSignature()), null, false,
                "Encode a URL component.", (c, call) -> asObject(new dev.hiconic.template.impl.transform.UrlComponentEscaper()
                        .convert(c, (String) value(c, call, "receiver"), dev.hiconic.template.model.core.output.UrlEsc.T.create())));
        register(registry, StringNoEsc.T, "string.noEsc", "noEsc", STRING,
                MemberFunctionTypes.exact(dev.hiconic.template.model.core.output.RawOutput.T.getTypeSignature()), null, false,
                "Emit raw text only when permitted by the template policy.",
                (c, call) -> asObject(new dev.hiconic.template.impl.transform.NoEscapeConversion()
                        .convert(c, (String) value(c, call, "receiver"), dev.hiconic.template.model.core.output.NoEsc.T.create())));
        register(registry, NumberAbs.T, "number.abs", "abs", MemberFunctionTypes.number(), MemberFunctionTypes.variable("R"), null, false,
                "Absolute value of a number.", (c, call) -> {
                    Object number = value(c, call, "receiver");
                    if (number instanceof Integer n) return Maybe.complete(Math.abs(n));
                    if (number instanceof Long n) return Maybe.complete(Math.abs(n));
                    if (number instanceof Float n) return Maybe.complete(Math.abs(n));
                    if (number instanceof Double n) return Maybe.complete(Math.abs(n));
                    return Maybe.complete(((BigDecimal) number).abs());
                });
        registerDefault(registry, dev.hiconic.template.model.core.vd.member.NumberFormat.T,
                "number.format", "format", MemberFunctionTypes.number(), STRING, null, false,
                "Format a number with an optional pattern or the configured default.",
                (context, call) -> asObject(new dev.hiconic.template.impl.transform.FormatNumberConversion().convert(
                        context, (Number) value(context, call, "receiver"),
                        numberFormatParams((String) value(context, call, "pattern"), (String) value(context, call, "locale")))),
                optionalParameter("pattern", STRING), optionalParameter("locale", STRING));
        register(registry, ResourceDataUrl.T, "resource.dataUrl", "dataUrl",
                MemberFunctionTypes.exact(Resource.T.getTypeSignature()), STRING, null, false,
                "Encode the resource as a Base64 data URL for an HTML attribute.",
                (context, call) -> dataUrl((Resource) value(context, call, "receiver")));
        MemberTypePattern list = MemberFunctionTypes.list(T);
        register(registry, ListSize.T, "list.size", "size", list, INTEGER, null, false,
                "Number of elements.", (c, call) -> Maybe.complete(((List<?>) value(c, call, "receiver")).size()));
        register(registry, ListGet.T, "list.get", "get", list, T, "[]", false,
                "Element at a zero-based index; also list[index].", (c, call) -> {
                    List<?> values = (List<?>) value(c, call, "receiver"); int i = (Integer) value(c, call, "index");
                    return i < 0 || i >= values.size() ? invalid("List index out of bounds: " + i) : Maybe.complete(values.get(i));
                }, parameter("index", INTEGER));
        register(registry, ListContains.T, "list.contains", "contains", list, BOOLEAN, null, false,
                "Whether the list contains a value.", (c, call) -> Maybe.complete(((List<?>) value(c, call, "receiver"))
                        .contains(value(c, call, "value"))), parameter("value", T));
        register(registry, ListAdd.T, "list.add", "add", list, list, null, true,
                "Append a value to the list.", (c, call) -> { List<Object> values = cast(value(c, call, "receiver"));
                    values.add(value(c, call, "value")); return Maybe.complete(values); }, parameter("value", T));
        register(registry, ListInsert.T, "list.insert", "insert", list, list, null, true,
                "Insert a value before a zero-based index.", (c, call) -> {
                    List<Object> values = cast(value(c, call, "receiver")); int i = (Integer) value(c, call, "index");
                    if (i < 0 || i > values.size()) return invalid("List index out of bounds: " + i);
                    values.add(i, value(c, call, "value")); return Maybe.complete(values);
                }, parameter("index", INTEGER), parameter("value", T));
        register(registry, ListRemove.T, "list.remove", "remove", list, list, null, true,
                "Remove the first matching value from the list.", (c, call) -> {
                    List<Object> values = cast(value(c, call, "receiver"));
                    values.remove(value(c, call, "value")); return Maybe.complete(values);
                }, parameter("value", T));
        register(registry, ListSet.T, "list.set", "set", list, list, "[]=", true,
                "Replace an element; also list[index] = value.", (c, call) -> {
                    List<Object> values = cast(value(c, call, "receiver")); int i = (Integer) value(c, call, "index");
                    if (i < 0 || i >= values.size()) return invalid("List index out of bounds: " + i);
                    values.set(i, value(c, call, "value")); return Maybe.complete(values);
                }, parameter("index", INTEGER), parameter("value", T));
        register(registry, ListRemoveAt.T, "list.removeAt", "removeAt", list, list, null, true,
                "Remove an element by index.", (c, call) -> {
                    List<Object> values = cast(value(c, call, "receiver")); int i = (Integer) value(c, call, "index");
                    if (i < 0 || i >= values.size()) return invalid("List index out of bounds: " + i);
                    values.remove(i); return Maybe.complete(values);
                }, parameter("index", INTEGER));
        MemberTypePattern set = MemberFunctionTypes.set(T);
        register(registry, SetSize.T, "set.size", "size", set, INTEGER, null, false,
                "Number of distinct values.", (c, call) -> Maybe.complete(((Set<?>) value(c, call, "receiver")).size()));
        register(registry, SetContains.T, "set.contains", "contains", set, BOOLEAN, null, false,
                "Whether the set contains a value.", (c, call) -> Maybe.complete(((Set<?>) value(c, call, "receiver"))
                        .contains(value(c, call, "value"))), parameter("value", T));
        register(registry, SetAdd.T, "set.add", "add", set, set, null, true,
                "Add a value to the set.", (c, call) -> { Set<Object> values = cast(value(c, call, "receiver"));
                    values.add(value(c, call, "value")); return Maybe.complete(values); }, parameter("value", T));
        register(registry, SetRemove.T, "set.remove", "remove", set, set, null, true,
                "Remove a value from the set.", (c, call) -> { Set<Object> values = cast(value(c, call, "receiver"));
                    values.remove(value(c, call, "value")); return Maybe.complete(values); }, parameter("value", T));
        MemberTypePattern map = MemberFunctionTypes.map(K, V);
        register(registry, MapSize.T, "map.size", "size", map, INTEGER, null, false,
                "Number of entries.", (c, call) -> Maybe.complete(((Map<?, ?>) value(c, call, "receiver")).size()));
        register(registry, MapGet.T, "map.get", "get", map, V, "[]", false,
                "Value for a key; also map[key].", (c, call) -> Maybe.complete(((Map<?, ?>) value(c, call, "receiver"))
                        .get(value(c, call, "key"))), parameter("key", K));
        register(registry, MapContainsKey.T, "map.containsKey", "containsKey", map, BOOLEAN, null, false,
                "Whether the map contains a key.", (c, call) -> Maybe.complete(((Map<?, ?>) value(c, call, "receiver"))
                        .containsKey(value(c, call, "key"))), parameter("key", K));
        register(registry, MapContainsValue.T, "map.containsValue", "containsValue", map, BOOLEAN, null, false,
                "Whether the map contains a value.", (c, call) -> Maybe.complete(((Map<?, ?>) value(c, call, "receiver"))
                        .containsValue(value(c, call, "value"))), parameter("value", V));
        register(registry, MapPut.T, "map.put", "put", map, map, "[]=", true,
                "Put a value for a key; also map[key] = value.", (c, call) -> {
                    Map<Object, Object> values = cast(value(c, call, "receiver"));
                    values.put(value(c, call, "key"), value(c, call, "value")); return Maybe.complete(values);
                }, parameter("key", K), parameter("value", V));
        register(registry, MapRemove.T, "map.remove", "remove", map, map, null, true,
                "Remove an entry by key.", (c, call) -> { Map<Object, Object> values = cast(value(c, call, "receiver"));
                    values.remove(value(c, call, "key")); return Maybe.complete(values); }, parameter("key", K));
    }

    private static Object value(TemplateEvaluationContext context, MemberCall call, String name) {
        Property property = call.entityType().findProperty(name);
        ValueDescriptor descriptor = property.getVdDirect(call);
        return TemplateValues.evaluate(context, descriptor == null ? property.getDirect(call) : descriptor);
    }

    private static dev.hiconic.template.model.core.output.FormatDate formatParams(String pattern, String locale) {
        var params = dev.hiconic.template.model.core.output.FormatDate.T.create();
        params.setPattern(pattern);
        params.setLocale(locale);
        return params;
    }
    private static dev.hiconic.template.model.core.output.FormatDate dateFormatParams(DateFormat call, TemplateEvaluationContext context) {
        var params = formatParams((String) value(context, call, "pattern"), (String) value(context, call, "locale"));
        params.setZone((String) value(context, call, "zone"));
        params.setZoneId((String) value(context, call, "zoneId"));
        params.setTemporal((String) value(context, call, "temporal"));
        return params;
    }
    private static dev.hiconic.template.model.core.output.FormatNumber numberFormatParams(String pattern, String locale) {
        var params = dev.hiconic.template.model.core.output.FormatNumber.T.create();
        params.setPattern(pattern);
        params.setLocale(locale);
        return params;
    }
    private static Maybe<Object> dataUrl(Resource resource) {
        if (resource == null)
            return invalid("Cannot create a data URL from a null resource");
        String mimeType = resource.getMimeType();
        if (mimeType == null || !mimeType.matches("[A-Za-z0-9!#$&^_.+-]+/[A-Za-z0-9!#$&^_.+-]+"))
            return invalid("Resource dataUrl() requires a valid MIME type without parameters");
        Long size = resource.getFileSize();
        if (size != null && size > MAX_DATA_URL_BYTES)
            return invalid("Resource is too large for a data URL (limit: 16 MiB)");
        try (InputStream stream = resource.openStream()) {
            byte[] content = stream.readNBytes(MAX_DATA_URL_BYTES + 1);
            if (content.length > MAX_DATA_URL_BYTES)
                return invalid("Resource is too large for a data URL (limit: 16 MiB)");
            return Maybe.complete("data:" + mimeType + ";base64," + Base64.getEncoder().encodeToString(content));
        } catch (IOException | RuntimeException e) {
            return InternalError.from(e, "Could not read resource for dataUrl()").asMaybe();
        }
    }
    @SuppressWarnings("unchecked") private static <T> T cast(Object value) { return (T) value; }
    private static <T> Maybe<T> invalid(String message) { return Maybe.empty(InvalidArgument.create(message)); }
    @SuppressWarnings("unchecked") private static Maybe<Object> asObject(Maybe<?> result) { return (Maybe<Object>) result; }
    private static MemberFunctionParameter parameter(String name, MemberTypePattern type) {
        MemberFunctionParameter p = MemberFunctionParameter.T.create(); p.setName(name); p.setPropertyName(name); p.setType(type); return p;
    }
    private static MemberFunctionParameter optionalParameter(String name, MemberTypePattern type) {
        MemberFunctionParameter p = parameter(name, type); p.setOptional(true); return p;
    }
    private static <C extends MemberCall> void register(TemplateExpertRegistry registry, EntityType<C> invocationType,
            String id, String name, MemberTypePattern receiver, MemberTypePattern result, String operator,
            boolean writes, String description, MemberFunctionExpert<C> expert, MemberFunctionParameter... parameters) {
        register(registry, invocationType, id, name, receiver, result, operator, writes, false, description, expert, parameters);
    }
    private static <C extends MemberCall> void registerDefault(TemplateExpertRegistry registry, EntityType<C> invocationType,
            String id, String name, MemberTypePattern receiver, MemberTypePattern result, String operator,
            boolean writes, String description, MemberFunctionExpert<C> expert, MemberFunctionParameter... parameters) {
        register(registry, invocationType, id, name, receiver, result, operator, writes, true, description, expert, parameters);
    }
    private static <C extends MemberCall> void register(TemplateExpertRegistry registry, EntityType<C> invocationType,
            String id, String name, MemberTypePattern receiver, MemberTypePattern result, String operator,
            boolean writes, boolean defaultConversion, String description, MemberFunctionExpert<C> expert, MemberFunctionParameter... parameters) {
        MemberFunctionDefinition definition = MemberFunctionDefinition.T.create();
        definition.setFunctionId(id); definition.setName(name); definition.setInvocationType(invocationType.getTypeSignature());
        definition.setReceiverProperty("receiver"); definition.setReceiverType(receiver); definition.setResultType(result);
        definition.setOperator(operator); definition.setWritesReceiver(writes); definition.setDefaultConversion(defaultConversion);
        definition.setDescription(description);
        definition.setParameters(List.of(parameters));
        if (operator != null) definition.setOperatorProperties(List.of(parameters).stream().map(MemberFunctionParameter::getPropertyName).toList());
        registry.registerMemberFunction(invocationType, definition, expert);
    }
}

package dev.hiconic.template.api;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.braintribe.model.generic.GMF;
import com.braintribe.model.generic.reflection.GenericModelType;
import com.braintribe.model.generic.reflection.ListType;
import com.braintribe.model.generic.reflection.MapType;
import com.braintribe.model.generic.reflection.SetType;
import com.braintribe.model.generic.reflection.SimpleTypes;

import dev.hiconic.template.model.core.MemberTypePattern;

/** Unifies modeled member signatures with reflected types, including collection parameters. */
public final class MemberFunctionTypes {
	private MemberFunctionTypes() {}

	public static MemberTypePattern exact(String typeSignature) { return pattern("exact", typeSignature); }
	public static MemberTypePattern variable(String name) { return pattern("variable", name); }
	public static MemberTypePattern number() { return number("R"); }
	public static MemberTypePattern number(String variableName) { return pattern("number", variableName); }
	public static MemberTypePattern list(MemberTypePattern element) { return pattern("list", null, element); }
	public static MemberTypePattern set(MemberTypePattern element) { return pattern("set", null, element); }
	public static MemberTypePattern map(MemberTypePattern key, MemberTypePattern value) {
		return pattern("map", null, key, value);
	}

	private static MemberTypePattern pattern(String kind, String name, MemberTypePattern... arguments) {
		MemberTypePattern pattern = MemberTypePattern.T.create();
		pattern.setKind(kind);
		pattern.setName(name);
		pattern.setArguments(List.of(arguments));
		return pattern;
	}

	public static Map<String, GenericModelType> bind(MemberTypePattern receiver, GenericModelType actual) {
		Map<String, GenericModelType> variables = new HashMap<>();
		return match(receiver, actual, variables) ? variables : null;
	}

	public static boolean match(MemberTypePattern pattern, GenericModelType actual,
			Map<String, GenericModelType> variables) {
		if (pattern == null || actual == null) return false;
		List<MemberTypePattern> args = pattern.getArguments();
		return switch (pattern.getKind()) {
			case "exact" -> {
				GenericModelType expected = GMF.getTypeReflection().findType(pattern.getName());
				yield expected != null && expected.isAssignableFrom(actual);
			}
			case "variable" -> {
				GenericModelType previous = variables.putIfAbsent(pattern.getName(), actual);
				yield previous == null || previous == actual;
			}
			case "number" -> {
				if (!isNumber(actual)) yield false;
				if (pattern.getName() != null) variables.put(pattern.getName(), actual);
				yield true;
			}
			case "list" -> actual instanceof ListType list && args.size() == 1
					&& match(args.get(0), list.getCollectionElementType(), variables);
			case "set" -> actual instanceof SetType set && args.size() == 1
					&& match(args.get(0), set.getCollectionElementType(), variables);
			case "map" -> actual instanceof MapType map && args.size() == 2
					&& match(args.get(0), map.getKeyType(), variables)
					&& match(args.get(1), map.getValueType(), variables);
			default -> throw new IllegalArgumentException("Unknown member type pattern: " + pattern.getKind());
		};
	}

	public static GenericModelType resolve(MemberTypePattern pattern, Map<String, GenericModelType> variables) {
		if (pattern == null) return null;
		List<MemberTypePattern> args = pattern.getArguments();
		return switch (pattern.getKind()) {
			case "exact" -> GMF.getTypeReflection().findType(pattern.getName());
			case "variable" -> variables.get(pattern.getName());
			case "number" -> null;
			case "list" -> {
				GenericModelType element = resolve(args.get(0), variables);
				yield element == null ? null : GMF.getTypeReflection().getListType(element);
			}
			case "set" -> {
				GenericModelType element = resolve(args.get(0), variables);
				yield element == null ? null : GMF.getTypeReflection().getSetType(element);
			}
			case "map" -> {
				GenericModelType key = resolve(args.get(0), variables), value = resolve(args.get(1), variables);
				yield key == null || value == null ? null : GMF.getTypeReflection().getMapType(key, value);
			}
			default -> throw new IllegalArgumentException("Unknown member type pattern: " + pattern.getKind());
		};
	}

	private static boolean isNumber(GenericModelType type) {
		return type == SimpleTypes.TYPE_INTEGER || type == SimpleTypes.TYPE_LONG
				|| type == SimpleTypes.TYPE_FLOAT || type == SimpleTypes.TYPE_DOUBLE
				|| type == SimpleTypes.TYPE_DECIMAL;
	}
}

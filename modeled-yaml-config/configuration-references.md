# Named modeled configuration references

## Motivation

Modeled configuration is currently consumed by RX primarily through its entity
type. This is sufficient while an application has at most one configuration of
a given type, but it does not support sharing one of several named
configurations as a nested value of another configuration.

An example is a reusable external-user mapping which is used by both an OIDC
client and a JWT trust provider. Both consumers should refer to the same
modeled mapping instead of repeating its properties or introducing a separate
inventory-file concept.

## Existing foundation

`ModeledYamlConfiguration` already identifies configurations by

```text
(EntityType, useCase)
```

and already supports the filename structure

```text
$shortKebabName[~use-case][.disambiguator-priority].yaml
```

For example:

```text
external-user-mapping~entra.yaml
external-user-mapping~entra.platform-10.yaml
external-user-mapping~partner.yaml
```

All contributions with the same type and use case form one merge group.
Priority, disambiguator and artifact origin only order contributions inside
that group. Different use cases must never be merged with each other.

The missing capability is therefore not a new identity or inventory model. It
is the consistent exposure and use of the existing `useCase` dimension.

## RX configuration API

RX should expose the use case as an optional lookup dimension:

```java
<C extends GenericEntity> Maybe<C> readConfig(EntityType<C> type);

<C extends GenericEntity> Maybe<C> readConfig(
        EntityType<C> type,
        String useCase);
```

The existing overload remains equivalent to `useCase = ""` and therefore
stays backward compatible.

Runtime registration, caching and resolution must consistently use the full
`(type, useCase)` key.

## Configuration-reference value descriptor

A modeled value descriptor represents a reference to another modeled
configuration:

```text
ConfigurationReference
  type: String       # nullable type signature
  useCase: String    # required named configuration
```

`type = null` means that the type must be inferred from the expected value
type at the descriptor's materialization site.

An explicit type is a GM type signature. It is required when the expected type
is not sufficiently specific, for example for `GenericEntity`, `Object` or an
otherwise ambiguous polymorphic target. An explicit type must be assignable to
the expected type.

## Placeholder function

The existing value-descriptor expression mechanism should expose the
descriptor through a `config` function. The function constructs a
`ConfigurationReference`; it does not implement a separate lookup mechanism.

With inferred type:

```yaml
userMapping: ${config(null, "entra")}
```

With explicit type:

```yaml
userMapping: ${config("com.example.ExternalUserMapping", "entra")}
```

Both arguments are deliberately explicit. `null` communicates intentional
type inference, while type signature and use case are quoted string values.

## Resolution semantics

The descriptor is resolved using exactly the same `(type, useCase)` lookup as
the RX API.

1. Determine the configuration type from the explicit type signature or the
   expected target type.
2. Validate that an explicit type is assignable to the expected target type.
3. Resolve the explicitly present configuration for `(type, useCase)`.
4. Materialize the resolved configuration as the descriptor value.

A missing referenced configuration is an error. It must not silently produce
a default-initialized empty entity, since a misspelled use case would otherwise
look like a valid shared configuration.

The reference shares a configuration definition, not necessarily a mutable
object identity. Materialization must prevent subsequent merges of a consuming
configuration from mutating a cached configuration instance used by other
consumers. This can be achieved through immutable resolved configurations,
copy-on-write merge behavior or a defensive clone at the reference boundary.

## Runtime and build-time parity

The same reference must work in both configuration worlds:

- **Runtime resolution** uses the normal complete modeled-configuration path,
  including programmatically registered contributions.
- **Build-time resolution** uses the static, partially resolved path for the
  same `(type, useCase)` key. Environment-dependent placeholders remain
  unresolved where the build-time environment cannot resolve them.

Classpath discovery, filesystem discovery, configuration compilation and
packaged-resource indexing must preserve the use-case portion of filenames.
Neither runtime nor build-time merging may accidentally treat the use case as
a merge disambiguator.

## Cycle handling

Configuration references can form cycles. Resolution therefore maintains the
active stack of `(type, useCase)` keys. Re-entering an active key produces a
reasoned configuration error containing the reference path.

For example:

```text
A~one -> B~two -> A~one
```

## Non-goals

- No separate inventory-file format is introduced.
- No magic property names are introduced into configuration entities.
- No second named-configuration mechanism is added alongside `useCase`.
- The merge disambiguator remains ordering metadata and is not addressable as
  a configuration identity.

## Required verification

Tests should cover at least:

- RX lookup with and without a use case;
- isolation and merging of multiple contributions per use case;
- inferred and explicit descriptor types;
- rejection of incompatible explicit types;
- failure for a missing named configuration;
- runtime and partially resolved build-time references;
- unresolved variables in referenced build-time configurations;
- cycle detection with a useful reference path;
- protection against cross-consumer mutation;
- backward compatibility of type-only configuration lookup.



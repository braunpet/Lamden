# Lamden

Lamden is a Kotlin library for building, navigating, mutating, and transforming typed object trees.

---

## Core Concepts

A tree consists of two node types:

- **`Node`** — a named node that either holds a scalar value (leaf) or contains named child nodes.
- **`NodeCollection`** — an ordered list of `Node` elements, accessed by index. Represents a repeating structure (e.g., a list of flights).

Every node has an auto-generated `id` (UUID) and an optional `name`.

---

## Building a Tree

Use `edge(name)` to create or access a named child node, and assign `value` to make it a leaf. Use `edges(name)` to create or access a named `NodeCollection`, and call `add()` to append a new element.

```kotlin
val airport = Node()

airport.edge("name").value  = "Munich International"
airport.edge("iata").value  = "MUC"
airport.edge("gates").value = 208

airport.edge("location").also { loc ->
    loc.edge("city").value    = "Munich"
    loc.edge("country").value = "Germany"
    loc.edge("timezone").value = "Europe/Berlin"
}

airport.edges("aircraft").add().also { a ->
    a.edge("type").value    = "Boeing 737-800"
    a.edge("airline").value = "Lufthansa"
    a.edge("gate").value    = "G21"
    a.edge("status").value  = "boarding"

    a.edges("passengers").add().also { p ->
        p.edge("firstName").value   = "Alice"
        p.edge("lastName").value    = "Müller"
        p.edge("seat").value        = "12A"
        p.edge("ticketClass").value = "Economy"
    }
}
```

---

## Reading Values

Navigate the tree directly with `edge()` and `edges()`:

```kotlin
val city     = airport.edge("location").edge("city").value   // "Munich"
val aircraft = airport.edges("aircraft")                      // NodeCollection
val firstAC  = aircraft[0]                                    // Node
val airline  = firstAC.edge("airline").value                 // "Lufthansa"
```

---

## Merging Trees

`mergeWith` combines two subtrees of the same shape into one. The result is a new tree — both sources remain unchanged.

### Merging Nodes

Child nodes are merged recursively. Leaf values must be identical (or only present in one tree); conflicting values throw an exception.

```kotlin
val a = Node().also { it.name = "location" }
a.edge("city").value = "Munich"

val b = Node().also { it.name = "location" }
b.edge("timezone").value = "Europe/Berlin"

val merged = a.mergeWith(b) as Node
// merged has both "city" and "timezone"
```

### Merging Collections

A `CollectionMergeStrategy` controls how elements from two `NodeCollection`s are matched:

| Strategy        | Behaviour                                                     |
|-----------------|---------------------------------------------------------------|
| `Auto`          | Match by `id` if all elements have one, otherwise by index   |
| `ById`          | Always match by `id`; throws if any element lacks one        |
| `ByIndex`       | Match by position                                             |
| `Concat`        | Append all elements of the second collection after the first  |
| `ByKey { ... }` | Match by a custom key extracted from each element            |

```kotlin
import org.blackburn.lamden.treemodel.CollectionMergeStrategy.*

// Concat — append both lists
val combined = listA.mergeWith(listB, Concat) as NodeCollection

// ByKey — match on a shared field
val merged = listA.mergeWith(listB, ByKey { it.edge("code").value }) as NodeCollection
```

### Multi-Level Strategies

Pass multiple strategies as varargs — each maps to one `NodeCollection` nesting level. The last strategy repeats for all deeper levels.

```kotlin
// Level 0 (aircraft): match by id | Level 1 (passengers): concat
val result = withType.mergeWith(withPassengers, Auto, Concat) as NodeCollection
```

---

## Transform DSL — Restructuring Trees

The `transform { }` DSL produces a **new** tree from a source tree. Only fields explicitly listed appear in the result (whitelist semantics). The source tree is never modified.

### Basic Usage

```kotlin
val result = airport.transform {
    edge("code") from edge("iata")    // rename: "iata" → "code"
    edge("name") from edge("name")    // identity copy
}
// result has "code" = "MUC" and "name" = "Munich International"
// fields not listed (gates, location, aircraft) are absent
```

### Level-Flatten — Remove an Intermediate Level

A longer source path than target path collapses the intermediate nodes:

```kotlin
val result = airport.transform {
    edge("city")     from edge("location") / edge("city")
    edge("timezone") from edge("location") / edge("timezone")
}
// result has flat "city" and "timezone"; no "location" node
```

### Level-Insert — Add an Intermediate Level

A longer target path than source path inserts a new nesting level:

```kotlin
val result = airport.transform {
    edge("geo") / edge("city")    from edge("location") / edge("city")
    edge("geo") / edge("country") from edge("location") / edge("country")
}
// result.edge("geo").edge("city").value == "Munich"
```

### Literals

Assign a constant value directly with `from "..."`, `from 42`, or `from true`. The explicit `literal()` builder function is equivalent:

```kotlin
val result = airport.transform {
    edge("kind")    from "ENUM_CLASS"
    edge("version") from 2
    edge("active")  from true
    edge("pi")      from literal(3.14)   // explicit form
}
```

Literals work inside collection blocks too:

```kotlin
edges("flights").from(edges("aircraft")) {
    edge("model")   from edge("type")
    edge("version") from "v2"      // constant on every element
    edge("active")  from true
}
```

### Value Transformation with `then`

`then` applies a function to the leaf value. Multiple `then` calls form a pipeline:

```kotlin
val result = airport.transform {
    edge("code") from edge("iata") then { (it as String).lowercase() }
    edge("tag")  from edge("iata") then { it.toString().lowercase() } then { "[$it]" }
}
// code = "muc", tag = "[muc]"
```

### Multi-Arg Functions with `multi`

`multi` derives one result from several source fields. The lambda receives all resolved values as a `List<Any?>`:

```kotlin
val result = source.transform {
    edge("fullName") from multi(edge("firstName"), edge("lastName")) { args ->
        "${args[0]} ${args[1]}"
    }
}
```

`multi` works inside collection blocks, with each element as the resolution scope:

```kotlin
edges("flights").from(edges("aircraft")) {
    edge("label") from multi(edge("airline"), edge("type")) { args ->
        "${args[0]}: ${args[1]}"
    }
}
```

### Node Transformation with `apply`

`apply` receives the entire source `Node` and returns a replacement `Node`:

```kotlin
val result = airport.transform {
    edge("location") from edge("location") apply { node ->
        Node().also { it.edge("city").value = node.edge("city").value }
    }
}
```

### Collections with Sub-Rules

Use `.from()` with a trailing block to map each collection element:

```kotlin
val result = airport.transform {
    edges("flights").from(edges("aircraft")) {
        edge("model")      from edge("type")
        edge("carrier")    from edge("airline")
        edge("statusCode") from edge("status") then {
            when (it) { "boarding" -> "B"; "departed" -> "D"; else -> "?" }
        }
    }
}
// result has a "flights" collection with 3 elements, each having model/carrier/statusCode
```

### Filtering with `where`

`where` filters source collection elements before mapping:

```kotlin
val result = airport.transform {
    edges("boardingFlights").from(edges("aircraft") where {
        it.edge("status").value == "boarding"
    }) {
        edge("model") from edge("type")
    }
}
```

### Nested Collections

Collections can be nested to arbitrary depth:

```kotlin
val result = airport.transform {
    edges("flights").from(edges("aircraft")) {
        edge("model") from edge("type")

        edges("businessPassengers").from(edges("passengers") where {
            it.edge("ticketClass").value == "Business"
        }) {
            edge("name") from edge("lastName")
            edge("seat") from edge("seat")
        }
    }
}
```

### Multiple Sources — `appendFrom`

`appendFrom` appends elements from a second source to the same target collection. Use it when elements from different source collections have different shapes and must appear in a defined order:

```kotlin
val result = source.transform {
    // Required parameters first
    edges("params").from(edges("required")) {
        edge("name") from edge("name")
        edge("kind") from "VAL"
    }
    // Optional parameters appended after
    edges("params").appendFrom(edges("optional")) {
        edge("name")    from edge("name")
        edge("kind")    from "VAR"
        edge("default") from edge("defaultValue")
    }
}
```

Any number of `appendFrom` calls can follow, each adding its elements in order.

### Combining Multiple Sources with `+`

`+` concatenates two or more source collections into one target:

```kotlin
val result = source.transform {
    edges("all").from(edges("list1") + edges("list2")) {
        edge("value") from edge("value")
    }
}
```

For non-Concat merge strategies, add `using`:

```kotlin
edges("merged").from(edges("v1") + edges("v2") using ByKey { it.edge("id").value }) {
    edge("name") from edge("name")
}
```

---

## External DSL — `.lam` Scripts

The same transformations can be expressed as plain-text scripts. Only explicitly listed fields appear in the result (whitelist semantics). The source tree is never modified.

### Entry Point

```kotlin
val result = airport.transformFrom("""
    .code  = .iata
    .city  = .location.city
""".trimIndent())

// From a file:
val result = airport.transformFrom(File("transform.lam"))
```

---

### Flat Assignments

Each line is one rule: `TARGET = SOURCE`. Statements are separated by newlines; blank lines and `#` comments are ignored.

#### Rename and Identity

```
.code = .iata             # rename: "iata" → "code"
.name = .name             # identity copy
```

#### Literals

```
.version = 1
.format  = "airport-v2"
.active  = true
```

#### Level-Flatten — Remove an Intermediate Level

```
.city     = .location.city
.timezone = .location.timezone
```

#### Level-Insert — Add an Intermediate Level

```
.geo.city    = .location.city
.geo.country = .location.country
```

#### Value Transformation — Functions

Built-in functions: `uppercase`, `lowercase`, `trim`, `toString`, `toInt`, `toDouble`, `concat` (multi-arg, joins all arguments as strings).

```
.code = lowercase(.iata)          # muc
.code = uppercase(.iata)          # MUC
.name = trim(.rawName)
```

Functions are composed as a pipeline — innermost applied first:

```
.code = trim(lowercase(.iata))    # 1. lowercase  2. trim
```

#### Custom Single-Arg Functions

Register named functions in Kotlin and call them by name in the script:

```kotlin
val registry = FunctionRegistry.withBuiltins().also { r ->
    r.register("statusCode") { v ->
        when (v) { "boarding" -> "B"; "departed" -> "D"; else -> "?" }
    }
}
val result = airport.transformFrom(script, registry)
```

```
.flights[*].status = statusCode(.aircraft[*].status)
```

#### Custom Multi-Arg Functions

`registerMulti` provides all argument values as a `List<Any?>`. Use this to derive one result from multiple source fields:

```kotlin
r.registerMulti("fullName") { args ->
    val first = args[0] as? String ?: return@registerMulti null
    val last  = args[1] as? String ?: return@registerMulti null
    "$first $last"
}
```

```
.passengers[*].name = fullName(.passengers[*].firstName, .passengers[*].lastName)
```

#### Collections — Flat Grouping

Rules sharing the same `[*]` collection prefix are automatically grouped into one iteration:

```
.flights[*].model   = .aircraft[*].type
.flights[*].carrier = .aircraft[*].airline
.flights[*].gate    = .aircraft[*].gate
```

#### Filter — Value Comparison

`[?field==value]` selects elements matching a condition. Supported operators: `==`, `!=`, `<`, `<=`, `>`, `>=`.

```
.boarding[*].model = .aircraft[?status=="boarding"].type
.cheap[*].price    = .offers[?price<100].price
```

#### Filter — Field Existence

`[?field]` keeps elements that have the named edge; `[?!field]` keeps elements that do not:

```
.required[*].name = .params[?!defaultValue].name    # params without a default
.optional[*].name = .params[?defaultValue].name     # params with a default
```

#### Filter — Predicate Functions

For conditions that cannot be expressed with a simple comparison, register a predicate function and call it inside the filter bracket. The function receives a `List<Any?>` and returns `Boolean`.

**No arguments** — the entire current element node is passed:

```
.heavy[*].weight = .items[?isHeavy()].weight
```

```kotlin
registry.registerPredicate("isHeavy") { args ->
    val node = args[0] as? Node ?: return@registerPredicate false
    (node.edge("weight").value as? Int ?: 0) > 5000
}
```

**Path argument** — resolved against the current element (leaf → scalar, subtree → Node):

```
.active[*].name = .items[?isActive(.status)].name
.deep[*].value  = .items[?isTrue(.meta.active)].value   # multi-step path
```

**Mixed path and scalar arguments**:

```
.passing[*].score = .items[?isAbove(.score, 60)].score
.hits[*].score    = .items[?isInRange(.score, 70, 95)].score
```

```kotlin
registry.registerPredicate("isAbove") { args ->
    val actual    = (args[0] as? Number)?.toDouble() ?: return@registerPredicate false
    val threshold = (args[1] as? Number)?.toDouble() ?: return@registerPredicate false
    actual > threshold
}
```

Predicate filters work in flat assignments and in block heads:

```
.passing[*] from .items[?isAbove(.score, 60)] {
    .score = .score
    .label = .label
}
```

#### Nested Collections

```
.flights[*].model          = .aircraft[*].type
.flights[*].bizPax[*].name = .aircraft[*].passengers[?ticketClass=="Business"].lastName
.flights[*].bizPax[*].seat = .aircraft[*].passengers[?ticketClass=="Business"].seat
```

#### Combining Sources with `+` and `join`

`+` concatenates two collections (Concat):

```
.all[*].name = .crew[*].name + .passengers[*].name
```

`join` merges two collections by matching elements:

```
.merged[*] = .a[*] join .b[*]           # Auto (by id if available, otherwise by index)
.merged[*] = .a[*] join[id] .b[*]       # ById
.merged[*] = .a[*] join[index] .b[*]    # ByIndex
.merged[*] = .a[*] join[code] .b[*]     # ByKey on field "code"
```

---

### Block Syntax

A block opens an explicit collection scope. Inside the block, paths are **relative to the current element** — no repeated collection prefix needed. Blocks unlock capabilities not available in flat assignments.

```
.TARGET[*] from .SOURCE[*] {
    .field1 = .field1
    .field2 = .otherField
}
```

#### Literals in Blocks

Literals can be assigned at collection level, which is impossible with flat assignments:

```
.flights[*] from .aircraft[*] {
    .model   = .type
    .carrier = .airline
    .version = "v2"     # literal — works because the source scope is already open
    .active  = true
}
```

#### Filter in the Block Head

All three filter forms work in block heads — value comparison, existence, and predicate functions:

```
# Value comparison
.boarding[*] from .aircraft[?status=="boarding"] {
    .model = .type
    .gate  = .gate
}

# Existence filters
.required[*] from .params[?!defaultValue] {
    .name = .name
    .type = .type.name
}
.optional[*] from .params[?defaultValue] {
    .name    = .name
    .type    = .type.name
    .default = .defaultValue
}

# Predicate function
.passing[*] from .items[?isAbove(.score, 60)] {
    .score = .score
    .label = .label
}
```

#### Optional Source Paths — Null-Skip

If a source path does not resolve (edge absent), the assignment is silently skipped. No error, no empty node created:

```
.functions[*] from .operations[*] {
    .name                = .name
    .returnType.name     = .returnType.typeName      # skipped if .returnType is absent
    .returnType.nullable = .returnType.nullable      # skipped if .returnType is absent
}
```

#### Join in Block Source

A block source can be a `join` expression. The two collections are merged into one before the block body runs, so both sides' fields are accessible inside the block:

```
# ByKey — match elements where .code is equal
.items[*] from .prices[*] join[code] .labels[*] {
    .code  = .code    # key field — same on both sides
    .price = .price   # from .prices[*]
    .label = .label   # from .labels[*]
}

# ByIndex — pair elements by position
.entries[*] from .names[*] join[index] .roles[*] {
    .name = .name
    .role = .role
}

# Auto — uses ids if present, otherwise falls back to index
.merged[*] from .a[*] join .b[*] {
    .value = .value
}
```

The merge strategy keys (`id`, `index`, or a field name) are the same as in flat assignments. Elements without a matching partner on the other side are included as-is.

Combining `+` and join in the same block head is intentionally not supported — use separate blocks for that.

#### Nested Blocks

Blocks can be nested to arbitrary depth:

```
.flights[*] from .aircraft[*] {
    .model   = .type
    .carrier = .airline

    .bizPax[*] from .passengers[?ticketClass=="Business"] {
        .name = .lastName
        .seat = .seat
    }
}
```

#### Scope Access — `root()`, `parent()`, and `as alias`

Inside a collection block, `.field` is always relative to the current element. Three additional
forms reach outside that element:

| Form            | Resolves to                                                                    |
|------------------|--------------------------------------------------------------------------------|
| `root()`        | The original source node the whole transformation started from — always the same, however deeply blocks are nested. |
| `parent()`      | The node the *current* collection was selected from. At the top level that is the source root; inside a nested block it is the enclosing element. |
| `alias` (via `from ... as alias`) | The element bound by an enclosing block's `as alias` clause — visible in that block's body and every block nested inside it. |

All three work anywhere a path can appear: assignments, function arguments, and predicate filter
arguments. A missing source path under `root()`/`parent()`/an alias null-skips exactly like a
missing `.field` path; only an *invalid scope* (unknown alias, or `parent()` with no enclosing
block) is an error.

**`root()`** — reach the transformation root from inside a nested block:

```
.flights[*] from .aircraft[*] {
    .model       = .type
    .airportCode = root().iata
    .airportName = root().name
}
```

**`parent()`** — reach the element the *current* collection was selected from. In a nested block
this is the enclosing element (not the root):

```
.flights[*] from .aircraft[*] {
    .model = .type

    .passengers[*] from .passengers[*] {
        .name     = .lastName
        .aircraft = parent().type    # the enclosing aircraft, not the passenger itself
    }
}
```

**`as alias`** — name the current element so deeply nested blocks can reach it directly, instead
of chaining `parent()` calls. An alias is visible in its own block body and every block nested
inside it, but an inner block may not reuse an alias already bound by an outer one (shadowing is
rejected), and `root`/`parent` cannot be used as alias names:

```
.flights[*] from .aircraft[*] as aircraft {
    .model   = aircraft.type
    .carrier = aircraft.airline

    .passengers[*] from .passengers[*] as passenger {
        .name        = passenger.lastName
        .seat        = passenger.seat
        .aircraft    = aircraft.type      # outer alias, still visible here
        .airportCode = root().iata
    }
}
```

`root()`, `parent()`, and aliases also work as function arguments and inside predicate filters:

```
.flights[*] from .aircraft[*] as aircraft {
    .label = concat(root().iata, "-", aircraft.airline, "-", aircraft.type)

    .businessPassengers[*] from .passengers[?sameFlightClass(aircraft.airline, .ticketClass)] as pax {
        .name = pax.lastName
        .seat = pax.seat
    }
}
```

#### `flatMap` — Flatten Nested Collections

`flatMap` iterates an outer source collection, then an inner one relative to each outer element,
and collects every inner element into a single flat target collection — one target element per
`(outer, inner)` pair, instead of a collection nested inside a collection:

```
.TARGET[*] from .OUTER[*] as outer flatMap .INNER[*] as inner {
    .field1 = outer.someField
    .field2 = inner.someField
}
```

```
.orderLines[*] from .orders[*] as order flatMap .items[*] as item {
    .orderNo  = order.orderNo
    .product  = item.product
    .quantity = item.quantity
}
```

Given three orders where the first two each have two items and the third has none, this produces
one flat `orderLines[*]` collection with one element per item — not a collection of orders each
holding their own items.

Inside the block:

| Form           | Refers to                                                                 |
|----------------|----------------------------------------------------------------------------|
| `root()`       | The original transformation root, as everywhere else.                     |
| `parent()`     | The **outer** element (e.g. the order) — not the inner one.               |
| `.field`       | The **inner** element (e.g. the item) — the current scope, same as any other block. |
| `outer` (alias)| The outer element, if `as outer` was given.                               |
| `inner` (alias)| The inner element, if `as inner` was given. Equivalent to `.field` for its own fields. |

Both aliases are optional; without them, the outer element is still reachable via `parent()`:

```
.orderLines[*] from .orders[*] flatMap .items[*] {
    .orderNo  = parent().orderNo
    .product  = .product
}
```

Filters work on both sides, evaluated against their own element — the outer filter sees orders,
the inner filter sees items, and the inner filter can also reach the outer alias (handy for
predicate functions that need to compare across both):

```
.orderLines[*] from .orders[?status=="open"] as order flatMap .items[?quantity>0] as item {
    .orderNo  = order.orderNo
    .product  = item.product
    .quantity = item.quantity
}

.specialItems[*] from .orders[*] as order flatMap .items[?isSpecial(order.customerType, .product)] as item {
    .customerType = order.customerType
    .product      = item.product
}
```

Everything else that works in an ordinary block body also works here: literals, functions,
multi-arg functions, and nested blocks (whose own `parent()` is then the inner element):

```
.lines[*] from .orders[*] as order flatMap .items[*] as item {
    .label = concat(order.orderNo, "-", item.product)

    .discounts[*] from .discounts[*] as discount {
        .code    = discount.code
        .product = item.product     # outer flatMap alias, still visible
    }
}
```

If an order has no `items` collection at all, it simply contributes no lines — the same null-skip
behaviour as a missing `.field` path, not an error. The usual alias rules apply: `root`/`parent`
cannot be used as an alias name, and the inner alias may not shadow the outer one or any alias
from an enclosing block. Chaining more than one `flatMap` in the same block header
(`.a[*] flatMap .b[*] flatMap .c[*]`) is not supported yet and is rejected as a syntax error.

### Missing Source Values

Lamden uses null-skip semantics by default: if a source path cannot be resolved, the assignment is skipped.

```
.timezone = .location.timezone   # skipped if .location.timezone is absent — still no error
```

Three built-in constructs make the handling of a missing value explicit instead of relying on the default:

- `required(expr)` — fail the transformation if `expr` cannot be resolved.
- `optional(expr)` — skip the assignment if `expr` cannot be resolved (spells out today's default).
- `default(expr, fallback)` — use `fallback` if `expr` cannot be resolved.

```
.code     = required(.iata)
.timezone = optional(.location.timezone)
.country  = default(.location.country, "Germany")
```

`required(...)` throws with a message naming both the target and the unresolved source expression, e.g.:

```
Required source expression .iata could not be resolved while assigning target .code.
```

`root()`, `parent()`, and `as alias` all work inside these constructs — including in collection and `flatMap` blocks:

```
.flights[*] from .aircraft[*] as aircraft {
    .model        = required(aircraft.type)
    .carrier      = default(aircraft.airline, "unknown")
    .registration = optional(aircraft.registration)
    .airportCode  = required(root().iata)
}

.orderLines[*] from .orders[*] as order flatMap .items[*] as item {
    .orderNo  = required(order.orderNo)
    .product  = required(item.product)
    .quantity = default(item.quantity, 1)
    .comment  = optional(item.comment)
}
```

A `required(...)` failure anywhere inside a collection or `flatMap` block aborts the whole
transformation — it is not scoped to just the one element that triggered it.

An **invalid scope** (an unknown alias, or `parent()` used where there is no enclosing collection)
is always an error, regardless of `required`/`optional`/`default` — only a missing *path* is
subject to this null-skip/fail/fallback choice:

```
.x = optional(unknownAlias.name)   # still an error: unknown alias, not a missing path
.x = default(unknownAlias.name, "fallback")   # still an error, "fallback" is never written
```

`required`/`optional`/`default` are built-in, not registrable functions — a `FunctionRegistry`
registration under one of these three names is rejected. They also cannot be nested inside one
another, and only function-call syntax is supported (no `.iata!` or `.x ?: "y"` shorthand).

### Sorting Collections

Use `sortBy` to order source elements before mapping them:

```lam
.properties[*] from .attributes[*] sortBy .name {
    .name = .name
}
```

Use `asc` or `desc` (default `asc`) and multiple sort keys, applied lexicographically:

```lam
.constructorParams[*] from .attributes[*] sortBy .required desc, .name asc {
    .name = .name
}
```

`sortBy` works with aliases, `root()`, `parent()`, and `flatMap` exactly like an ordinary
assignment — the key expression is evaluated in the same scope the mapping block itself would see:

```lam
.orderLines[*] from .orders[*] as order flatMap .items[*] as item sortBy order.orderNo asc, item.product asc {
    .orderNo = order.orderNo
    .product = item.product
}
```

A missing sort key sorts its element to the end, regardless of `asc`/`desc` — not an error, and the
element is still included in the output. Wrap the key to change that:

```lam
.items[*] from .items[*] sortBy .label { .name = .name }                       # missing .label -> sorts last
.items[*] from .items[*] sortBy default(.label, "zzz") { .name = .name }       # missing .label -> "zzz"
.items[*] from .items[*] sortBy required(.label) { .name = .name }             # missing .label -> error
```

Comparison supports String, Number (compared as `Double`), and Boolean (`false < true`); mixing
incompatible types in the same key is a clear error. The sort is stable — elements with fully equal
keys keep their original relative order. Evaluation order is filter → `sortBy` → mapping block (for
`flatMap`: outer filter → inner filter → flatten → `sortBy` → mapping block).

### Grouping Collections

Use `groupBy <keyExpr> as <groupAlias>` to create one target element per group instead of one per
source element. The group alias is mandatory and exposes `group.key`, `group.count`, and
`group.items[*]`:

```lam
.statusSummary[*] from .aircraft[*] as aircraft groupBy aircraft.status as group {
    .status = group.key
    .count  = group.count
}
```

Groups appear in first-occurrence order unless combined with `sortBy` (which then sorts the groups
themselves, evaluated after `groupBy`):

```lam
.statusSummary[*] from .aircraft[*] as aircraft groupBy aircraft.status as group sortBy group.count desc {
    .status = group.key
    .count  = group.count
}
```

Inside the group block, the original item alias (`aircraft` above) is no longer defined — the block
iterates over groups, not individual items. Use `group.items[*]` to reach the grouped originals in a
nested block (written as `.items[*]`, since block sources are always relative to the current scope —
see "Optional Source Paths" above for why an alias prefix like `group.items[*]` doesn't parse as a
block source):

```lam
.statusSummary[*] from .aircraft[*] as aircraft groupBy aircraft.status as group {
    .status = group.key
    .count  = group.count

    .members[*] from .items[*] as member {
        .type    = member.type
        .airline = member.airline
    }
}
```

A missing group key skips that element from grouping entirely (no error, no group created just for
it); wrap the key in `default(...)`/`required(...)` for the same fallback/error behavior as `sortBy`:

```lam
.summary[*] from .items[*] groupBy default(.category, "unknown") as group { .category = group.key }
.summary[*] from .items[*] groupBy required(.category) as group { .category = group.key }
```

`groupBy` also works after `flatMap`:

```lam
.typeSummary[*] from .businessObjects[*] as bo flatMap .attributes[*] as attr groupBy attr.type.typeName as group sortBy group.key {
    .type  = group.key
    .count = group.count
}
```

**Limitation:** for `flatMap` sources, `group.items[*]` currently contains the inner elements of the
flatMap stream (e.g. the attributes) — the outer element's fields (e.g. the owning business
object's `name`) are not reachable from inside a nested `.items[*]` block.

#### Multiple Blocks — Append to the Same Collection

Several blocks with the same target name append their elements in order. This is how to merge elements from different source collections with different shapes into one target:

```
# Required params first, then relationships, then optional params
.constructorParams[*] from .attributes[?!defaultValue] {
    .name       = .name
    .mutability = "VAL"
    .type.name  = .type.typeName
}
.constructorParams[*] from .relationships[?multiplicity=="MANY_TO_ONE"] {
    .name       = .name
    .mutability = "VAL"
    .type.name  = .target
}
.constructorParams[*] from .attributes[?defaultValue] {
    .name       = .name
    .mutability = "VAR"
    .type.name  = .type.typeName
    .default    = formatDefault(.type.typeName, .defaultValue)
}
```

#### Functions Returning a Node or NodeCollection

A registered function may return a `Node` or `NodeCollection`. The result is inserted as a child subtree instead of a leaf value:

```kotlin
r.registerMulti("nameAndEmail") { args ->
    val name  = args[0] as? String ?: return@registerMulti null
    val email = args[1] as? String
    NodeCollection().also { col ->
        col.add().also { it.edge("label").value = "Name";  it.edge("value").value = name  }
        if (email != null)
            col.add().also { it.edge("label").value = "Email"; it.edge("value").value = email }
    }
}
```

```
.persons[*] from .contacts[*] {
    .fullName = .name
    .details  = nameAndEmail(.name, .email)    # inserts a NodeCollection as child "details"
}
```

---

### Complete Example

```
# airport-transform.lam

.code = .iata
.city = .location.city

.flights[*] from .aircraft[*] {
    .model   = .type
    .carrier = .airline
    .status  = statusCode(.status)

    .details.gate         = .gate
    .details.registration = .registration

    .bizPax[*] from .passengers[?ticketClass=="Business"] {
        .name = .lastName
        .seat = .seat
    }
}

# Separate block for economy passengers — appends to .flights[*].ecoPax
# (could also be a second nested block inside the flights block above)
```

```kotlin
val registry = FunctionRegistry.withBuiltins().also { r ->
    r.register("statusCode") { v ->
        when (v) { "boarding" -> "B"; "departed" -> "D"; else -> "?" }
    }
}
val result = airport.transformFrom(File("airport-transform.lam"), registry)
```

---

### Internal DSL vs. External DSL

| Capability                              | Internal DSL (`transform { }`)    | External DSL (`.lam`)                    |
|-----------------------------------------|------------------------------------|------------------------------------------|
| Rename, flatten, insert                 | Yes                                | Yes                                      |
| Literals at collection level            | Yes (always)                       | Yes — requires block syntax              |
| Value transformation                    | Any Kotlin lambda (`then`)         | Named functions via registry             |
| Multi-arg functions                     | —                                  | `fn(path1, path2)` via `registerMulti`  |
| Functions returning Node/NodeCollection | —                                  | Yes — result inserted as child subtree  |
| Node-level transformation               | `apply { node -> ... }`            | —                                        |
| Filter by value                         | `where { predicate }`              | `[?field==value]`                        |
| Filter by field existence               | `where { it.hasEdge("f") }`       | `[?field]` / `[?!field]`                |
| Filter by predicate function            | `where { myFn(it) }`              | `[?fn()]` / `[?fn(.path, scalar)]`      |
| Null-skip for optional source paths     | —                                  | Yes — missing edge silently skips rule  |
| Multiple sources → one collection       | Manual in Kotlin                   | Multiple blocks with same target name    |
| Nested collection scopes                | Nested `edges(...).from(...)` blocks | Nested `[*] from [*] { }` blocks      |
| Access outer scopes                     | Manual in Kotlin (plain closures)  | `root()`, `parent()`, `from ... as alias` |
| Flatten nested collections               | Manual in Kotlin (nested loops)    | `from .outer[*] as o flatMap .inner[*] as i` |
| Explicit missing-value handling         | Manual in Kotlin (plain `?:`, etc.)| `required(...)` / `optional(...)` / `default(..., fallback)` |
| Sort source elements before mapping     | Manual in Kotlin (`sortedWith`)     | `sortBy .field [asc\|desc], ...`         |
| Group source elements into one-per-group| Manual in Kotlin (`groupBy` + loop) | `groupBy <keyExpr> as group`             |
| Combine collections                     | `+` / `using`                      | `+` / `join[key]`                        |
| Stored in version control as text       | No                                 | Yes                                      |
| Arbitrary Kotlin logic                  | Yes                                | No                                       |

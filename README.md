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

## Lens — Extracting Subtrees

A `Lens` composes a path through the tree and extracts the node at that path. It does not modify the source tree.

```kotlin
// Extract a single node
val city = Lens.edge("location").edge("city").get(airport)!!
// city.value == "Munich"

// Extract a NodeCollection
val flights = Lens.edges("aircraft").get(airport)!!

// Navigate into collection elements
val firstType = Lens.edges("aircraft").edge("type").get(airport)!!
// firstType.value == "Boeing 737-800"
```

---

## Zipper — Navigating and Mutating

A `Zipper` wraps the root of a tree and tracks a current focus node. All mutations happen in-place on the original tree.

```kotlin
val zipper = Zipper(airport)

// Navigate down into a named edge
zipper.down("location").down("city").setValue("München")

// Navigate into a collection and modify an element
zipper.down("aircraft").at(0).down("gate").setValue("G22")

// Add a new collection element
zipper.down("aircraft").add().also { newFlight ->
    newFlight.down("type").setValue("Airbus A320")
    newFlight.down("airline").setValue("Air Berlin")
}

// Remove an element by index
zipper.down("aircraft").remove(1)

// Remove elements matching a predicate
zipper.down("aircraft").removeIf { it.edge("status").value == "departed" }

// Insert an intermediate level
zipper.down("iata").insertLevel("meta")
// tree now: airport → meta → iata = "MUC"

// Navigate back up
zipper.down("location").down("city").up()      // back to "location"
zipper.down("aircraft").at(0).up()             // back to the "aircraft" NodeCollection
zipper.down("aircraft").up()                   // back to airport root

// Retrieve nodes
val root    = zipper.root()          // always the root Node
val current = zipper.current()       // currently focused AbstractNode
```

Navigation methods that return `null` instead of throwing:

```kotlin
zipper.downOrNull("nonExistent")   // null if edge missing
zipper.atOrNull(99)                // null if index out of bounds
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

### Value Transformation with `then`

`then` applies a function to the leaf value. Multiple `then` calls form a pipeline:

```kotlin
val result = airport.transform {
    edge("code") from edge("iata") then { (it as String).lowercase() }
    edge("tag")  from edge("iata") then { it.toString().lowercase() } then { "[$it]" }
}
// code = "muc", tag = "[muc]"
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
        edge("model")    from edge("type")
        edge("carrier")  from edge("airline")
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

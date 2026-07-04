package org.blackburn.lamden.dsl

class FunctionRegistry {
    // Alle Wert-Funktionen sind intern mehrstellig gespeichert: (List<Any?>) -> Any?
    private val fns        = mutableMapOf<String, (List<Any?>) -> Any?>()
    // Prädikats-Funktionen: (List<Any?>) -> Boolean — separate Map, kein Typ-Mischmasch
    private val predicates = mutableMapOf<String, (List<Any?>) -> Boolean>()

    /**
     * `required`/`optional`/`default` sind eingebaute Missing-Value-Konstrukte des Compilers
     * (siehe [org.blackburn.lamden.dsl.ast.AstExpr.Required]), keine registrierbaren Funktionen.
     * Eine gleichnamige Registrierung würde vom Compiler ohnehin nie aufgerufen (der erkennt diese
     * drei Namen bereits beim Parsen), aber stillschweigend zu einer nutzlosen Registrierung führen
     * — deshalb wird sie hier klar abgelehnt statt später verwirrend zu ignorieren.
     */
    private val reservedFunctionNames = setOf("required", "optional", "default")

    private fun requireNotReserved(name: String) {
        check(name !in reservedFunctionNames) {
            "Funktionsname '$name' ist reserviert (eingebautes required/optional/default) und darf nicht registriert werden"
        }
    }

    /** Registriert eine einstellige Wert-Funktion. */
    fun register(name: String, fn: (Any?) -> Any?) {
        requireNotReserved(name)
        fns[name] = { args -> fn(args.firstOrNull()) }
    }

    /** Registriert eine mehrstellige Wert-Funktion — alle Argumente werden als Liste übergeben. */
    fun registerMulti(name: String, fn: (List<Any?>) -> Any?) {
        requireNotReserved(name)
        fns[name] = fn
    }

    /**
     * Registriert eine Prädikats-Funktion für den Filter-Einsatz in der externen DSL.
     *
     * Die Funktion erhält die aufgelösten Argumente als `List<Any?>`:
     * - `[?fn()]`          → `listOf(node)`
     * - `[?fn(.field)]`    → `listOf(resolvedValue)`
     * - `[?fn(.f, 42)]`    → `listOf(resolvedValue, 42)`
     *
     * ```kotlin
     * registry.registerPredicate("isLongHaul") { args ->
     *     (args[0] as? Node)?.edge("distance")?.value.let { (it as? Int ?: 0) > 5000 }
     * }
     * registry.registerPredicate("matches") { args ->
     *     args[0]?.toString() == args[1]?.toString()
     * }
     * ```
     */
    fun registerPredicate(name: String, fn: (List<Any?>) -> Boolean) {
        requireNotReserved(name)
        predicates[name] = fn
    }

    /** Gibt die Wert-Funktion als mehrstellige Variante zurück (für DslCompiler). */
    fun getMulti(name: String): (List<Any?>) -> Any? =
        fns[name] ?: error("Unbekannte Funktion: '$name'")

    /** Convenience-Wrapper für Pipeline-Transforms im DslCompiler. */
    fun getSingle(name: String): (Any?) -> Any? {
        val fn = getMulti(name)
        return { arg -> fn(listOf(arg)) }
    }

    /** Gibt die Prädikats-Funktion zurück (für DslCompiler, makeFilter). */
    fun getPredicate(name: String): (List<Any?>) -> Boolean =
        predicates[name] ?: error("Unbekanntes Prädikat: '$name'")

    /** True, wenn [name] als Wert- oder Prädikats-Funktion registriert ist (für Alias-Reservierung). */
    fun isRegistered(name: String): Boolean = name in fns || name in predicates

    companion object {
        fun withBuiltins(): FunctionRegistry = FunctionRegistry().apply {
            register("uppercase") { (it as? String)?.uppercase() ?: it }
            register("lowercase") { (it as? String)?.lowercase() ?: it }
            register("trim")      { (it as? String)?.trim() ?: it }
            register("toString")  { it?.toString() }
            register("toInt")     { it?.toString()?.toIntOrNull() ?: it }
            register("toDouble")  { it?.toString()?.toDoubleOrNull() ?: it }
            registerMulti("concat") { args -> args.joinToString("") { it?.toString() ?: "" } }
        }
    }
}

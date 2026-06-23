package org.blackburn.lamden.dsl

class FunctionRegistry {
    // Alle Funktionen sind intern mehrstellig gespeichert: (List<Any?>) -> Any?
    private val fns = mutableMapOf<String, (List<Any?>) -> Any?>()

    /** Registriert eine einstellige Funktion. Bestehende Aufrufe bleiben kompatibel. */
    fun register(name: String, fn: (Any?) -> Any?) {
        fns[name] = { args -> fn(args.firstOrNull()) }
    }

    /** Registriert eine mehrstellige Funktion — alle Argumente werden als Liste übergeben. */
    fun registerMulti(name: String, fn: (List<Any?>) -> Any?) {
        fns[name] = fn
    }

    /** Gibt die Funktion als mehrstellige Variante zurück (für DslCompiler). */
    fun getMulti(name: String): (List<Any?>) -> Any? =
        fns[name] ?: error("Unbekannte Funktion: '$name'")

    /** Convenience-Wrapper für Pipeline-Transforms im DslCompiler. */
    fun getSingle(name: String): (Any?) -> Any? {
        val fn = getMulti(name)
        return { arg -> fn(listOf(arg)) }
    }

    companion object {
        fun withBuiltins(): FunctionRegistry = FunctionRegistry().apply {
            register("uppercase") { (it as? String)?.uppercase() ?: it }
            register("lowercase") { (it as? String)?.lowercase() ?: it }
            register("trim")      { (it as? String)?.trim() ?: it }
            register("toString")  { it?.toString() }
            register("toInt")     { it?.toString()?.toIntOrNull() ?: it }
            register("toDouble")  { it?.toString()?.toDoubleOrNull() ?: it }
        }
    }
}

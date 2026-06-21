package org.blackburn.lamden.dsl

class FunctionRegistry {
    private val fns = mutableMapOf<String, (Any?) -> Any?>()

    fun register(name: String, fn: (Any?) -> Any?) {
        fns[name] = fn
    }

    fun get(name: String): (Any?) -> Any? =
        fns[name] ?: error("Unbekannte Funktion: '$name'")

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

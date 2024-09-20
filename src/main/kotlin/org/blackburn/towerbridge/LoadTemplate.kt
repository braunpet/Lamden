package org.blackburn.towerbridge

fun loadTemplate(templateName: String): String {
    val template = Thread.currentThread().contextClassLoader.getResourceAsStream(templateName)
    return template?.bufferedReader().use { it!!.readText() }
}
package org.blackburn.lamden.treemodel

import org.junit.Test

class TestConvertToMap {
    @Test
    fun test1() {
        val root = Node()
        root.set("name", "Peter")
        val map = root.toMap()
        assert(map["name"] == "Peter")
    }
    @Test
    fun test2() {
        val root = Node()
        root.set("first_name", "Peter")
        root.set("last_name", "Braun")
        val map = root.toMap()
        assert(map["first_name"] == "Peter")
        assert(map["last_name"] == "Braun")
    }
    @Test
    fun test3() {
        val root = Node()
        root.edges("persons").add().also {
            it.set("first_name", "Peter")
            it.set("last_name", "Braun")
        }
        root.edges("persons").add().also {
            it.set("first_name", "James")
            it.set("last_name", "Bond")
        }
        val map = root.toMap()
        val persons = map["persons"] as List<Map<String, Any>>
        val p1 = persons[0]
        val p2 = persons[1]
        assert(p1["first_name"] == "Peter")
        assert(p1["last_name"] == "Braun")
        assert(p2["first_name"] == "James")
        assert(p2["last_name"] == "Bond")
    }
}

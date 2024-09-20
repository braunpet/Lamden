package org.blackburn.lamden.bakupper

import org.blackburn.lamden.language.MyLamdenParser
import org.blackburn.lamden.treemodel.Node
import kotlin.test.Test
import kotlin.test.assertEquals

class TestTransformM1ToM2
{
    @Test
    fun test1() {
        var sourceModel = createSource()
        var parser = MyLamdenParser();
        var src = """
            .name = .name;
            .rootUsers = split(.adminUsers);
            .tables[+].name = .resources[*].name;
            .tables[=].columns[+].name = .resources[*].attributes[*].name;
            .tables[=].columns[=].type = .resources[*].attributes[*].attributeType;
            .tables[=].columns[=].notNull = .resources[*].attributes[*].nullable;
        """.trimIndent()
        var transformationRules = parser.parse(src)
        var transformer = org.blackburn.lamden.i2tl.Transform()
        var targetModel = transformer.transform(sourceModel, transformationRules)

        /* TODO Add asserts to check the contents of the target model */
        assertEquals(sourceModel.edge("name").value, targetModel.edge("name").value )
    }

    fun createSource(): Node
    {
        val root = Node()
        root.edge("name").value = "Demo"
        root.edge("adminUsers").value = "jessica,trish,kilgrave"
        root.edges("resources")[0].edge("name").value = "University"

        root.edges("resources")[0].edges("attributes")[0].edge("name").value = "universityName"
        root.edges("resources")[0].edges("attributes")[0].edge("attributeType").value = "STRING" // can be replace by enum type
        root.edges("resources")[0].edges("attributes")[0].edge("nullable").value = false

        root.edges("resources")[0].edges("attributes")[1].edge("name").value = "country"
        root.edges("resources")[0].edges("attributes")[1].edge("attributeType").value = "STRING"
        root.edges("resources")[0].edges("attributes")[1].edge("nullable").value = false

        return root
    }
}

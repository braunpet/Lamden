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
            .rootUsers[0:x].name = split(.adminUsers);
            .rootUsers[0:].password = expand( "secret", "x" );
            .rootUsers[x:].name = [ "captainamerica" ];
            .rootUsers[x:].password = [ "supersecret" ];
            .hallo[@:t].v = [ "a", 1 ];
            .hallo[t:].z = [ 42, 43, 44 ];
            .hallo[3:].v = [ "c", 3 ];
            .hallo[0:].v = [ "d" ];
            .hallo[0:t].x = expand( 42, "t" );
            .hallo[t:].y = expand( "hallo", 10 );
            .array[0:].subarray[1:].wert = expand( 42, 5, 3 );
            .array[0:].subarray[0:].user = expand( "root", 5, 1);
            .name = .name;
            .projectName = "JamesBond";
            .tables[0:t1].name = concat(.resources[*].name,"Table");
            .tables[0:].columns[0:c1].name = .resources[*].attributes[*].name;
            .tables[0:].columns[0:].type = .resources[*].attributes[*].attributeType;
            .tables[0:].columns[0:].notNull = .resources[*].attributes[*].nullable;
            .tables[0:].columns[0:].isFk = expand( 0, "t1", "c1");
            .tables[0:].columns[0:].isPk = expand( "false", "t1", "c1");
            .tables[0:].columns[c1:].name = expand( "id", "t1", 1 );
            .tables[0:].columns[c1:].isPk = expand( "true", "t1", 1 );
        """.trimIndent()
        var transformationRules = parser.parse(src)
        var transformer = org.blackburn.lamden.i2tl.Transform()
        var targetModel = transformer.transform(sourceModel, transformationRules)

        println(targetModel.toMap())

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

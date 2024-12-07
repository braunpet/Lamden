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
/*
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
 */

        var src = """
            //.rootUsers[0:x].name = split(.adminUsers);
            //.rootUsers[0:].password = expand( "secret", "x" );
            //.name = .name;
            //.coreTableCount = size(.resources[*].name);
            //.tables[0:t1].name = concat(.resources[*].name,"Table");
            //.tables[0:].columns[0:c1].name = .resources[*].attributes[*].name;
            //.tables[0:].columns[0:].type = .resources[*].attributes[*].attributeType;
            //.tables[0:].columns[0:].notNull = not(.resources[*].attributes[*].nullable);
            //.tables[0:].columns[0:].isFk = expand( "false", "t1", "c1");
            //.tables[0:].columns[0:].isPk = expand( "false", "t1", "c1");
            //.tables[0:].columns[c1:c2].name = expand( "id", "t1", 1 );
            //.tables[0:].columns[c1:].isPk = expand( "true", "t1", 1 );
            //.tables[0:].columns[c1:].notNull = expand( "true", "t1", 1 );
            //.tables[0:].columns[c1:].isFk = expand( "false", "t1", 1 );
            //.tables[0:].columns[c2:c3].name = concat(.resources[*].references[.cardinality == "MANY_TO_ONE"].referencedResource,"Id"); 
            .tables[0:].columns[0:c3].name = .resources[*].references[.cardinality == "MANY_TO_ONE"].referencedResource; 
            // Die Zeile darüber ist fehlerhaft. Wenn das geht, soll auf der rechten Seite schlussendlich folgender Code stehen: 
            // concat(.resources[*].references[.cardinality == "MANY_TO_ONE"].referencedResource, "Id");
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

        root.edges("resources")[1].edge("name").value = "Student"

        root.edges("resources")[1].edges("attributes")[0].edge("name").value = "studentName"
        root.edges("resources")[1].edges("attributes")[0].edge("attributeType").value = "STRING"
        root.edges("resources")[1].edges("attributes")[0].edge("nullable").value = false

        root.edges("resources")[1].edges("attributes")[1].edge("name").value = "studentID"
        root.edges("resources")[1].edges("attributes")[1].edge("attributeType").value = "STRING"
        root.edges("resources")[1].edges("attributes")[1].edge("nullable").value = false

        root.edges("resources")[1].edges("attributes")[2].edge("name").value = "enrollmentDate"
        root.edges("resources")[1].edges("attributes")[2].edge("attributeType").value = "DATE"
        root.edges("resources")[1].edges("attributes")[2].edge("nullable").value = true

        root.edges("resources")[1].edges("references")[0].edge("referencedResource").value = "Kurs"
        root.edges("resources")[1].edges("references")[0].edge("cardinality").value = "MANY_TO_MANY"

        root.edges("resources")[2].edge("name").value = "Kurs"

        root.edges("resources")[2].edges("attributes")[0].edge("name").value = "courseName"
        root.edges("resources")[2].edges("attributes")[0].edge("attributeType").value = "STRING"
        root.edges("resources")[2].edges("attributes")[0].edge("nullable").value = false

        root.edges("resources")[2].edges("attributes")[1].edge("name").value = "courseCode"
        root.edges("resources")[2].edges("attributes")[1].edge("attributeType").value = "STRING"
        root.edges("resources")[2].edges("attributes")[1].edge("nullable").value = false

        root.edges("resources")[2].edges("attributes")[2].edge("name").value = "credits"
        root.edges("resources")[2].edges("attributes")[2].edge("attributeType").value = "INTEGER"
        root.edges("resources")[2].edges("attributes")[2].edge("nullable").value = false

        root.edges("resources")[2].edges("references")[0].edge("referencedResource").value = "Student"
        root.edges("resources")[2].edges("references")[0].edge("cardinality").value = "MANY_TO_MANY"

        root.edges("resources")[2].edges("references")[1].edge("referencedResource").value = "Dozent"
        root.edges("resources")[2].edges("references")[1].edge("cardinality").value = "MANY_TO_ONE"

        root.edges("resources")[3].edge("name").value = "Dozent"

        root.edges("resources")[3].edges("attributes")[0].edge("name").value = "name"
        root.edges("resources")[3].edges("attributes")[0].edge("attributeType").value = "STRING"
        root.edges("resources")[3].edges("attributes")[0].edge("nullable").value = false

        return root
    }
}

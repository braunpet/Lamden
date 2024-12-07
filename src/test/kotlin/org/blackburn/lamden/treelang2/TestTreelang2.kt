package org.blackburn.lamden.treelang2

import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertTrue
import org.blackburn.lamden.treelang2.context.Context
import org.blackburn.lamden.treelang2.selector.sourceselector.SourceSelector
import org.blackburn.lamden.treelang2.selector.sourceselector.SourceSelectorType
import org.blackburn.lamden.treelang2.selector.targetselector.TargetSelector
import org.blackburn.lamden.treelang2.selector.targetselector.TargetSelectorType
import org.blackburn.lamden.treemodel.Node
import kotlin.test.Test

class TestTreelang2
{
    @Test
    fun test1()
    {
        val root = Node()
        root.edge("databaseName" ).value = "Person"

        val treeCommand = LastTreeCmd()
        treeCommand.sourceEdgeName = "databaseName"

        val treeCmdChain = TreeCmdChain( last=treeCommand)
        val target = treeCmdChain.execute( root )

        assertEquals( "Person", target.edge("databaseName").value )
    }

    @Test
    fun test_inner_move_node()
    {
        val source = Node()
        source.edge("database" ).edge("name").value = "PersonDatabase"

        val treeCommand1 = InnerTreeCmd()
        treeCommand1.sourceEdgeName = "database"
        treeCommand1.type = TreeCmdType.MOVE

        val treeCommand2 = LastTreeCmd()
        treeCommand2.sourceEdgeName = "name"
        treeCommand2.type = TreeCmdType.MOVE

        val treeCmdChain = TreeCmdChain( treeCommand1, last=treeCommand2 )
        val target = treeCmdChain.execute( source )

        assertEquals( "PersonDatabase", target.edge("database").edge("name").value )
    }

    @Test
    fun test_inner_rename_node()
    {
        val source = Node()
        source.edge("database" ).edge("name").value = "PersonDatabase"

        val treeCommand1 = InnerTreeCmd()
        treeCommand1.sourceEdgeName = "database"
        treeCommand1.targetEdgeName = "namespace"
        treeCommand1.type = TreeCmdType.RENAME

        val treeCommand2 = LastTreeCmd()
        treeCommand2.sourceEdgeName = "name"
        treeCommand2.targetEdgeName = "tableName"
        treeCommand2.type = TreeCmdType.RENAME

        val treeCmdChain = TreeCmdChain( treeCommand1, last=treeCommand2 )
        val target = treeCmdChain.execute( source )

        assertEquals( "PersonDatabase", target.edge("namespace").edge("tableName").value )
    }

    @Test
    fun test_inner_insert_node()
    {
        val source = Node()
        source.edge("database" ).edge("name").value = "PersonDatabase"

        val treeCommand1 = InnerTreeCmd()
        treeCommand1.sourceEdgeName = "database"
        treeCommand1.targetEdgeName = "namespace"
        treeCommand1.type = TreeCmdType.RENAME

        val treeCommand2 = InnerTreeCmd()
        treeCommand2.sourceEdgeName = ""
        treeCommand2.targetEdgeName = "one"
        treeCommand2.type = TreeCmdType.INSERT

        val treeCommand3 = LastTreeCmd()
        treeCommand3.sourceEdgeName = "name"
        treeCommand3.targetEdgeName = "tableName"
        treeCommand3.type = TreeCmdType.RENAME

        val treeCmdChain = TreeCmdChain(  treeCommand1, treeCommand2, last=treeCommand3 )
        val target = treeCmdChain.execute( source )

        assertEquals( "PersonDatabase", target.edge("namespace").edge("one").edge("tableName").value )
    }

    @Test
    fun test_inner_remove_node()
    {
        val source = Node()
        source.edge("database" ).edge("table").edge("name").value = "PersonTable"

        val treeCommand1 = InnerTreeCmd()
        treeCommand1.sourceEdgeName = "database"
        treeCommand1.type = TreeCmdType.MOVE

        val treeCommand2 = InnerTreeCmd()
        treeCommand2.sourceEdgeName = "table"
        treeCommand2.type = TreeCmdType.DELETE

        val treeCommand3 = LastTreeCmd()
        treeCommand3.sourceEdgeName = "name"
        treeCommand3.targetEdgeName = "tableName"
        treeCommand3.type = TreeCmdType.RENAME

        val treeCmdChain = TreeCmdChain( treeCommand1, treeCommand2, last=treeCommand3 )
        val target = treeCmdChain.execute( source )

        assertEquals( "PersonTable", target.edge("database").edge("tableName").value )
    }

    @Test
    fun test_move_scalar_to_vector()
    {
        val source = Node()
        source.edge("database" ).edge("table").edge("name").value = "PersonTable"

        val treeCommand1 = InnerTreeCmd()
        treeCommand1.sourceEdgeName = "database"
        treeCommand1.type = TreeCmdType.MOVE

        val treeCommand2 = InnerTreeCmd()
        treeCommand2.sourceEdgeName = "table"
        treeCommand2.type = TreeCmdType.MOVE
        treeCommand2.sourceType = EdgeType.SCALAR
        treeCommand2.targetType = EdgeType.VECTOR

        val treeCommand3 = LastTreeCmd()
        treeCommand3.sourceEdgeName = "name"
        treeCommand3.targetEdgeName = "tableName"
        treeCommand3.type = TreeCmdType.RENAME

        val treeCmdChain = TreeCmdChain( treeCommand1, treeCommand2, last=treeCommand3 )
        val target = treeCmdChain.execute( source )

        assertEquals( "PersonTable", target.edge("database").edges("table")[0].edge("tableName").value )
    }

    @Test
    fun test_move_vector_to_vector()
    {
        val source = Node()
        source.edge("database" ).edges("table")[0].edge("name").value = "PersonTable"
        source.edge("database" ).edges("table")[1].edge("name").value = "LocationTable"

        val treeCommand1 = InnerTreeCmd()
        treeCommand1.sourceEdgeName = "database"
        treeCommand1.type = TreeCmdType.MOVE

        val treeCommand2 = InnerTreeCmd()
        treeCommand2.sourceEdgeName = "table"
        treeCommand2.type = TreeCmdType.MOVE
        treeCommand2.sourceType = EdgeType.VECTOR
        treeCommand2.targetType = EdgeType.VECTOR

        val treeCommand3 = LastTreeCmd()
        treeCommand3.sourceEdgeName = "name"
        treeCommand3.targetEdgeName = "tableName"
        treeCommand3.type = TreeCmdType.RENAME

        val treeCmdChain = TreeCmdChain( treeCommand1, treeCommand2, last=treeCommand3 )
        val target = treeCmdChain.execute( source )

        assertEquals( "PersonTable", target.edge("database").edges("table")[0].edge("tableName").value )
        assertEquals( "LocationTable", target.edge("database").edges("table")[1].edge("tableName").value )
    }

    @Test
    fun test_move_vector_to_vector_with_source_selector()
    {
        val source = Node()
        source.edge("database" ).edges("table")[0].edge("name").value = "PersonTable"
        source.edge("database" ).edges("table")[1].edge("name").value = "LocationTable"

        val treeCommand1 = InnerTreeCmd()
        treeCommand1.sourceEdgeName = "database"
        treeCommand1.type = TreeCmdType.MOVE

        val treeCommand2 = InnerTreeCmd()
        treeCommand2.sourceEdgeName = "table"
        treeCommand2.type = TreeCmdType.MOVE
        treeCommand2.sourceType = EdgeType.VECTOR
        treeCommand2.targetType = EdgeType.VECTOR

        val sourceSelector = SourceSelector()
        sourceSelector.type = SourceSelectorType.SLICE
        sourceSelector.startIndex = 1
        sourceSelector.lastIndex = 1
        treeCommand2.sourceSelector = sourceSelector

        val treeCommand3 = LastTreeCmd()
        treeCommand3.sourceEdgeName = "name"
        treeCommand3.targetEdgeName = "tableName"
        treeCommand3.type = TreeCmdType.RENAME

        val treeCmdChain = TreeCmdChain( treeCommand1, treeCommand2, last=treeCommand3 )
        val target = treeCmdChain.execute( source )

        assertEquals( "LocationTable", target.edge("database").edges("table")[0].edge("tableName").value )
    }

    @Test
    fun test_move_vector_to_vector_with_source_and_target_selector()
    {
        val source = Node()
        source.edge("database" ).edges("table")[0].edge("name").value = "PersonTable"
        source.edge("database" ).edges("table")[0].edge("visibility").value = "public"
        source.edge("database" ).edges("table")[1].edge("name").value = "LocationTable"
        source.edge("database" ).edges("table")[1].edge("visibility").value = "private"

        val treeCommand1 = InnerTreeCmd()
        treeCommand1.sourceEdgeName = "database"
        treeCommand1.type = TreeCmdType.MOVE

        val treeCommand2a = InnerTreeCmd()
        treeCommand2a.sourceEdgeName = "table"
        treeCommand2a.type = TreeCmdType.MOVE
        treeCommand2a.sourceType = EdgeType.VECTOR
        treeCommand2a.targetType = EdgeType.VECTOR

        val sourceSelector2a = SourceSelector()
        sourceSelector2a.type = SourceSelectorType.SLICE
        sourceSelector2a.startIndex = 0
        sourceSelector2a.lastIndex = 1
        treeCommand2a.sourceSelector = sourceSelector2a

        val targetSelector2a = TargetSelector()
        targetSelector2a.type = TargetSelectorType.OVERWRITE_SLICE
        targetSelector2a.startIndex = 1
        treeCommand2a.targetSelector = targetSelector2a

        val treeCommand2b = InnerTreeCmd()
        treeCommand2b.sourceEdgeName = "table"
        treeCommand2b.type = TreeCmdType.MOVE
        treeCommand2b.sourceType = EdgeType.VECTOR
        treeCommand2b.targetType = EdgeType.VECTOR

        val sourceSelector2b = SourceSelector()
        sourceSelector2b.type = SourceSelectorType.SLICE
        sourceSelector2b.startIndex = 0
        sourceSelector2b.lastIndex = 1
        treeCommand2b.sourceSelector = sourceSelector2b

        val targetSelector2b = TargetSelector()
        targetSelector2b.type = TargetSelectorType.OVERWRITE_ID
        treeCommand2b.targetSelector = targetSelector2b

        val treeCommand3a = LastTreeCmd()
        treeCommand3a.sourceEdgeName = "name"
        treeCommand3a.targetEdgeName = "tableName"
        treeCommand3a.type = TreeCmdType.RENAME

        val treeCommand3b = LastTreeCmd()
        treeCommand3b.sourceEdgeName = "visibility"
        treeCommand3b.targetEdgeName = "availability"
        treeCommand3b.type = TreeCmdType.RENAME

        val context = Context()
        val treeCmdChain1 = TreeCmdChain( treeCommand1, treeCommand2a, last=treeCommand3a, context=context )
        val treeCmdChain2 = TreeCmdChain( treeCommand1, treeCommand2b, last=treeCommand3b, context=context )
        val target = treeCmdChain1.execute( source )
        treeCmdChain2.execute( source, target )

        assertEquals( "PersonTable", target.edge("database").edges("table")[1].edge("tableName").value )
        assertEquals( "public", target.edge("database").edges("table")[1].edge("availability").value )
        assertEquals( "LocationTable", target.edge("database").edges("table")[2].edge("tableName").value )
        assertEquals( "private", target.edge("database").edges("table")[2].edge("availability").value )
    }

    @Test
    fun test_move_vector_to_vector_with_source_expression()
    {
        val source = Node()
        source.edge("database" ).edges("table")[0].edge("name").value = "PersonTable"
        source.edge("database" ).edges("table")[0].edge("visibility").value = "public"
        source.edge("database" ).edges("table")[0].edge("cols").value = 2
        source.edge("database" ).edges("table")[1].edge("name").value = "LocationTable"
        source.edge("database" ).edges("table")[1].edge("visibility").value = "private"
        source.edge("database" ).edges("table")[1].edge("cols").value = -1

        val treeCommand1 = InnerTreeCmd()
        treeCommand1.sourceEdgeName = "database"
        treeCommand1.type = TreeCmdType.MOVE

        val treeCommand2 = InnerTreeCmd()
        treeCommand2.sourceEdgeName = "table"
        treeCommand2.type = TreeCmdType.MOVE
        treeCommand2.sourceType = EdgeType.VECTOR
        treeCommand2.targetType = EdgeType.VECTOR

        val sourceSelector2 = SourceSelector()
        sourceSelector2.type = SourceSelectorType.SELECT
        sourceSelector2.selectExpression = "cols > 0"
        treeCommand2.sourceSelector = sourceSelector2

        val targetSelector2 = TargetSelector()
        targetSelector2.type = TargetSelectorType.APPEND
        treeCommand2.targetSelector = targetSelector2

        val treeCommand3 = LastTreeCmd()
        treeCommand3.sourceEdgeName = "name"
        treeCommand3.targetEdgeName = "tableName"
        treeCommand3.valueExpression = "it"
        treeCommand3.type = TreeCmdType.RENAME

        val context = Context()
        val treeCmdChain1 = TreeCmdChain( treeCommand1, treeCommand2, last=treeCommand3, context=context )
        val target = treeCmdChain1.execute( source )

        assertEquals( "PersonTable", target.edge("database").edges("table")[0].edge("tableName").value )
        assertTrue( target.edge("database").edges("table").size() == 1 )
    }

    @Test
    fun test_move_value_expression_of_two_values()
    {
        val source = Node()
        source.edge("a").edge("b").value = 1
        source.edge("a").edge("c").value = 2

        val treeCommand1 = InnerTreeCmd()
        treeCommand1.sourceEdgeName = "a"
        treeCommand1.targetEdgeName = "x"
        treeCommand1.type = TreeCmdType.RENAME

        val treeCommand2 = LastTreeCmd()
        treeCommand2.targetEdgeName = "y"
        treeCommand2.type = TreeCmdType.RENAME
        treeCommand2.valueExpression = "b+c"

        val context = Context()
        val treeCmdChain1 = TreeCmdChain( treeCommand1, last=treeCommand2, context=context )
        val target = treeCmdChain1.execute( source )

        assertEquals( 3, target.edge("x").edge("y").value )
    }

    @Test
    fun test_literal_assignment()
    {
        val treeCommand1 = InnerTreeCmd()
        treeCommand1.targetEdgeName = "x"
        treeCommand1.type = TreeCmdType.INSERT

        val treeCommand2 = LastTreeCmd()
        treeCommand2.targetEdgeName = "y"
        treeCommand2.type = TreeCmdType.INSERT
        treeCommand2.valueExpression = "42"

        val context = Context()
        val treeCmdChain1 = TreeCmdChain( treeCommand1, last=treeCommand2, context=context )
        val target = treeCmdChain1.execute( Node() )

        assertEquals( 42, target.edge("x").edge("y").value )
    }

    @Test
    fun test_insert_into_collection()
    {
        val treeCommand1 = InnerTreeCmd()
        treeCommand1.sourceEdgeName = "database"
        treeCommand1.type = TreeCmdType.MOVE

        val treeCommand2 = InnerTreeCmd()
        treeCommand2.sourceEdgeName = "table"
        treeCommand2.type = TreeCmdType.MOVE
        treeCommand2.sourceType = EdgeType.VECTOR
        treeCommand2.targetType = EdgeType.VECTOR

        val treeCommand3 = LastTreeCmd()
        treeCommand3.sourceEdgeName = "name"
        treeCommand3.targetEdgeName = "tableName"
        treeCommand3.type = TreeCmdType.RENAME

        val treeCommand4 = InnerTreeCmd()
        treeCommand4.sourceEdgeName = "database"
        treeCommand4.type = TreeCmdType.MOVE

        val treeCommand5 = InnerTreeCmd()
        treeCommand5.sourceEdgeName = "table"
        treeCommand5.type = TreeCmdType.MOVE
        treeCommand5.sourceType = EdgeType.VECTOR
        treeCommand5.targetType = EdgeType.VECTOR
        treeCommand5.targetSelector.type = TargetSelectorType.INSERT
        treeCommand5.targetSelector.startIndex = 1

        val treeCommand6 = LastTreeCmd()
        treeCommand6.sourceEdgeName = "tableName"
        treeCommand6.type = TreeCmdType.MOVE

        val source1 = Node()
        source1.edge("database" ).edges("table")[0].edge("name").value = "PersonTable"
        source1.edge("database" ).edges("table")[1].edge("name").value = "LocationTable"
        val treeCmdChain1 = TreeCmdChain( treeCommand1, treeCommand2, last=treeCommand3 )
        var target = treeCmdChain1.execute( source1 )

        val source2 = Node()
        source2.edge("database" ).edges("table")[0].edge("tableName").value = "HelloTable1"
        source2.edge("database" ).edges("table")[1].edge("tableName").value = "HelloTable2"
        val treeCmdChain2 = TreeCmdChain( treeCommand4, treeCommand5, last=treeCommand6 )
        target = treeCmdChain2.execute( source2, target )

        assertEquals( "PersonTable", target.edge("database").edges("table")[0].edge("tableName").value )
        assertEquals( "HelloTable1", target.edge("database").edges("table")[1].edge("tableName").value )
        assertEquals( "HelloTable2", target.edge("database").edges("table")[2].edge("tableName").value )
        assertEquals( "LocationTable", target.edge("database").edges("table")[3].edge("tableName").value )
    }

    @Test
    fun test_insert_vector_literal()
    {
        val treeCommand1 = InnerTreeCmd()
        treeCommand1.targetEdgeName = "database"
        treeCommand1.type = TreeCmdType.INSERT

        val treeCommand2 = InnerTreeCmd()
        treeCommand2.targetEdgeName = "table"
        treeCommand2.type = TreeCmdType.INSERT
        treeCommand2.targetType = EdgeType.VECTOR

        val treeCommand3 = LastTreeCmd()
        treeCommand3.targetEdgeName = "tableName"
        treeCommand3.valueExpression = "'HelloTable'"
        treeCommand3.type = TreeCmdType.INSERT

        val treeCmdChain1 = TreeCmdChain( treeCommand1, treeCommand2, last=treeCommand3 )
        var target = treeCmdChain1.execute( Node() )

        assertEquals( "HelloTable", target.edge("database").edges("table")[0].edge("tableName").value )
    }
}

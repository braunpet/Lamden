package org.lamden.intermediate

import de.fhws.applab.blackburn.lamden.intermediate.*
import org.lamden.intermediate.IVisitor


interface ILamdenIntermediateVisitor : IVisitor
{
    fun enterTransformationRules(obj: TransformationRules)
    {
    }

    fun exitTransformationRules(obj: TransformationRules)
    {
    }

    fun enterImportStatement(obj: ImportStatement)
    {
    }

    fun exitImportStatement(obj: ImportStatement)
    {
    }

    fun enterCopyStatement(obj: CopyStatement)
    {
    }

    fun exitCopyStatement(obj: CopyStatement)
    {
    }

    fun enterFunction(obj: Function)
    {
    }

    fun exitFunction(obj: Function)
    {
    }

    fun enterFunctionParameter(obj: FunctionParameter)
    {
    }

    fun exitFunctionParameter(obj: FunctionParameter)
    {
    }

    fun enterLeftHandSide(obj: LeftHandSide)
    {
    }

    fun exitLeftHandSide(obj: LeftHandSide)
    {
    }

    fun enterLeftHandAttribute(obj: LeftHandAttribute)
    {
    }

    fun exitLeftHandAttribute(obj: LeftHandAttribute)
    {
    }

    fun enterRightHandSide(obj: RightHandSide)
    {
    }

    fun exitRightHandSide(obj: RightHandSide)
    {
    }

    fun enterRightHandAttribute(obj: RightHandAttribute)
    {
    }

    fun exitRightHandAttribute(obj: RightHandAttribute)
    {
    }

    fun enterFilterExpression(obj: FilterExpression)
    {

    }

    fun exitFilterExpression(obj: FilterExpression)
    {
       
    }

}

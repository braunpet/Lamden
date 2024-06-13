package de.fhws.applab.blackburn.lamden.intermediate.utils

interface IAttributDataTypeProvider
{
    fun getPrimitiveDataTypeOfLastAttribute(vararg attributeName: String): String
    fun getMetaModelDataTypeOfLastAttribute(vararg attributeName: String): String
}

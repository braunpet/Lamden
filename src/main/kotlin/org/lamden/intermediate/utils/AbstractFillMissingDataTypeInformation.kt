package de.fhws.applab.blackburn.lamden.intermediate.utils

import org.lamden.intermediate.AbstractAttribute
import org.lamden.intermediate.ILamdenIntermediateVisitor

abstract class AbstractFillMissingDataTypeInformation(private val dataTypeProvider: IAttributDataTypeProvider) :
    ILamdenIntermediateVisitor
{
    protected fun setDataTypeOfLastAttribut(chain: MutableList<out AbstractAttribute>)
    {
        val chainOfAttributes = collectAllAttributeNames(chain)
        val dataType = this.dataTypeProvider.getPrimitiveDataTypeOfLastAttribute(*chainOfAttributes.toTypedArray())
        val lastAttribut = chain.last()
        lastAttribut.className = dataType
    }

    protected fun setDataTypeOfAllArrayAttributes(chain: MutableList<out AbstractAttribute>)
    {
        var workingChain = mutableListOf<String>()

        for (attribute in chain)
        {
            workingChain.add(attribute.attributeName)

            if (attribute.isArray)
            {
                val dataType = this.dataTypeProvider.getMetaModelDataTypeOfLastAttribute(*workingChain.toTypedArray())
                attribute.className = dataType
            }
        }
    }

    private fun collectAllAttributeNames(chain: MutableList<out AbstractAttribute>): List<String>
    {
        return chain.map { it.attributeName }.toList()
    }
}

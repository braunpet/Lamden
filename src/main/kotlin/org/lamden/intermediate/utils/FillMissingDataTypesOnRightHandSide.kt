package de.fhws.applab.blackburn.lamden.intermediate.utils

import org.lamden.intermediate.FunctionParameterType
import org.lamden.intermediate.RightHandSide

class FillMissingDataTypesOnRightHandSide(dataTypeProvider: IAttributDataTypeProvider) :
    AbstractFillMissingDataTypeInformation(dataTypeProvider)
{

    override fun enterRightHandSide(obj: RightHandSide)
    {
        for (parameter in obj.function.parameters)
        {
            if (parameter.type != FunctionParameterType.LITERAL_VALUE)
            {
                setDataTypeOfLastAttribut(parameter.attributeChain)
                setDataTypeOfAllArrayAttributes(parameter.attributeChain)
            }
        }
    }

}

package org.blackburn.lamden.intermediate


abstract class AbstractAttribute : AbstractModel<ILamdenIntermediateVisitor>
{
    var attributeName = ""
    var isArray = false
    var className = ""

    constructor(name: String)
    {
        this.attributeName = name
    }

    constructor(name: String, isarr: Boolean) : this(name)
    {
        this.isArray = isarr
    }
}

package org.blackburn.lamden.intermediate


abstract class AbstractModel<V : IVisitor>
{

    abstract fun accept(visitor: V)

    protected fun <E : AbstractModel<V>> accept(visitor: V, c: MutableCollection<E>)
    {
        c.forEach { e -> e.accept(visitor) }
    }

    protected fun <E : AbstractModel<V>> accept(visitor: V, vararg el: E)
    {
        el.forEach { e -> e.accept(visitor) }
    }


}

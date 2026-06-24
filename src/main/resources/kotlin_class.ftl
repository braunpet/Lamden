<#macro typeRef t>
${t.name}<#if t.typeArg??><${t.typeArg}></#if><#if t.nullable>?</#if><#rt>
</#macro>
<#macro annRef ann>
    @${ann.name}<#if ann.arguments?has_content>(<#list ann.arguments as arg><#if arg.name??>${arg.name} = </#if>${arg.value}<#sep>, </#sep></#list>)</#if>
</#macro>
<#-- Import-Scan: alle Typnamen durchsuchen, Flags für benötigte Imports setzen -->
<#assign needsUUID = false>
<#list declarations as d><#list (d.constructorParams)![] as p><#if ((p.type.name)!"") == "UUID"><#assign needsUUID = true></#if></#list><#list (d.properties)![] as p><#if ((p.type.name)!"") == "UUID"><#assign needsUUID = true></#if></#list><#list (d.functions)![] as fn><#list (fn.parameters)![] as p><#if ((p.type.name)!"") == "UUID"><#assign needsUUID = true></#if></#list><#if ((fn.returnType.name)!"") == "UUID"><#assign needsUUID = true></#if></#list></#list>
package ${packageName}
<#if needsUUID>

import java.util.UUID
</#if>
<#list declarations as decl>

<#if decl.kind == "ENUM_CLASS">
<#if (decl.visibility)! == "INTERNAL">internal <#elseif (decl.visibility)! == "PROTECTED">protected <#elseif (decl.visibility)! == "PRIVATE">private </#if>enum class ${decl.name} {
<#list (decl.entries)![] as entry>
    ${entry.name}<#if entry?has_next>,</#if>
</#list>
}
<#else>
<#assign params = (decl.constructorParams)![]>
<#assign props  = (decl.properties)![]>
<#assign fns    = (decl.functions)![]>
<#assign inits  = (decl.initBlocks)![]>
<#assign hasParamConstraints = false>
<#list params as p><#if !((p.type.nullable)!false) && ((p.constraints)![])?has_content><#assign hasParamConstraints = true></#if></#list>
<#assign hasBody = props?has_content || fns?has_content || inits?has_content || hasParamConstraints>
<#if !params?has_content>
<#if (decl.visibility)! == "INTERNAL">internal <#elseif (decl.visibility)! == "PROTECTED">protected <#elseif (decl.visibility)! == "PRIVATE">private </#if><#if decl.kind == "DATA_CLASS">data class<#elseif decl.kind == "OPEN_CLASS">open class<#elseif decl.kind == "ABSTRACT_CLASS">abstract class<#else>class</#if> ${decl.name}()<#if hasBody> {</#if>
<#else>
<#if (decl.visibility)! == "INTERNAL">internal <#elseif (decl.visibility)! == "PROTECTED">protected <#elseif (decl.visibility)! == "PRIVATE">private </#if><#if decl.kind == "DATA_CLASS">data class<#elseif decl.kind == "OPEN_CLASS">open class<#elseif decl.kind == "ABSTRACT_CLASS">abstract class<#else>class</#if> ${decl.name}(
<#list params as param>
<#list (param.annotations)![] as ann>
<@annRef ann/>
</#list>
    <#if param.mutability == "VAR">var<#else>val</#if> ${param.name}: <@typeRef param.type/><#if param.defaultValue??> = ${param.defaultValue}</#if><#if param?has_next>,</#if>
</#list>
)<#if hasBody> {</#if>
</#if>
<#if hasBody>
<#list props as prop>
    <#if prop.mutability == "VAR">var<#else>val</#if> ${prop.name}: <@typeRef prop.type/><#if prop.defaultValue??> = ${prop.defaultValue}</#if>
</#list>
<#if props?has_content && (fns?has_content || inits?has_content)>

</#if>
<#list fns as fn>
    <#if fn.abstract>abstract </#if>fun ${fn.name}(<#list (fn.parameters)![] as p>${p.name}: <@typeRef p.type/><#sep>, </#sep></#list>)<#if fn.returnType??>: <@typeRef fn.returnType/></#if><#if !fn.abstract> { TODO() }</#if>
</#list>
<#if fns?has_content && (inits?has_content || hasParamConstraints)>

</#if>
<#if inits?has_content || hasParamConstraints>
    init {
<#list inits as ib>
        require(${ib.expression})<#if ((ib.message)!"") != ""> { "${ib.message}" }</#if>
</#list>
<#list params as param>
<#if !((param.type.nullable)!false)>
<#list (param.constraints)![] as c>
        require(<#if param.type.name == "String">${param.name}.length<#else>${param.name}</#if> <#if c.kind == "MIN">>=<#else><=</#if> ${c.value})<#if ((c.message)!"") != ""> { "${c.message}" }</#if>
</#list>
</#if>
</#list>
    }
</#if>
}
</#if>
</#if>
</#list>

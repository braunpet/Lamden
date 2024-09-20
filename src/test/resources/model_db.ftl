package ${basePackage}.database.hibernate.models;

import de.fhws.fiw.fds.sutton.server.database.hibernate.models.AbstractDBModel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "${name}")
public class ${name}DB extends AbstractDBModel {

<#list attributes as attribute>
    @Column(name = "${attribute.name}")
    private ${attribute.type} ${attribute.name};

</#list>
    public ${name}DB() {

    }

<#list attributes as attribute>
    public ${attribute.type} get${attribute.name?cap_first}() {
        return ${attribute.name};
    }

    public void set${attribute.name?cap_first}(${attribute.type} ${attribute.name}) {
        this.${attribute.name} = ${attribute.name};
    }

</#list>
}
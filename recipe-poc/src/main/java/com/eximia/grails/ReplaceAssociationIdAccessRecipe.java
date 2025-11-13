package com.eximia.grails;

import org.openrewrite.ExecutionContext;
import org.openrewrite.Recipe;
import org.openrewrite.TreeVisitor;
import org.openrewrite.groovy.GroovyVisitor;
import org.openrewrite.groovy.tree.G;
import org.openrewrite.java.tree.J;
import org.openrewrite.marker.Markers;

import java.time.Duration;
import java.util.Collections;
import java.util.Set;
import java.util.UUID;

/**
 * Recipe AST (compatível com OpenRewrite 8.17)
 * Substitui acessos do tipo obj.customerId -> obj.customer.id
 * Ignora chaves de Map e literais.
 */
public class ReplaceAssociationIdAccessRecipe extends Recipe {

    @Override
    public String getDisplayName() {
        return "Substituir .xxxId por .xxx.id (Groovy, GORM2→GORM6)";
    }

    @Override
    public String getDescription() {
        return "Transforma acessos obj.customerId em obj.customer.id evitando tocar em Map keys ou strings.";
    }

    @Override
    public Set<String> getTags() {
        return Collections.singleton("grails-gorm-migration");
    }

    @Override
    public TreeVisitor<?, ExecutionContext> getVisitor() {
        return new GroovyVisitor<ExecutionContext>() {

//            private boolean isInMapKey() {
//                if (getCursor().getParent() == null) return false;
//                Object parent = getCursor().getParent().getValue();
//                return parent instanceof G.MapEntry &&
//                        ((G.MapEntry) parent).getKey() == getCursor().getValue();
//            }
//
//            @Override
//            public J visitFieldAccess(J.FieldAccess fa, ExecutionContext ctx) {
//                if (isInMapKey()) {
//                    return fa;
//                }
//
//                String name = fa.getName().getSimpleName();
//                if (name.endsWith("Id") && name.length() > 2) {
//                    String base = name.substring(0, name.length() - 2);
//
//                    // Cria o identificador intermediário .customer
//                    J.Identifier baseIdentifier = new J.Identifier(
//                            UUID.randomUUID(),
//                            fa.getName().getPrefix(),
//                            Markers.EMPTY,
//                            base,
//                            null,
//                            null
//                    );
//
//                    // Clona o FieldAccess original e substitui o nome por .customer
//                    J.FieldAccess baseAccess = fa.withName(baseIdentifier);
//
//                    // Cria o identificador final .id
//                    J.Identifier idIdentifier = new J.Identifier(
//                            UUID.randomUUID(),
//                            fa.getName().getPrefix(),
//                            Markers.EMPTY,
//                            "id",
//                            null,
//                            null
//                    );
//
//                    // Usa withTarget() em vez de withSelect()
//                    J.FieldAccess finalAccess = fa.withTarget(baseAccess).withName(idIdentifier);
//
//                    return finalAccess;
//                }
//                return super.visitFieldAccess(fa, ctx);
//            }
        };
    }

    @Override
    public Duration getEstimatedEffortPerOccurrence() {
        return Duration.ofMinutes(1);
    }
}

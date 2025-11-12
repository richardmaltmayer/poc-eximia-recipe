package com.eximia.grails;

import org.openrewrite.ExecutionContext;
import org.openrewrite.Recipe;
import org.openrewrite.TreeVisitor;
import org.openrewrite.groovy.GroovyVisitor;
import org.openrewrite.java.tree.J;

public class CreateAssociationIdMethodRecipe extends Recipe {

    @Override
    public String getDisplayName() {
        return "Criação de métodos de acesso à associationId";
    }

    @Override
    public String getDescription() {
        return "Criação de métodos de acesso à associationId";
    }

    @Override
    public TreeVisitor<?, ExecutionContext> getVisitor() {
        return new GroovyVisitor<ExecutionContext>() {

            @Override
            public J visitClassDeclaration(J.ClassDeclaration classDecl, ExecutionContext executionContext) {
                System.out.println("visitClassDeclaration: " + classDecl.getSimpleName());
                return super.visitClassDeclaration(classDecl, executionContext);
            }

            @Override
            public J visitFieldAccess(J.FieldAccess fieldAccess, ExecutionContext executionContext) {
                System.out.println("visitFieldAccess: " + fieldAccess.getSimpleName());



                return super.visitFieldAccess(fieldAccess, executionContext);
            }
        };
    }
}

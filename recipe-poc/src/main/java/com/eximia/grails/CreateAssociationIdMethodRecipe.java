package com.eximia.grails;

import org.jetbrains.annotations.NotNull;
import org.openrewrite.*;
import org.openrewrite.groovy.GroovyVisitor;
import org.openrewrite.groovy.tree.G;
import org.openrewrite.java.tree.*;
import org.openrewrite.marker.Markers;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class CreateAssociationIdMethodRecipe extends Recipe {

    @Override
    public String getDisplayName() {
        return "CreateAssociationIdMethodRecipe";
    }

    @Override
    public String getDescription() {
        return "CreateAssociationIdMethodRecipe";
    }

    @Override
    public TreeVisitor<?, ExecutionContext> getVisitor() {
        return new GroovyVisitor<ExecutionContext>() {
            @Override
            public J visitClassDeclaration(G.ClassDeclaration classDeclaration, ExecutionContext executionContext) {
                Set<String> abstractWithDomainSubclasses = executionContext.computeMessageIfAbsent("abstractWithDomainSubclasses", k -> ConcurrentHashMap.newKeySet());

                TypeTree extending = classDeclaration.getExtends();
                if (extending != null) {
                    String sourcePath = getCursor().firstEnclosingOrThrow(SourceFile.class).getSourcePath().toString();

                    if (sourcePath.contains("grails-app/domain/")) {
                        String parentName = extending.toString();
                        abstractWithDomainSubclasses.add(parentName);
                    }
                }

                Boolean isAbstract = classDeclaration.hasModifier(J.Modifier.Type.Abstract);
                if (!isAbstract) return classDeclaration;

                JavaType.FullyQualified abstractType = TypeUtils.asFullyQualified(classDeclaration.getType());
                if (abstractType == null) return classDeclaration;

                if (classDeclaration.hasModifier(J.Modifier.Type.Abstract)) {
                    String className = classDeclaration.getSimpleName();

                    if (abstractWithDomainSubclasses.contains(className)) {
                        Set<String> propertyNameList = verifyClassProperties(classDeclaration);
                        if (propertyNameList.isEmpty()) return classDeclaration;

                        J.ClassDeclaration updatedClass = classDeclaration;
                        List<Statement> statements = new ArrayList<>(updatedClass.getBody().getStatements());

                        for (String propertyName : propertyNameList) {
                            String methodName = "get" + capitalize(propertyName) + "Id";

                            if (hasMethod(classDeclaration, methodName)) continue;

                            J.Return returnStatement = buildReturnStatement(propertyName);
                            J.Block methodBody = buildMethodBody(returnStatement);
                            J.MethodDeclaration newMethod = buildMethodDeclaration(methodName, methodBody);

                            statements.add(newMethod);
                        }

                        updatedClass = updatedClass.withBody(updatedClass.getBody().withStatements(statements));

                        return updatedClass;
                    }

                    return super.visitClassDeclaration(classDeclaration, executionContext);
                }

                return classDeclaration;
            }

            private Set<String> verifyClassProperties(J.ClassDeclaration classDeclaration) {
                Set<String> propertyNameList = new HashSet<>();

                if (classDeclaration.hasModifier(J.Modifier.Type.Abstract)) {
                    for (Statement statement : classDeclaration.getBody().getStatements()) {
                        if (statement instanceof J.VariableDeclarations) {
                            J.VariableDeclarations varDecl = (J.VariableDeclarations) statement;

                            if (isDomainProperty(varDecl)) {
                                String propertyName = varDecl.getVariables().get(0).getSimpleName();
                                propertyNameList.add(propertyName);
                            }
                        }
                    }
                }

                return propertyNameList;
            }

            private boolean isDomainProperty(J.VariableDeclarations variableDeclarations) {
                JavaType type = variableDeclarations.getType();

                if (type instanceof JavaType.FullyQualified) {
                    JavaType.FullyQualified fullyQualified = (JavaType.FullyQualified) type;
                    String packageName = fullyQualified.getPackageName();

                    return packageName.contains(".domain");
                }

                return false;
            }

            private String capitalize(String str) {
                return str.substring(0, 1).toUpperCase() + str.substring(1);
            }

            public boolean hasMethod(G.ClassDeclaration classDeclaration, String methodName) {
                if (classDeclaration == null) {
                    return false;
                }

                return classDeclaration.getBody().getStatements().stream()
                        .filter(J.MethodDeclaration.class::isInstance)
                        .map(J.MethodDeclaration.class::cast)
                        .anyMatch(method -> method.getSimpleName().equals(methodName));
            }

            private J.@NotNull MethodDeclaration buildMethodDeclaration(String methodName, J.Block methodBody) {
                J.MethodDeclaration newMethod = new J.MethodDeclaration(
                        Tree.randomId(),
                        Space.build("\n\n\t", Collections.emptyList()),
                        Markers.EMPTY,
                        Collections.emptyList(),
                        Collections.singletonList(new J.Modifier(Tree.randomId(), Space.EMPTY, Markers.EMPTY, null, J.Modifier.Type.Public, Collections.emptyList())),
                        null,
                        new J.Identifier(Tree.randomId(), Space.build(" ", Collections.emptyList()), Markers.EMPTY, Collections.emptyList(), "Long", JavaType.buildType("java.lang.Long"), null ),
                        new J.MethodDeclaration.IdentifierWithAnnotations(
                                new J.Identifier(Tree.randomId(), Space.build(" ", Collections.emptyList()), Markers.EMPTY, Collections.emptyList(), methodName, null, null),
                                Collections.emptyList()
                        ),
                        JContainer.empty(),
                        null,
                        methodBody,
                        null,
                        null
                );
                return newMethod;
            }

            private J.@NotNull Block buildMethodBody(J.Return returnStatement) {
                J.Block methodBody = new J.Block(
                        Tree.randomId(),
                        Space.build(" ", Collections.emptyList()),
                        Markers.EMPTY,
                        JRightPadded.build(false),
                        Collections.singletonList(JRightPadded.build(returnStatement)),
                        Space.build("\n\t", Collections.emptyList())
                );
                return methodBody;
            }

            private J.@NotNull Return buildReturnStatement(String propertyName) {
                J.Return returnStatement = new J.Return(
                        Tree.randomId(),
                        Space.build("\n\t\t", Collections.emptyList()),
                        Markers.EMPTY,
                        new J.TypeCast(
                                Tree.randomId(),
                                Space.build(" ", Collections.emptyList()),
                                Markers.EMPTY,
                                new J.ControlParentheses<>(
                                        Tree.randomId(),
                                        Space.EMPTY,
                                        Markers.EMPTY,
                                        JRightPadded.build(new J.Identifier(Tree.randomId(), Space.EMPTY, Markers.EMPTY, Collections.emptyList(), "Long", JavaType.buildType("java.lang.Long"), null ))
                                ),
                                new J.MethodInvocation(
                                        Tree.randomId(),
                                        Space.build(" ", Collections.emptyList()),
                                        Markers.EMPTY,
                                        null,
                                        null,
                                        new J.Identifier(Tree.randomId(), Space.EMPTY, Markers.EMPTY, Collections.emptyList(), "this.invokeMethod", null, null),
                                        JContainer.build(Arrays.asList(
                                                JRightPadded.build(new J.Literal(Tree.randomId(), Space.EMPTY, Markers.EMPTY, "getAssociationId", "\"getAssociationId\"", null, JavaType.Primitive.String)),
                                                JRightPadded.build(new J.Literal(Tree.randomId(), Space.EMPTY, Markers.EMPTY, propertyName, "\"" + propertyName + "\"", null, JavaType.Primitive.String))
                                        )),
                                        null
                                )
                        )
                );

                return returnStatement;
            }
        };
    }
}

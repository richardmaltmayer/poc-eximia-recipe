package com.eximia.grails;

import org.openrewrite.*;
import org.openrewrite.groovy.GroovyVisitor;
import org.openrewrite.groovy.tree.G;
import org.openrewrite.java.JavaTemplate;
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
            public J visitClassDeclaration(G.ClassDeclaration classDecl, ExecutionContext ctx) {
                Set<String> abstractWithDomainSubclasses = ctx.computeMessageIfAbsent("abstractWithDomainSubclasses", k -> ConcurrentHashMap.newKeySet());

                TypeTree extending = classDecl.getExtends();
                if (extending != null) {
                    String sourcePath = getCursor().firstEnclosingOrThrow(SourceFile.class).getSourcePath().toString();

                    if (sourcePath.contains("grails-app/domain/")) {
                        String parentName = extending.toString();
                        abstractWithDomainSubclasses.add(parentName);
                    }
                }

                Boolean isAbstract = classDecl.hasModifier(J.Modifier.Type.Abstract);
                if (!isAbstract) return classDecl;

                JavaType.FullyQualified abstractType = TypeUtils.asFullyQualified(classDecl.getType());
                if (abstractType == null) return classDecl;

                if (classDecl.hasModifier(J.Modifier.Type.Abstract)) {
                    String className = classDecl.getSimpleName();
                    System.out.println("Creating " + className);

                    if (abstractWithDomainSubclasses.contains(className)) {
                        Set<String> propertyNameList = verifyClassProperties(classDecl, ctx);
                        if (propertyNameList.isEmpty()) return classDecl;

                        J.ClassDeclaration updatedClass = classDecl;
                        List<Statement> statements = new ArrayList<>(updatedClass.getBody().getStatements());

                        for (String propertyName : propertyNameList) {
                            String methodName = "get" + capitalize(propertyName) + "Id";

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
                                                    JRightPadded.build(new J.Primitive(Tree.randomId(), Space.EMPTY, Markers.EMPTY, JavaType.Primitive.Long))
                                            ),
                                            new J.MethodInvocation(
                                                    Tree.randomId(),
                                                    Space.build(" ", Collections.emptyList()),
                                                    Markers.EMPTY,
                                                    null,
                                                    null,
                                                    new J.Identifier(Tree.randomId(), Space.EMPTY, Markers.EMPTY, Collections.emptyList(), "invokeMethod", null, null),
                                                    JContainer.build(Arrays.asList(
                                                            JRightPadded.build(new J.Literal(Tree.randomId(), Space.EMPTY, Markers.EMPTY, "getAssociationId", "\"getAssociationId\"", null, JavaType.Primitive.String)),
                                                            JRightPadded.build(new J.Literal(Tree.randomId(), Space.EMPTY, Markers.EMPTY, propertyName, "\"" + propertyName + "\"", null, JavaType.Primitive.String))
                                                    )),
                                                    null
                                            )
                                    )
                            );

                            J.Block methodBody = new J.Block(
                                    Tree.randomId(),
                                    Space.build(" ", Collections.emptyList()),
                                    Markers.EMPTY,
                                    JRightPadded.build(false),
                                    Collections.singletonList(JRightPadded.build(returnStatement)),
                                    Space.build("\n\t", Collections.emptyList())
                            );

                            J.MethodDeclaration newMethod = new J.MethodDeclaration(
                                    Tree.randomId(),
                                    Space.build("\n\n\t", Collections.emptyList()),
                                    Markers.EMPTY,
                                    Collections.emptyList(),
                                    Collections.singletonList(new J.Modifier(Tree.randomId(), Space.EMPTY, Markers.EMPTY, null, J.Modifier.Type.Public, Collections.emptyList())),
                                    null,
                                    new J.Primitive(Tree.randomId(), Space.build(" ", Collections.emptyList()), Markers.EMPTY, JavaType.Primitive.Long),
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

                            statements.add(newMethod);
                        }

                        updatedClass = updatedClass.withBody(updatedClass.getBody().withStatements(statements));

                        return updatedClass;
                    }

                    return super.visitClassDeclaration(classDecl, ctx);
                }

                return classDecl;
            }

            private Set<String> verifyClassProperties(J.ClassDeclaration classDecl, ExecutionContext ctx) {
                Set<String> propertyNameList = new HashSet<>();

                if (classDecl.hasModifier(J.Modifier.Type.Abstract)) {
                    for (Statement statement : classDecl.getBody().getStatements()) {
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

            private boolean isDomainProperty(J.VariableDeclarations varDecl) {
                JavaType type = varDecl.getType();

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
        };
    }
}

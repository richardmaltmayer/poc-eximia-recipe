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

                // Coletar informações de subclasses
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

                            System.out.println("add getter: " + methodName);

//                            Statement newMethod = JavaTemplate.builder(
//                                    "public Long " + methodName + "() {\n" +
//                                            "    return (Long) this.invokeMethod(\"getAssociationId\", \"" + propertyName + "\");\n" +
//                                            "}"
//                            ).build().apply(getCursor(), updatedClass.getBody().getCoordinates().lastStatement());

                            J.Return returnStatement = new J.Return(
                                    Tree.randomId(),
                                    Space.build("\n\t\t", Collections.emptyList()), // espaço antes do return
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
                                    Space.build(" ", Collections.emptyList()), // espaço antes do {
                                    Markers.EMPTY,
                                    JRightPadded.build(false), // statik
                                    Collections.singletonList(JRightPadded.build(returnStatement)), // statements
                                    Space.build("\n\t", Collections.emptyList()) // quebra de linha antes do }
                            );

                            J.MethodDeclaration newMethod = new J.MethodDeclaration(
                                    Tree.randomId(),
                                    Space.build("\n\n\t", Collections.emptyList()),
                                    Markers.EMPTY,
                                    Collections.emptyList(), // leadingAnnotations
                                    Collections.singletonList(new J.Modifier(Tree.randomId(), Space.EMPTY, Markers.EMPTY, null, J.Modifier.Type.Public, Collections.emptyList())), // modifiers
                                    null, // typeParameters
                                    new J.Primitive(Tree.randomId(), Space.build(" ", Collections.emptyList()), Markers.EMPTY, JavaType.Primitive.Long), // returnTypeExpression
                                    new J.MethodDeclaration.IdentifierWithAnnotations(
                                            new J.Identifier(Tree.randomId(), Space.build(" ", Collections.emptyList()), Markers.EMPTY, Collections.emptyList(), methodName, null, null),
                                            Collections.emptyList()
                                    ), // name
                                    JContainer.empty(), // parameters
                                    null, // throwz
                                    methodBody, // body
                                    null, // defaultValue
                                    null // methodType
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

            private J.MethodDeclaration createAccessorMethod(J.ClassDeclaration classDecl, String propertyName) {
                String methodName = "get" + capitalize(propertyName) + "Id";

                JavaTemplate methodTemplate = JavaTemplate.builder(
                                "public Long " + methodName + "() {\n" +
                                        "    return (Long) this.invokeMethod(\"getAssociationId\", \"" + propertyName + "\");\n" +
                                        "}"
                        )
                        .build();

                Statement newStatement = methodTemplate.apply(getCursor(), classDecl.getBody().getCoordinates().lastStatement());

                return (J.MethodDeclaration) newStatement;
            }

            private String capitalize(String str) {
                return str.substring(0, 1).toUpperCase() + str.substring(1);
            }
        };
    }

//    @Override
//    public J visitClassDeclaration(G.ClassDeclaration classDeclaration, ExecutionContext executionContext) {
//        Boolean isAbstract = classDeclaration.hasModifier(J.Modifier.Type.Abstract);
//        if (!isAbstract) return classDeclaration;
//
//        JavaType.FullyQualified abstractType = TypeUtils.asFullyQualified(classDeclaration.getType());
//        if (abstractType == null) return classDeclaration;
//
//        JavaType.FullyQualified classType = TypeUtils.asFullyQualified(classDeclaration.getType());
//        if (classType == null) return classDeclaration;
//
//        if (hasSubclassesInDomainPackage(classDeclaration, executionContext)) {
//            System.out.println("has sub classes in domain package");
//        }
//
//        return super.visitClassDeclaration(classDeclaration, executionContext);
//    }

}

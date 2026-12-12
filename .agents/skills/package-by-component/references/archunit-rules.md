# ArchUnit and Taikai rules for package-by-component

Replacement for the current `LayeredArchitectureTests` + the layer-specific pieces
of `TaikaiArchitectureTests`. Keep the non-layer assertions (naming conventions,
`no @Autowired fields`, `no cycles`, `no deprecated APIs`, etc.) — they still apply.

## Preconditions

- Every component package sits directly under `com.devoxx.devoxxdemo1`
- `DevoxxDemo1Application` is the only class in the root package
- Shared cross-cutting code (if any ever appears) lives in
  `com.devoxx.devoxxdemo1.shared`

## New `ComponentArchitectureTests.java`

Replaces `LayeredArchitectureTests`.

```java
package com.devoxx.devoxxdemo1.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import jakarta.persistence.Entity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RestController;

@AnalyzeClasses(
    packages = "com.devoxx.devoxxdemo1",
    importOptions = ImportOption.DoNotIncludeTests.class)
class ComponentArchitectureTests {

    // Each top-level package under com.devoxx.devoxxdemo1 is a component slice.
    // No cycles allowed between components.
    @ArchTest
    static final ArchRule components_have_no_cyclic_dependencies =
        slices().matching("com.devoxx.devoxxdemo1.(*)..").should().beFreeOfCycles();

    // The only public types in a component are the <X>Component facade and the <X>View DTO.
    // Everything else must be package-private.
    @ArchTest
    static final ArchRule only_facades_and_views_are_public =
        classes()
            .that()
            .resideInAPackage("com.devoxx.devoxxdemo1.(*)..")
            .and()
            .arePublic()
            .and()
            .areNotAnnotatedWith("org.springframework.boot.autoconfigure.SpringBootApplication")
            .should()
            .haveSimpleNameEndingWith("Component")
            .orShould()
            .haveSimpleNameEndingWith("View");

    // Controllers must live inside a component package (not in a shared web/ package)
    // and remain package-private.
    @ArchTest
    static final ArchRule controllers_live_inside_their_component =
        classes()
            .that()
            .areAnnotatedWith(RestController.class)
            .should()
            .haveSimpleNameEndingWith("Controller")
            .andShould()
            .notBePublic();

    // Services (facade impls) must be package-private and end with ComponentImpl.
    @ArchTest
    static final ArchRule services_are_component_impls =
        classes()
            .that()
            .areAnnotatedWith(Service.class)
            .should()
            .haveSimpleNameEndingWith("ComponentImpl")
            .andShould()
            .notBePublic();

    // Spring Data repositories must be package-private interfaces.
    @ArchTest
    static final ArchRule repositories_are_package_private =
        classes()
            .that()
            .areAssignableTo(JpaRepository.class)
            .and()
            .areInterfaces()
            .and()
            .resideInAPackage("com.devoxx.devoxxdemo1..")
            .should()
            .haveSimpleNameEndingWith("Repository")
            .andShould()
            .notBePublic();

    // JPA entities must be package-private.
    @ArchTest
    static final ArchRule entities_are_package_private =
        classes()
            .that()
            .areAnnotatedWith(Entity.class)
            .should()
            .notBePublic();

    // No class outside a component may reach into another component's internals.
    // The only cross-package references allowed are to the facade or view.
    @ArchTest
    static final ArchRule no_cross_component_internal_access =
        noClasses()
            .that()
            .resideInAPackage("com.devoxx.devoxxdemo1.(*)..")
            .should()
            .dependOnClassesThat()
            .resideInAPackage("com.devoxx.devoxxdemo1.(*)..")
            .andShould()
            .haveSimpleNameNotEndingWith("Component")
            .andShould()
            .haveSimpleNameNotEndingWith("View");
    // Note: refine this rule if you introduce shared types. The intent is: an import
    // from component A into component B's package must target an <X>Component or <X>View.
}
```

> Tip: the last rule (`no_cross_component_internal_access`) is strict. If migration
> is incremental, mark it `@ArchIgnore` until step 10 of the migration, then enable.

## Updated Taikai configuration

Drop the `services` location assertion and the layer-specific checks; keep the
cross-cutting ones.

```java
@Test
void shouldFollowArchitectureConventions() {
    Taikai.builder()
        .namespace("com.devoxx.devoxxdemo1")
        .java(java -> java
            .utilityClassesShouldBeFinalAndHavePrivateConstructor()
            .methodsShouldNotDeclareGenericExceptions()
            .noUsageOfDeprecatedAPIs()
            .imports(imports -> imports.shouldHaveNoCycles()))
        .spring(spring -> spring
            .noAutowiredFields()
            .controllers(controllers -> controllers
                .shouldBeAnnotatedWithRestController()
                .namesShouldEndWithController())
            .repositories(repositories -> repositories
                .namesShouldEndWithRepository()))
        // services block removed — Taikai asserts @Service naming, but we rename
        // to <X>ComponentImpl, which Taikai's default rule doesn't match.
        // ComponentArchitectureTests handles the facade/impl naming instead.
        .test(test -> test.junit5(junit5 -> junit5
            .classesShouldNotBeAnnotatedWithDisabled()
            .methodsShouldNotBeAnnotatedWithDisabled()))
        .build()
        .checkAll();
}
```

## What is gone and why

| Old rule | Replaced by | Why |
|---|---|---|
| `controllers_live_in_web_package` | `controllers_live_inside_their_component` | Controllers live with their component now. |
| `services_live_in_service_package` | `services_are_component_impls` | No shared service layer. |
| `repository_interfaces_live_in_repository_package` | `repositories_are_package_private` | No shared repository layer. |
| `entities_live_in_entity_package_and_are_annotated` | `entities_are_package_private` | No shared entity layer. |
| `web_layer_must_not_access_repositories_directly` | `no_cross_component_internal_access` | Covered by the broader cross-component rule. |
| `layered_architecture_is_respected` | *(deleted)* | Package-by-layer is gone. |

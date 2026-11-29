package com.devoxx.devoxxdemo1.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;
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
class LayeredArchitectureTests {

  @ArchTest
  static final ArchRule layered_architecture_is_respected =
      layeredArchitecture()
          .consideringAllDependencies()
          .layer("Domain")
          .definedBy("..entity..")
          .layer("Repository")
          .definedBy("..repository..")
          .layer("Service")
          .definedBy("..service..")
          .layer("Web")
          .definedBy("..web..")
          .whereLayer("Web")
          .mayNotBeAccessedByAnyLayer()
          .whereLayer("Service")
          .mayOnlyBeAccessedByLayers("Web")
          .whereLayer("Repository")
          .mayOnlyBeAccessedByLayers("Service")
          .whereLayer("Domain")
          .mayOnlyBeAccessedByLayers("Repository", "Service", "Web");

  @ArchTest
  static final ArchRule no_cycles_between_top_level_packages =
      slices().matching("com.devoxx.devoxxdemo1.(*)..").should().beFreeOfCycles();

  @ArchTest
  static final ArchRule controllers_live_in_web_package =
      classes()
          .that()
          .areAnnotatedWith(RestController.class)
          .should()
          .resideInAPackage("..web..")
          .andShould()
          .haveSimpleNameEndingWith("Controller");

  @ArchTest
  static final ArchRule services_live_in_service_package =
      classes()
          .that()
          .areAnnotatedWith(Service.class)
          .should()
          .resideInAPackage("..service..")
          .andShould()
          .haveSimpleNameEndingWith("Service");

  @ArchTest
  static final ArchRule repository_interfaces_live_in_repository_package =
      classes()
          .that()
          .areAssignableTo(JpaRepository.class)
          .and()
          .areInterfaces()
          .and()
          .resideInAPackage("com.devoxx.devoxxdemo1..")
          .should()
          .resideInAPackage("..repository..")
          .andShould()
          .haveSimpleNameEndingWith("Repository");

  @ArchTest
  static final ArchRule entities_live_in_entity_package_and_are_annotated =
      classes()
          .that()
          .resideInAPackage("..entity..")
          .and()
          .areNotEnums()
          .should()
          .beAnnotatedWith(Entity.class);

  @ArchTest
  static final ArchRule web_layer_must_not_access_repositories_directly =
      noClasses()
          .that()
          .resideInAPackage("..web..")
          .should()
          .dependOnClassesThat()
          .resideInAPackage("..repository..");
}

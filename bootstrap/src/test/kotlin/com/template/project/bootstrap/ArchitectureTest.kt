package com.template.project.bootstrap

import com.tngtech.archunit.core.importer.ImportOption
import com.tngtech.archunit.junit.AnalyzeClasses
import com.tngtech.archunit.junit.ArchTest
import com.tngtech.archunit.lang.ArchRule
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses
import com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices

@AnalyzeClasses(
    packages = ["com.template.project"],
    importOptions = [ImportOption.DoNotIncludeTests::class],
)
class ArchitectureTest {

    @ArchTest
    val `domain must be pure kotlin with zero framework dependencies`: ArchRule =
        noClasses()
            .that().resideInAPackage("..domain..")
            .should().dependOnClassesThat().resideInAnyPackage(
                "org.springframework..",
                "jakarta.persistence..",
                "org.jooq..",
                "com.fasterxml.jackson..",
                "org.apache.kafka..",
            )

    @ArchTest
    val `domain model must not depend on ports or usecases`: ArchRule =
        noClasses()
            .that().resideInAPackage("..domain.model..")
            .should().dependOnClassesThat().resideInAnyPackage(
                "..domain.port..",
                "..domain.usecase..",
            )

    @ArchTest
    val `domain usecases must not depend on application or infrastructure`: ArchRule =
        noClasses()
            .that().resideInAPackage("..domain.usecase..")
            .should().dependOnClassesThat().resideInAnyPackage(
                "..application..",
                "..infrastructure..",
            )

    @ArchTest
    val `adapters must not depend on domain usecase implementations`: ArchRule =
        noClasses()
            .that().resideInAnyPackage("..application..", "..infrastructure..")
            .should().dependOnClassesThat().resideInAPackage("..domain.usecase..")

    @ArchTest
    val `application and infrastructure layers must not depend on each other`: ArchRule =
        noClasses()
            .that().resideInAPackage("..application..")
            .should().dependOnClassesThat().resideInAPackage("..infrastructure..")
            .andShould().onlyHaveDependentClassesThat().resideInAnyPackage("..bootstrap..", "..application..")

    @ArchTest
    val `driving adapters must not depend on outbound spi ports`: ArchRule =
        noClasses()
            .that().resideInAPackage("..application..")
            .should().dependOnClassesThat().resideInAPackage("..domain.port..spi..")

    @ArchTest
    val `driven adapters must not depend on inbound api command ports`: ArchRule =
        noClasses()
            .that().resideInAPackage("..infrastructure..")
            .should().dependOnClassesThat().resideInAPackage("..domain.port..api.command..")

    @ArchTest
    val `bounded context domain models must not depend on each other`: ArchRule =
        slices()
            .matching("..domain.model.(*)..")
            .should().notDependOnEachOther()
}

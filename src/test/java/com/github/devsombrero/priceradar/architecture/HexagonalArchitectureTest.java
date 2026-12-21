package com.github.devsombrero.priceradar.architecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.*;

@AnalyzeClasses(
        packages = "com.github.devsombrero.priceradar",
        importOptions = ImportOption.DoNotIncludeTests.class
)
public class HexagonalArchitectureTest {

    @ArchTest
    static final ArchRule domainShouldNotDependOnFrameworks =
            noClasses()
                    .that()
                    .resideInAnyPackage("..domain..")
                    .should()
                    .dependOnClassesThat()
                    .resideInAnyPackage(
                            "org.springframework..",
                            "jakarta.persistence..",
                            "org.hibernate..",
                            "..adapter.."
                    );


    @ArchTest
    static final ArchRule applicationShouldNotDependOnAdapters =
            noClasses()
                    .that()
                    .resideInAPackage("..application..")
                    .should()
                    .dependOnClassesThat()
                    .resideInAPackage("..adapter..");


    @ArchTest
    static final ArchRule controllersShouldNotDependOnPersistence =
            noClasses()
                    .that()
                    .resideInAPackage("..adapter.in.web.controller..")
                    .should()
                    .dependOnClassesThat()
                    .resideInAPackage("..adapter.out.persistence..");

    @ArchTest
    static final ArchRule domainShouldNotDependOnApplication =
            noClasses()
                    .that()
                    .resideInAPackage("..domain..")
                    .should()
                    .dependOnClassesThat()
                    .resideInAPackage("..application..");


    @ArchTest
    static final ArchRule controllersShouldHaveControllerSuffix =
            classes()
                    .that()
                    .resideInAPackage("..adapter.in.web.controller..")
                    .should()
                    .haveSimpleNameEndingWith("Controller");

    @ArchTest
    static final ArchRule useCasesShouldHaveUseCaseSuffix =
            classes()
                    .that()
                    .resideInAPackage("..application.usecase..")
                    .should()
                    .haveSimpleNameEndingWith("UseCase");

    @ArchTest
    static final ArchRule outputPortsShouldHavePortSuffix =
            classes()
                    .that()
                    .resideInAPackage("..application.port.out..")
                    .should()
                    .haveSimpleNameEndingWith("Port");

    @ArchTest
    static final ArchRule persistenceEntitiesShouldHaveEntitySuffix =
            classes()
                    .that()
                    .resideInAPackage("..adapter.out.persistence.entity..")
                    .should()
                    .haveSimpleNameEndingWith("Entity");

    @ArchTest
    static final ArchRule repositoriesShouldHaveRepositorySuffix =
            classes()
                    .that()
                    .resideInAPackage("..adapter.out.persistence.repository..")
                    .should()
                    .haveSimpleNameEndingWith("Repository");

    @ArchTest
    static final ArchRule mappersShouldHaveMapperSuffix =
            classes()
                    .that()
                    .resideInAPackage("..adapter..mapper..")
                    .should()
                    .haveSimpleNameEndingWith("Mapper");

    @ArchTest
    static final ArchRule webDtosShouldFollowNamingConvention =
            classes()
                    .that()
                    .resideInAPackage("..adapter.in.web.dto..")
                    .should()
                    .haveNameMatching(
                            ".*(Request|Response|Dto|DTO|View)$"
                    );


    @ArchTest
    static final ArchRule constantsShouldUseUpperSnakeCase =
            fields()
                    .that()
                    .areDeclaredInClassesThat()
                    .resideInAnyPackage(
                            "..domain..",
                            "..application..",
                            "..adapter.."
                    )
                    .and()
                    .areStatic()
                    .and()
                    .areFinal()
                    .and()
                    .haveNameNotMatching("serialVersionUID")
                    .should()
                    .haveNameMatching("[A-Z][A-Z0-9_]*");

}

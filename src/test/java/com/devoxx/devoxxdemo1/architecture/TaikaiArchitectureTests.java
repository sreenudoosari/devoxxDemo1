package com.devoxx.devoxxdemo1.architecture;

import com.enofex.taikai.Taikai;
import org.junit.jupiter.api.Test;

class TaikaiArchitectureTests {

    @Test
    void shouldFollowArchitectureConventions() {
        Taikai.builder()
                .namespace("com.devoxx.devoxxdemo1")
                .java(java -> java
                        .utilityClassesShouldBeFinalAndHavePrivateConstructor()
                        .methodsShouldNotDeclareGenericExceptions()
                        .noUsageOfDeprecatedAPIs()
                        .imports(imports -> imports
                                .shouldHaveNoCycles()))
                .spring(spring -> spring
                        .noAutowiredFields()
                        .controllers(controllers -> controllers
                                .shouldBeAnnotatedWithRestController()
                                .namesShouldEndWithController())
                        .services(services -> services
                                .shouldBeAnnotatedWithService()
                                .namesShouldEndWithService())
                        .repositories(repositories -> repositories
                                .namesShouldEndWithRepository()))
                .test(test -> test
                        .junit5(junit5 -> junit5
                                .classesShouldNotBeAnnotatedWithDisabled()
                                .methodsShouldNotBeAnnotatedWithDisabled()))
                .build()
                .checkAll();
    }
}

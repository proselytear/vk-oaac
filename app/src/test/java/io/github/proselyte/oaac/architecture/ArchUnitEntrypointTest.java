package io.github.proselyte.oaac.architecture;

import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import io.micrometer.observation.annotation.Observed;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;

@AnalyzeClasses(packages = "io.github.proselyte.oaac")
class ArchUnitEntrypointTest {

    @ArchTest
    static final ArchRule mappedControllerMethodsMustBeObserved = methods()
        .that().arePublic()
        .and().areDeclaredInClassesThat().areAnnotatedWith(RestController.class)
        .and().areAnnotatedWith(GetMapping.class)
        .should().beAnnotatedWith(Observed.class);
}


package br.com.autodoc.api.Arquitetura;

import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

@AnalyzeClasses(packages = "br.com.autodoc.api")
class ArquiteturaTest {

    @ArchTest
    static final ArchRule nucleoNaoConheceOMundoExterno =
            noClasses().that().resideInAnyPackage("..application..")
                    .should().dependOnClassesThat()
                    .resideInAnyPackage("..adapters..", "org.springframework..", "jakarta.persistence..");
}

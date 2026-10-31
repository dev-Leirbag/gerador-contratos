package br.com.autodoc.api;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

@AnalyzeClasses(
        packages = "br.com.autodoc.api",
        importOptions = ImportOption.DoNotIncludeTests.class)
class ArquiteturaTest {

    @ArchTest
    static final ArchRule nucleoNaoConheceOMundoExterno =
            noClasses().that().resideInAnyPackage("..application..")
                    .should().dependOnClassesThat()
                    .resideInAnyPackage("..adapters..", "org.springframework..", "jakarta.persistence..");

    @ArchTest
    static final ArchRule entradaNaoConheceASaida =
            noClasses().that().resideInAPackage("..adapters.in..")
                    .should().dependOnClassesThat().resideInAPackage("..adapters.out..");

    @ArchTest
    static final ArchRule saidaNaoConheceAEntrada =
            noClasses().that().resideInAPackage("..adapters.out..")
                    .should().dependOnClassesThat().resideInAPackage("..adapters.in..");

}

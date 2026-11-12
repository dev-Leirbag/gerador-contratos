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
                    .resideInAnyPackage("..adapters.out..", "org.springframework..", "jakarta.persistence..");

    // O domínio e as ports de saída continuam 100% puros: quem conhece o DTO é só o service.
    @ArchTest
    static final ArchRule dominioEPortsNaoConhecemOsAdapters =
            noClasses().that().resideInAnyPackage("..application.domain..", "..application.ports..")
                    .should().dependOnClassesThat().resideInAPackage("..adapters..");

    @ArchTest
    static final ArchRule entradaNaoConheceASaida =
            noClasses().that().resideInAPackage("..adapters.in..")
                    .should().dependOnClassesThat().resideInAPackage("..adapters.out..");

    @ArchTest
    static final ArchRule saidaNaoConheceAEntrada =
            noClasses().that().resideInAPackage("..adapters.out..")
                    .should().dependOnClassesThat().resideInAPackage("..adapters.in..");

}

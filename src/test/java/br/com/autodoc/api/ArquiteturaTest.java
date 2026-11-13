package br.com.autodoc.api;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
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

    // 1. Ports são contratos: só interfaces.
    @ArchTest
    static final ArchRule portsSaoInterfaces =
            classes().that().resideInAPackage("..application.ports..")
                    .should().beInterfaces();

    // 1b. Os services de entrada (a interface que o controller usa) também são só interfaces.
    @ArchTest
    static final ArchRule servicesDeEntradaSaoInterfaces =
            classes().that().resideInAPackage("..adapters.in.service..")
                    .should().beInterfaces();

    // 2. Os adapters falam com o núcleo só pelas ports, nunca com a implementação (...ServiceImpl).
    //    O pacote infra.config (que registra os services como beans) pode, porque não fica em adapters.
    @ArchTest
    static final ArchRule adaptersSoUsamONucleoPelasPorts =
            noClasses().that().resideInAPackage("..adapters..")
                    .should().dependOnClassesThat().resideInAPackage("..application.service..");

    // 3. O domínio é o centro: não conhece as ports nem os services.
    @ArchTest
    static final ArchRule dominioEhOCentro =
            noClasses().that().resideInAPackage("..application.domain..")
                    .should().dependOnClassesThat()
                    .resideInAnyPackage("..application.ports..", "..application.service..");

    // 4. Os controllers só conhecem DTO: nenhum objeto de domínio aparece neles.
    //    Vale para o pacote dos controllers: os mappers de DTO (adapters.in.web.mapper) conhecem o domínio
    //    por definição, porque é deles a conversão DTO <-> domínio.
    @ArchTest
    static final ArchRule entradaNaoConheceOsObjetosDeDominio =
            noClasses().that().resideInAPackage("..adapters.in.controller..")
                    .should().dependOnClassesThat().haveSimpleName("Cliente")
                    .orShould().dependOnClassesThat().haveSimpleName("Contrato")
                    .orShould().dependOnClassesThat().haveSimpleName("Usuario")
                    .orShould().dependOnClassesThat().haveSimpleName("Tenant");

}

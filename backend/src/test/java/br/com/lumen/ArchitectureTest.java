package br.com.lumen;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noFields;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RestController;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/** Regras de arquitetura que antes eram só combinadas: agora quebram o build. */
@AnalyzeClasses(packages = "br.com.lumen", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    /** Regras de pontuação e revisão são Java puro: testáveis sem Spring e sem banco. */
    @ArchTest
    static final ArchRule regrasPurasNaoConhecemFramework = classes()
            .that().resideInAnyPackage("..gamification.domain..", "..review.domain..")
            .should().onlyDependOnClassesThat().resideInAnyPackage("java..", "br.com.lumen..domain..");

    /** Funcionalidades não formam ciclos (ex.: conteúdo ↔ quiz). */
    @ArchTest
    static final ArchRule semCiclosEntreFuncionalidades = slices().matching("br.com.lumen.(*)..").should().beFreeOfCycles();

    /** Controllers são a borda: ninguém chama um controller. */
    @ArchTest
    static final ArchRule ninguemDependeDeController = noClasses()
            .should().dependOnClassesThat().areAnnotatedWith(RestController.class);

    /** XP só entra pelo GamificationService.award (o livro-razão com chave única). */
    @ArchTest
    static final ArchRule xpSoPeloLivroRazao = noClasses()
            .that().resideOutsideOfPackages("..gamification..", "..quiz.service..")
            .should().callMethod(br.com.lumen.gamification.service.GamificationService.class, "award",
                    java.util.UUID.class, br.com.lumen.gamification.service.GamificationService.Source.class,
                    String.class, int.class);

    /** Injeção por construtor: dependência explícita e objeto testável sem Spring. */
    @ArchTest
    static final ArchRule semInjecaoEmCampo = noFields().should().beAnnotatedWith(Autowired.class);
}

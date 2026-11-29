package com.onepay.user.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;

/**
 * 架构守护规则：与 pay-order-service / pay-merchant-service ArchitectureTest 同口径。
 */
@AnalyzeClasses(packages = "com.onepay.user", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    @ArchTest
    static final ArchRule domainShouldNotDependOnOuterLayers = noClasses()
            .that().resideInAnyPackage("..domain..", "..service.domain..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "..controller..", "..persistence..", "..service..impl..")
            .because("领域层必须保持纯粹，不依赖接口层与持久化实现");

    @ArchTest
    static final ArchRule implShouldNotDependOnMapper = noClasses()
            .that().resideInAPackage("..service..impl..")
            .should().dependOnClassesThat().resideInAnyPackage("..persistence.mapper..")
            .because("实现层只经 repository 访问持久化，不得直接依赖 mapper");

    @ArchTest
    static final ArchRule controllerShouldNotDependOnPersistenceOrImpl = noClasses()
            .that().resideInAPackage("..controller..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "..persistence..", "..service..impl..")
            .because("接口层只依赖 service 接口，不得触及持久化与实现细节");

    /**
     * 第 4 条：service.impl 不得依赖 controller 层（守住"service 不 import controller"）。
     * <p>service 返回视图 DTO（顶层 {@code dto/} 包），dto 包白名单豁免。</p>
     */
    @ArchTest
    static final ArchRule implShouldNotDependOnControllerExceptDto = noClasses()
            .that().resideInAPackage("..service..impl..")
            .should(new ArchCondition<>("not depend on controller classes other than dto") {
                @Override
                public void check(JavaClass clazz, ConditionEvents events) {
                    clazz.getDirectDependenciesFromSelf().forEach(dep -> {
                        String target = dep.getTargetClass().getPackageName() + "."
                                + dep.getTargetClass().getSimpleName();
                        if (target.startsWith("com.onepay.user.controller.")
                                && !dep.getTargetClass().getPackageName().startsWith("com.onepay.user.dto")) {
                            events.add(SimpleConditionEvent.violated(dep,
                                    String.format("%s 依赖了 controller 层类 %s（%s）",
                                            clazz.getName(), target, dep.getDescription())));
                        }
                    });
                }
            })
            .because("service 不得 import controller 层（仅允许顶层 dto/ 包下的出参视图 DTO）");
}

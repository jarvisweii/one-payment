package com.onepay.order.architecture;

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
 * 架构守护规则（docs/STRUCTURE.md 第 10 步）。
 */
@AnalyzeClasses(packages = "com.onepay.order", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    @ArchTest
    static final ArchRule domainShouldNotDependOnOuterLayers = noClasses()
            .that().resideInAPackage("..service.domain..")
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
     * <p>MVC 口径下 service 返回 RespDTO 视图（现位于顶层 {@code dto/} 包），因此允许依赖
     * {@code ..dto..}，除此之外的 controller 包下任何类一律禁止。DTO 目前已不在 controller
     * 包下，白名单条件实际不会命中任何类，但保留条件式写法作为防御：将来若有人把 DTO 塞回
     * controller 下，规则仍然正确豁免 dto 包内的类。</p>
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
                        if (target.startsWith("com.onepay.order.controller.")
                                && !dep.getTargetClass().getPackageName().startsWith("com.onepay.order.dto")) {
                            events.add(SimpleConditionEvent.violated(dep,
                                    String.format("%s 依赖了 controller 层类 %s（%s）",
                                            clazz.getName(), target, dep.getDescription())));
                        }
                    });
                }
            })
            .because("service 入参领域化后，service 不得 import controller 层（仅允许顶层 dto/ 包下的出参视图 DTO）");

    // ---- 第 5 条：跨域互斥规则已随代付/退款域移除（2026-10-23） ----
    // 代付（Payout*）与退款（Refund*）代码整体删除后，仅剩订单域，"域间互不依赖"规则
    // 失去约束对象；待代付/退款重新设计并落地时，按域前缀重新补回互斥规则。
}

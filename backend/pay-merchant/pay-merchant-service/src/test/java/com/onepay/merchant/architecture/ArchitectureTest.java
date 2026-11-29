package com.onepay.merchant.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * 架构守护规则（四层依赖，backend/AGENTS.md §4.7）：
 * adapter → app → domain，infrastructure 只依赖 domain（依赖倒置，实现 repository/gateway 接口）。
 * <p>{@code adapter/dto} 为跨层共享契约包：app 依赖它不算跨层违规，
 * 本规则只禁止 app 依赖 adapter 的逻辑子包（controller/converter/rpc/mq/job）。</p>
 */
@AnalyzeClasses(packages = "com.onepay.merchant", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    @ArchTest
    static final ArchRule domainShouldNotDependOnOuterLayers = noClasses()
            .that().resideInAPackage("..domain..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "..adapter..", "..app..", "..infrastructure..")
            .because("领域层必须保持纯粹：不依赖接入层、应用层与基础设施实现");

    @ArchTest
    static final ArchRule appShouldNotDependOnAdapterLogicOrInfrastructure = noClasses()
            .that().resideInAPackage("..app..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "..adapter.controller..", "..adapter.converter..",
                    "..adapter.rpc..", "..adapter.mq..", "..adapter.job..",
                    "..infrastructure..")
            .because("应用层只依赖领域层与契约 DTO，不得触及 adapter 逻辑层与 infrastructure");

    @ArchTest
    static final ArchRule adapterShouldNotDependOnInfrastructure = noClasses()
            .that().resideInAPackage("..adapter..")
            .should().dependOnClassesThat().resideInAPackage("..infrastructure..")
            .because("接入层只经 app/domain 触达业务与数据，不得直接依赖基础设施实现");

    @ArchTest
    static final ArchRule infrastructureShouldNotDependOnUpperLayers = noClasses()
            .that().resideInAPackage("..infrastructure..")
            .should().dependOnClassesThat().resideInAnyPackage("..adapter..", "..app..")
            .because("基础设施层只实现领域层接口（依赖倒置），不得反向依赖 adapter/app");
}

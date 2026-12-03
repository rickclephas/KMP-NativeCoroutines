package com.rickclephas.kmp.nativecoroutines.compiler.runners

import com.rickclephas.kmp.nativecoroutines.compiler.services.KmpNativeCoroutinesCompilerPluginConfigurator
import com.rickclephas.kmp.nativecoroutines.compiler.services.KmpNativeCoroutinesNativeRuntimeClasspathProvider
import org.jetbrains.kotlin.config.CompilerConfiguration
import org.jetbrains.kotlin.konan.config.konanLibraries
import org.jetbrains.kotlin.platform.konan.NativePlatforms
import org.jetbrains.kotlin.test.Constructor
import org.jetbrains.kotlin.test.builders.TestConfigurationBuilder
import org.jetbrains.kotlin.test.directives.ConfigurationDirectives.WITH_STDLIB
import org.jetbrains.kotlin.test.directives.NativeEnvironmentConfigurationDirectives.WITH_PLATFORM_LIBS
import org.jetbrains.kotlin.test.initIdeaConfiguration
import org.jetbrains.kotlin.test.model.*
import org.jetbrains.kotlin.test.runners.AbstractKotlinCompilerTest
import org.jetbrains.kotlin.test.services.TestServices
import org.jetbrains.kotlin.test.services.configuration.CommonEnvironmentConfigurator
import org.jetbrains.kotlin.test.services.configuration.NativeEnvironmentConfigurator
import org.junit.jupiter.api.BeforeAll

abstract class AbstractBaseDiagnosticsTest<R : ResultingArtifact.FrontendOutput<R>>: AbstractKotlinCompilerTest() {

    companion object {
        @BeforeAll
        @JvmStatic
        fun setUp() {
            initIdeaConfiguration()
        }
    }

    abstract val targetFrontend: FrontendKind<R>
    abstract val frontend: Constructor<FrontendFacade<R>>
    abstract fun TestConfigurationBuilder.handlersSetup()

    override fun configure(builder: TestConfigurationBuilder) = with(builder) {
        globalDefaults {
            frontend = targetFrontend
            targetPlatform = NativePlatforms.unspecifiedNativePlatform
            dependencyKind = DependencyKind.Source
        }
        defaultDirectives {
            +WITH_STDLIB
            +WITH_PLATFORM_LIBS
        }
        enableMetaInfoHandler()
        useConfigurators(::CommonEnvironmentConfigurator, ::BaseNativeEnvironmentConfigurator)
        facadeStep(frontend)
        handlersSetup()
        useConfigurators(::KmpNativeCoroutinesCompilerPluginConfigurator)
        useCustomRuntimeClasspathProviders(::KmpNativeCoroutinesNativeRuntimeClasspathProvider)
    }
}

// Using NativeFirstStageEnvironmentConfigurator causes issues with the incompatible.kt tests
private class BaseNativeEnvironmentConfigurator(
    testServices: TestServices
): NativeEnvironmentConfigurator(testServices, null) {

    private val provider = KmpNativeCoroutinesNativeRuntimeClasspathProvider(testServices)

    override fun configureCompilerConfiguration(configuration: CompilerConfiguration, module: TestModule) {
        super.configureCompilerConfiguration(configuration, module)
        // TODO: Remove workaround for KT-91845 and use FirCliNativeFacade instead
        configuration.konanLibraries = provider.runtimeClassPaths(module).map { it.absolutePath }
    }
}

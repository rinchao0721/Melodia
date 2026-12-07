import org.gradle.api.tasks.testing.Test
import org.gradle.testretry.TestRetryTaskExtension

// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.compose.multiplatform) apply false
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.android.kotlin.multiplatform.library) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.android.test) apply false
    alias(libs.plugins.baselineprofile) apply false
    alias(libs.plugins.gradle.test.retry) apply false
}

// 仅在 CI 环境中为单测任务开启失败重试，缓解慢速 runner 下的偶发时序抖动
if (System.getenv("CI") == "true") {
    subprojects {
        pluginManager.apply("org.gradle.test-retry")
        tasks.withType<Test>().configureEach {
            extensions.configure(TestRetryTaskExtension::class.java) {
                maxRetries.set(2)
                maxFailures.set(10)
                failOnPassedAfterRetry.set(false)
            }
        }
    }
}
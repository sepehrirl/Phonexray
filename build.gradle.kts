import com.github.jk1.license.render.InventoryHtmlReportRenderer
import com.github.jk1.license.render.JsonReportRenderer
import com.github.jk1.license.render.ReportRenderer
import org.cyclonedx.gradle.CyclonedxDirectTask

plugins {
    id("com.github.jk1.dependency-license-report") version "3.1.6" apply false
    id("org.cyclonedx.bom") version "3.6.1"
    id("com.android.application") version "8.9.2" apply false
    id("org.jetbrains.kotlin.android") version "2.0.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21" apply false
    id("com.google.devtools.ksp") version "2.0.21-1.0.28" apply false
}

// Include Gradle build/plugin dependencies in the root project's direct SBOM.
tasks.named<CyclonedxDirectTask>("cyclonedxDirectBom") {
    includeBuildEnvironment = true
    failOnUnresolvedDependencies = true
}

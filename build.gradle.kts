plugins {
    id("com.github.jk1.dependency-license-report") version "3.1.6"
    id("com.android.application") version "8.9.2" apply false
    id("org.jetbrains.kotlin.android") version "2.0.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21" apply false
    id("com.google.devtools.ksp") version "2.0.21-1.0.28" apply false
}

import com.github.jk1.license.render.InventoryHtmlReportRenderer
import com.github.jk1.license.render.JsonReportRenderer
import com.github.jk1.license.render.ReportRenderer

licenseReport {
    projects = arrayOf(project(":app"))
    buildScriptProjects = arrayOf(rootProject, project(":app"))
    configurations = arrayOf("releaseRuntimeClasspath")
    unionParentPomLicenses = true
    outputDir = layout.buildDirectory.dir("reports/dependency-license").get().asFile.absolutePath
    renderers = arrayOf<ReportRenderer>(
        JsonReportRenderer("android-dependencies.json", true),
        InventoryHtmlReportRenderer("index.html", "PhoneXray Android dependencies")
    )
}

import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
    id("com.google.dagger.hilt.android")
}

// إعدادات التوقيع تُقرأ من local.properties أو متغيرات البيئة، ولا تُكتب في الشيفرة
val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
fun secret(name: String): String? = localProps.getProperty(name) ?: System.getenv(name)

android {
    namespace = "com.zapks.saltuk"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.zapks.saltuk"
        minSdk = 26
        targetSdk = 35
        versionCode = 27
        versionName = "1.9.3"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        val storePath = secret("SALTUK_KEYSTORE")
        if (storePath != null) {
            create("release") {
                storeFile = file(storePath)
                storePassword = secret("SALTUK_STORE_PASSWORD")
                keyAlias = secret("SALTUK_KEY_ALIAS") ?: "saltuk"
                keyPassword = secret("SALTUK_KEY_PASSWORD") ?: secret("SALTUK_STORE_PASSWORD")
            }
        }
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }

    buildTypes {
        release {
            // التصغير معطّل: R8 يحتاج ثلاث إلى أربع دقائق متواصلة، وسقف الأمر الواحد هنا دقيقتان.
            // السبب وقت البناء لا عيب في الشيفرة، ويُعاد تفعيله على آلة بلا سقف.
            isMinifyEnabled = false
            isShrinkResources = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfigs.findByName("release")?.let { signingConfig = it }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true; buildConfig = true }
    androidResources { noCompress += listOf("db", "bin") }
    lint { checkReleaseBuilds = false }
    packaging { resources.excludes += "/META-INF/{AL2.0,LGPL2.1}" }
}

// فحص محتوى الأسئلة: لا يدخل سؤال بلا مصدر ولا سؤال بعلامة «عينة» إلى أي نسخة.
// يفشل البناء بصوت عالٍ بدل أن يصل محتوى غير موثّق إلى المستخدم.
val checkQaContent by tasks.registering {
    val qaFile = layout.projectDirectory.file("src/main/assets/qa/questions.json")
    inputs.file(qaFile)
    doLast {
        val f = qaFile.asFile
        if (!f.exists()) throw GradleException("questions.json is missing from assets/qa")
        @Suppress("UNCHECKED_CAST")
        val rows = groovy.json.JsonSlurper().parseText(f.readText(Charsets.UTF_8)) as List<Map<String, Any?>>
        val bad = rows.filter { r ->
            val title = (r["source_title"] as? String).orEmpty().trim()
            val ref = (r["source_reference"] as? String).orEmpty().trim()
            val placeholder = r["placeholder"] == true || (r["review_status"] as? String) == "sample"
            placeholder || (title.isEmpty() && ref.isEmpty())
        }
        if (bad.isNotEmpty()) {
            bad.take(10).forEach { logger.error("qa check: ${it["id"]} has no source or is marked as a sample") }
            throw GradleException("qa check failed: ${bad.size} of ${rows.size} questions have no source or are samples")
        }
        logger.lifecycle("qa check passed: ${rows.size} questions, all with a source, none marked as samples")
    }
}

// فحص اسم العلامة: الاسم المعتمد «صلاتك» عربياً و«SALATUK» إنجليزياً.
// أي ظهور لـ«SALTUK» في نص يراه المستخدم يفشل البناء.
val checkBrandName by tasks.registering {
    val res = layout.projectDirectory.dir("src/main/res")
    val assets = layout.projectDirectory.dir("src/main/assets")
    val sources = layout.projectDirectory.dir("src/main/java")
    inputs.dir(res)
    inputs.dir(assets)
    inputs.dir(sources)
    doLast {
        val offenders = mutableListOf<String>()
        val bad = Regex("SALTUK")
        fun scan(file: java.io.File) {
            if (!file.isFile) return
            val name = file.name.lowercase()
            if (!(name.endsWith(".xml") || name.endsWith(".json") || name.endsWith(".kt"))) return
            file.forEachLine { line ->
                if (bad.containsMatchIn(line)) offenders.add("${file.relativeTo(layout.projectDirectory.asFile)}: ${line.trim().take(120)}")
            }
        }
        res.asFile.walkTopDown().forEach(::scan)
        assets.asFile.walkTopDown().forEach(::scan)
        sources.asFile.walkTopDown().forEach(::scan)
        if (offenders.isNotEmpty()) {
            offenders.take(10).forEach { logger.error("brand check: $it") }
            throw GradleException("brand check failed: ${offenders.size} place(s) still say SALTUK instead of SALATUK")
        }
        logger.lifecycle("brand check passed: no SALTUK in resources, assets or sources")
    }
}

tasks.matching { it.name == "preBuild" }.configureEach { dependsOn(checkQaContent, checkBrandName) }

dependencies {

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.navigation:navigation-compose:2.8.5")

    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    implementation("com.google.dagger:hilt-android:2.52")
    ksp("com.google.dagger:hilt-android-compiler:2.52")
    implementation("androidx.hilt:hilt-navigation-compose:1.2.0")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    // مكتبة مواقيت الصلاة مفتوحة المصدر
    implementation("com.batoulapps.adhan:adhan:1.2.1")

    // فك ضغط xz لقاعدة المدن (مكتبة Java خالصة)
    implementation("org.tukaani:xz:1.10")
    implementation("androidx.work:work-runtime-ktx:2.9.1")
    implementation("androidx.glance:glance-appwidget:1.1.1")
    // خريطة OpenStreetMap مفتوحة المصدر، بلا مفاتيح ولا خدمات Google

    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.13")
    androidTestImplementation(platform("androidx.compose:compose-bom:2024.12.01"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    testImplementation("org.json:json:20240303")
    testImplementation("org.xerial:sqlite-jdbc:3.46.1.3")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
}

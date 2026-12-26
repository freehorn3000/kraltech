# Build failure 2026-12-26T05:33:32Z
```
--- matches ---
FAILURE: Build failed with an exception.
* What went wrong:
--- last 200 lines ---
Reusing configuration cache.
> Task :shared:androidPreBuild UP-TO-DATE
> Task :app:preBuild UP-TO-DATE
> Task :app:preReleaseBuild UP-TO-DATE
> Task :shared:preAndroidMainBuild UP-TO-DATE
> Task :shared:convertXmlValueResourcesForAndroidMain NO-SOURCE
> Task :shared:kmpPartiallyResolvedDependenciesChecker
> Task :shared:checkKotlinGradlePluginConfigurationErrors SKIPPED
> Task :shared:copyNonXmlValueResourcesForAndroidMain NO-SOURCE
> Task :shared:prepareComposeResourcesTaskForAndroidMain NO-SOURCE
> Task :shared:generateResourceAccessorsForAndroidMain NO-SOURCE
> Task :shared:convertXmlValueResourcesForJvmMain NO-SOURCE
> Task :shared:copyNonXmlValueResourcesForJvmMain NO-SOURCE
> Task :shared:prepareComposeResourcesTaskForJvmMain NO-SOURCE
> Task :shared:generateResourceAccessorsForJvmMain NO-SOURCE
> Task :shared:convertXmlValueResourcesForCommonMain UP-TO-DATE
> Task :shared:generateComposeResClass UP-TO-DATE
> Task :shared:generateExpectResourceCollectorsForCommonMain UP-TO-DATE
> Task :app:mergeReleaseJniLibFolders UP-TO-DATE
> Task :app:generateReleaseBuildConfig UP-TO-DATE
> Task :shared:mergeAndroidMainJniLibFolders UP-TO-DATE
> Task :shared:mergeAndroidMainNativeLibs NO-SOURCE
> Task :app:generateReleaseResources UP-TO-DATE
> Task :shared:copyAndroidMainJniLibsProjectOnly UP-TO-DATE
> Task :app:packageReleaseResources UP-TO-DATE
> Task :shared:generateAndroidMainEmptyResourceFiles UP-TO-DATE
> Task :app:checkReleaseDuplicateClasses UP-TO-DATE
> Task :app:javaPreCompileRelease UP-TO-DATE
> Task :shared:prepareAndroidMainArtProfile UP-TO-DATE
> Task :shared:copyNonXmlValueResourcesForCommonMain UP-TO-DATE
> Task :shared:prepareComposeResourcesTaskForCommonMain UP-TO-DATE
> Task :shared:generateResourceAccessorsForCommonMain UP-TO-DATE
> Task :shared:generateActualResourceCollectorsForAndroidMain UP-TO-DATE
> Task :app:processReleaseNavigationResources UP-TO-DATE
> Task :app:parseReleaseLocalResources UP-TO-DATE
> Task :app:mergeReleaseNativeLibs UP-TO-DATE
> Task :app:stripReleaseDebugSymbols UP-TO-DATE
> Task :app:generateReleaseRFile UP-TO-DATE
> Task :app:extractReleaseNativeSymbolTables UP-TO-DATE
> Task :shared:writeAndroidMainAarMetadata UP-TO-DATE
> Task :app:mergeReleaseArtProfile UP-TO-DATE
> Task :app:mergeReleaseNativeDebugMetadata NO-SOURCE
> Task :app:mapReleaseSourceSetPaths UP-TO-DATE
> Task :app:compileReleaseNavigationResources UP-TO-DATE
> Task :app:createReleaseCompatibleScreenManifests UP-TO-DATE
> Task :app:extractDeepLinksRelease UP-TO-DATE
> Task :shared:processAndroidMainManifest UP-TO-DATE
> Task :app:mergeReleaseResources UP-TO-DATE
> Task :app:extractProguardFiles UP-TO-DATE
> Task :app:checkReleaseAarMetadata UP-TO-DATE
> Task :app:generateReleaseAssets UP-TO-DATE
> Task :app:mergeReleaseStartupProfile UP-TO-DATE
> Task :shared:copyComposeResForAndroid UP-TO-DATE
> Task :app:extractReleaseVersionControlInfo UP-TO-DATE
> Task :shared:prepareLintJarForPublish UP-TO-DATE
> Task :app:processReleaseMainManifest UP-TO-DATE
> Task :app:processReleaseManifest UP-TO-DATE
> Task :app:processReleaseManifestForPackage UP-TO-DATE
> Task :shared:checkAndroidMainAarMetadata UP-TO-DATE
> Task :app:mergeReleaseAssets UP-TO-DATE
> Task :app:compressReleaseAssets UP-TO-DATE
> Task :shared:extractAndroidMainAnnotations UP-TO-DATE
> Task :app:validateSigningRelease UP-TO-DATE
> Task :app:collectReleaseDependencies UP-TO-DATE
> Task :app:writeReleaseAppMetadata UP-TO-DATE
> Task :app:writeReleaseSigningConfigVersions UP-TO-DATE
> Task :app:sdkReleaseDependencyData UP-TO-DATE
> Task :app:processReleaseResources UP-TO-DATE

> Task :shared:compileAndroidMain FAILED
Problem found: Kotlin compiler: UNRESOLVED_REFERENCE (id: kotlin:compiler:error:UNRESOLVED_REFERENCE)
  Kotlin compiler error
    Unresolved reference 'ic_notifications'.
    Location: /home/runner/work/kraltech/kraltech/shared/src/commonMain/kotlin/dev/cluvex/zedsecure/ui/bento/BentoHome.kt line 213

[Incubating] Problems report is available at: file:///home/runner/work/kraltech/kraltech/build/reports/problems/problems-report.html

FAILURE: Build failed with an exception.

* What went wrong:
Execution failed for task ':shared:compileAndroidMain' (registered by plugin 'com.android.internal.kotlin.multiplatform.library').
> A failure occurred while executing org.jetbrains.kotlin.compilerRunner.btapi.BuildToolsApiCompilationWork
   > Kotlin compiler: UNRESOLVED_REFERENCE
       Kotlin compiler error
         Unresolved reference 'ic_notifications'.
         Location: /home/runner/work/kraltech/kraltech/shared/src/commonMain/kotlin/dev/cluvex/zedsecure/ui/bento/BentoHome.kt line 213

* Try:
> Run with --stacktrace option to get the stack trace.
> Run with --info or --debug option to get more log output.
> Run with --scan to get full insights from a Build Scan (powered by Develocity).
> Get more help at https://help.gradle.org.

BUILD FAILED in 23s
52 actionable tasks: 2 executed, 50 up-to-date
Configuration cache entry reused.
```

@echo off
setlocal EnableExtensions EnableDelayedExpansion

rem ============================================================
rem Lineage regression runner FIX5
rem Put this file beside the root pom.xml.
rem
rem Usage:
rem   run-lineage-tests.bat quick
rem   run-lineage-tests.bat feature
rem   run-lineage-tests.bat integration <projectA_id> <projectB_id>
rem   run-lineage-tests.bat full <projectA_id> <projectB_id>
rem ============================================================

set "ROOT=%~dp0"
if "%ROOT:~-1%"=="\" set "ROOT=%ROOT:~0,-1%"
set "MODE=%~1"
set "PROJECT_A_ID=%~2"
set "PROJECT_B_ID=%~3"
set "DEMO_ROOT=%ROOT%\lineage-test-demo"
set "REPORT_DIR=%ROOT%\target\lineage-test-report"
set "RC=2"

if not defined MODE goto USAGE
if /I not "%MODE%"=="quick" if /I not "%MODE%"=="feature" if /I not "%MODE%"=="integration" if /I not "%MODE%"=="full" goto USAGE

if not exist "%ROOT%\pom.xml" (
  echo [ERROR] Root pom.xml not found: %ROOT%\pom.xml
  exit /b 2
)
if not exist "%ROOT%\java-all-call-graph\pom.xml" (
  echo [ERROR] JACG module missing.
  exit /b 2
)
if not exist "%ROOT%\java-all-call-graph-server\pom.xml" (
  echo [ERROR] Server module missing.
  exit /b 2
)
where mvn >nul 2>&1
if errorlevel 1 (
  echo [ERROR] Maven is not available in PATH.
  exit /b 2
)
where powershell >nul 2>&1
if errorlevel 1 (
  echo [ERROR] PowerShell is required.
  exit /b 2
)

if not exist "%REPORT_DIR%" mkdir "%REPORT_DIR%"
cd /d "%ROOT%" || exit /b 2
for /f %%i in ('powershell -NoProfile -Command "Get-Date -Format yyyyMMdd-HHmmss"') do set "STAMP=%%i"
set "LOG=%REPORT_DIR%\%MODE%-%STAMP%.log"
set "SUMMARY=%REPORT_DIR%\%MODE%-%STAMP%-summary.txt"

echo [INFO] Mode: %MODE%
echo [INFO] Root: %ROOT%
echo [INFO] Log : %LOG%
call mvn -version >"%LOG%" 2>&1
if errorlevel 1 (
  set "RC=!ERRORLEVEL!"
  goto FAIL
)

if /I "%MODE%"=="quick" goto RUN_QUICK
if /I "%MODE%"=="feature" goto BUILD_DEMO
if /I "%MODE%"=="integration" goto VALIDATE_PROJECTS
if /I "%MODE%"=="full" goto VALIDATE_PROJECTS

:RUN_QUICK
echo [RUN] JACG 4.1.2 + Server compile
call :MVN -pl java-all-call-graph-server -am -DskipTests compile
if errorlevel 1 goto FAIL

echo [RUN] Unit and component tests (no external project config required)
rem ResourceRuleIntegrationAcceptanceTest is intentionally excluded here:
rem it requires projectA, projectB and the demo JAR; run it in integration/full.
call :MVN -pl java-all-call-graph-server -am -Dsurefire.failIfNoSpecifiedTests=false -Dtest=JvmCacheDetectorAcceptanceTest,ResourceFoundationAcceptanceTest,ResourceRuleConfigAcceptanceTest,ResourceProjectConfigIsolationTest,ResourceRuleOverloadMatchingTest,ResourceRuleConfigFailureIsolationTest,ResourceEvidenceOutputContractTest,ResourceDetectorIsolationTest test
if errorlevel 1 goto FAIL
goto PASS

:BUILD_DEMO
call :BUILD_DEMO_JAR
if errorlevel 1 goto FAIL
if /I "%MODE%"=="feature" goto RUN_FEATURE
goto RUN_INTEGRATION

:RUN_FEATURE
echo [RUN] Demo-based direct-call and resource tests
call :MVN -pl java-all-call-graph-server -am -Dlineage.jdbc.demoJar="%DEMO_JAR%" -Dlineage.overload.demoRoot="%DEMO_ROOT%" -Dsurefire.failIfNoSpecifiedTests=false -Dtest=JvmCacheDetectorAcceptanceTest,ResourceDirectCallIntegrationTest,ResourceRuleOverloadMatchingTest,ResourceEvidenceOutputContractTest,ResourceDetectorIsolationTest test
if errorlevel 1 goto FAIL
goto PASS

:VALIDATE_PROJECTS
if not defined PROJECT_A_ID (
  echo [ERROR] %MODE% requires two project_conf IDs.
  goto USAGE
)
if not defined PROJECT_B_ID (
  echo [ERROR] %MODE% requires two project_conf IDs.
  goto USAGE
)
echo(%PROJECT_A_ID%| findstr /R /X "[0-9][0-9]*" >nul
if errorlevel 1 (
  echo [ERROR] Invalid project A ID: %PROJECT_A_ID%
  goto FAIL
)
echo(%PROJECT_B_ID%| findstr /R /X "[0-9][0-9]*" >nul
if errorlevel 1 (
  echo [ERROR] Invalid project B ID: %PROJECT_B_ID%
  goto FAIL
)
if "%PROJECT_A_ID%"=="%PROJECT_B_ID%" (
  echo [ERROR] project A and B must be different to verify isolation.
  goto FAIL
)

set "PROJECT_A=%ROOT%\project_conf\%PROJECT_A_ID%"
set "PROJECT_B=%ROOT%\project_conf\%PROJECT_B_ID%"
for %%P in ("%PROJECT_A%" "%PROJECT_B%") do (
  if not exist "%%~P\lineage-resource-rules.json" (
    echo [ERROR] Missing lineage-resource-rules.json under %%~P
    goto FAIL
  )
  if not exist "%%~P\templates\default_template_4ee\" (
    echo [ERROR] Missing up template under %%~P
    goto FAIL
  )
  if not exist "%%~P\templates\default_template_4er\" (
    echo [ERROR] Missing down template under %%~P
    goto FAIL
  )
)
goto BUILD_DEMO

:BUILD_DEMO_JAR
if not exist "%DEMO_ROOT%\pom.xml" (
  echo [ERROR] Demo POM not found: %DEMO_ROOT%\pom.xml
  exit /b 2
)
echo [RUN] Build lineage-test-demo
pushd "%DEMO_ROOT%" || exit /b 2
call mvn -B clean package -DskipTests >>"%LOG%" 2>&1
set "BUILD_RC=!ERRORLEVEL!"
popd
if not "!BUILD_RC!"=="0" (
  set "RC=!BUILD_RC!"
  echo [ERROR] Demo build failed. See %LOG%
  exit /b !BUILD_RC!
)
for /f "usebackq delims=" %%J in (`powershell -NoProfile -Command "$p=[xml](Get-Content -Raw -LiteralPath '%DEMO_ROOT%\pom.xml'); $ns=New-Object System.Xml.XmlNamespaceManager($p.NameTable); $ns.AddNamespace('m','http://maven.apache.org/POM/4.0.0'); $a=$p.SelectSingleNode('/m:project/m:artifactId',$ns).InnerText; $v=$p.SelectSingleNode('/m:project/m:version',$ns).InnerText; $f=Join-Path '%DEMO_ROOT%\target' ($a+'-'+$v+'.jar'); if(Test-Path -LiteralPath $f){$f}"`) do set "DEMO_JAR=%%J"
if not defined DEMO_JAR (
  echo [ERROR] Demo JAR not found after package.
  exit /b 2
)
echo [INFO] Demo JAR: %DEMO_JAR%
exit /b 0

:RUN_INTEGRATION
echo [RUN] Two-project TDMQ/CRS integration acceptance
call :MVN -pl java-all-call-graph-server -am -Dsurefire.failIfNoSpecifiedTests=false -Dlineage.rules.projectA="%PROJECT_A%" -Dlineage.rules.projectB="%PROJECT_B%" -Dlineage.jdbc.demoJar="%DEMO_JAR%" -Dlineage.overload.demoRoot="%DEMO_ROOT%" -Dlineage.upDir="%PROJECT_A%\templates\default_template_4ee" -Dlineage.downDir="%PROJECT_A%\templates\default_template_4er" -Dtest=ResourceRuleIntegrationAcceptanceTest,ResourceProjectConfigIsolationTest,ServiceResourcesIntegrationAcceptanceTest,FeignIntegrationAcceptanceTest test
if errorlevel 1 goto FAIL

if /I "%MODE%"=="integration" goto PASS
goto RUN_FULL

:RUN_FULL
echo [RUN] Full V0.7.3 regression suite
call :MVN -pl java-all-call-graph-server -am -Dlineage.rules.projectA="%PROJECT_A%" -Dlineage.rules.projectB="%PROJECT_B%" -Dlineage.jdbc.demoJar="%DEMO_JAR%" -Dlineage.overload.demoRoot="%DEMO_ROOT%" -Dlineage.upDir="%PROJECT_A%\templates\default_template_4ee" -Dlineage.downDir="%PROJECT_A%\templates\default_template_4er" -Dlineage.feign.jacgDir="%PROJECT_A%\templates\default_template_4ee" -Dlineage.change.jacgDir="%PROJECT_A%\templates\default_template_4ee" -Dsurefire.failIfNoSpecifiedTests=false -Dtest=DeclaredMemberTypeResolverTest,ServiceResourcesLocatorAcceptanceTest,StaticPropertyResolverAcceptanceTest,ResourceFoundationAcceptanceTest,WildcardMethodResolverTest,FeignAcceptanceTest,FeignIntegrationAcceptanceTest,EnterpriseFeignAcceptanceTest,OverloadAcceptanceTest,MixedLineageAcceptanceTest,MixedChangeAcceptanceTest,ServiceResourcesIntegrationAcceptanceTest,JvmCacheDetectorAcceptanceTest,ResourceDirectCallIntegrationTest,ResourceRuleConfigAcceptanceTest,ResourceProjectConfigIsolationTest,ResourceRuleIntegrationAcceptanceTest,ResourceRuleOverloadMatchingTest,ResourceRuleConfigFailureIsolationTest,ResourceEvidenceOutputContractTest,ResourceDetectorIsolationTest test
if errorlevel 1 goto FAIL
goto PASS

:MVN
echo mvn -B %*>>"%LOG%"
call mvn -B %* >>"%LOG%" 2>&1
set "STEP_RC=!ERRORLEVEL!"
if not "!STEP_RC!"=="0" (
  set "RC=!STEP_RC!"
  echo [ERROR] Maven failed with exit code !STEP_RC!. See %LOG%
  exit /b !STEP_RC!
)
exit /b 0

:PASS
(
  echo PASSED: %MODE%
  echo Exit code: 0
  if defined PROJECT_A_ID echo Project A: %PROJECT_A_ID%
  if defined PROJECT_B_ID echo Project B: %PROJECT_B_ID%
  echo Log: %LOG%
  echo Surefire reports: %ROOT%\java-all-call-graph-server\build\surefire-reports
)>"%SUMMARY%"
echo [PASS] %MODE%
echo Log: %LOG%
echo Summary: %SUMMARY%
exit /b 0

:FAIL
(
  echo FAILED: %MODE%
  echo Exit code: %RC%
  echo Project A: %PROJECT_A_ID%
  echo Project B: %PROJECT_B_ID%
  echo Log: %LOG%
)>"%SUMMARY%"
echo [FAILED] %MODE% exit=%RC%
echo See log: %LOG%
echo Summary: %SUMMARY%
exit /b %RC%

:USAGE
echo Usage:
echo   run-lineage-tests.bat quick
echo   run-lineage-tests.bat feature
echo   run-lineage-tests.bat integration ^<projectA_id^> ^<projectB_id^>
echo   run-lineage-tests.bat full ^<projectA_id^> ^<projectB_id^>
exit /b 2

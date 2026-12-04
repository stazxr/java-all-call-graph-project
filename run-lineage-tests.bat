@echo off
setlocal EnableExtensions

rem ============================================================
rem Lineage regression runner FIX3
rem Usage:
rem   run-lineage-tests.bat quick
rem   run-lineage-tests.bat feature
rem   run-lineage-tests.bat integration <project_conf_id>
rem   run-lineage-tests.bat full <project_conf_id>
rem ============================================================

set "ROOT=%~dp0"
if "%ROOT:~-1%"=="\" set "ROOT=%ROOT:~0,-1%"
set "MODE=%~1"
set "INPUT_PROJECT_ID=%~2"
set "PROJECT_ID="
set "PROJECT_DIR="
set "UP_DIR="
set "DOWN_DIR="
set "DEMO_JAR="
set "DEMO_ROOT="
set "REPORT_DIR=%ROOT%\target\lineage-test-report"

if not defined MODE (
  echo [ERROR] Usage: run-lineage-tests.bat [quick^|feature^|integration^|full] [project_conf_id]
  exit /b 2
)

if /I not "%MODE%"=="quick" if /I not "%MODE%"=="feature" if /I not "%MODE%"=="integration" if /I not "%MODE%"=="full" (
  echo [ERROR] Unknown mode: %MODE%
  exit /b 2
)

if not exist "%ROOT%\pom.xml" (
  echo [ERROR] Root pom.xml not found: %ROOT%\pom.xml
  exit /b 2
)
if not exist "%ROOT%\java-all-call-graph-server\pom.xml" (
  echo [ERROR] Maven module not found: %ROOT%\java-all-call-graph-server\pom.xml
  exit /b 2
)

if not exist "%REPORT_DIR%" mkdir "%REPORT_DIR%"
if not exist "%REPORT_DIR%\" exit /b 2
cd /d "%ROOT%" || exit /b 2
set "RC=2"
for /f %%i in ('powershell -NoProfile -Command "Get-Date -Format yyyyMMdd-HHmmss"') do set "STAMP=%%i"
set "LOG=%REPORT_DIR%\%MODE%-%STAMP%.log"
set "SUMMARY=%REPORT_DIR%\%MODE%-%STAMP%-summary.txt"

echo ============================================================
echo Lineage regression runner FIX3 - mode: %MODE%
echo Root: %ROOT%
echo Input project ID: %INPUT_PROJECT_ID%
echo Log : %LOG%
echo ============================================================

if /I "%MODE%"=="quick" goto RUN_QUICK
if /I "%MODE%"=="feature" goto RUN_FEATURE
if /I "%MODE%"=="integration" goto RESOLVE_PROJECT
if /I "%MODE%"=="full" goto RESOLVE_PROJECT

:RUN_QUICK
echo [RUN] Compile
echo mvn -B -pl java-all-call-graph-server -DskipTests compile>>"%LOG%"
call mvn -B -pl java-all-call-graph-server -DskipTests compile >>"%LOG%" 2>&1
set "RC=%ERRORLEVEL%"
if not "%RC%"=="0" goto FAIL
echo [RESULT] Compile exit=0
echo [RUN] Quick unit tests
echo mvn -B -pl java-all-call-graph-server -Dtest=JvmCacheDetectorAcceptanceTest,ResourceFoundationAcceptanceTest test>>"%LOG%"
call mvn -B -pl java-all-call-graph-server -Dtest=JvmCacheDetectorAcceptanceTest,ResourceFoundationAcceptanceTest test >>"%LOG%" 2>&1
set "RC=%ERRORLEVEL%"
if not "%RC%"=="0" goto FAIL
echo [RESULT] Quick unit tests exit=0
goto PASS

:RUN_FEATURE
echo [RUN] JVM Cache and direct resource call tests
echo mvn -B -pl java-all-call-graph-server -Dtest=JvmCacheDetectorAcceptanceTest,ResourceDirectCallIntegrationTest test>>"%LOG%"
call mvn -B -pl java-all-call-graph-server -Dtest=JvmCacheDetectorAcceptanceTest,ResourceDirectCallIntegrationTest test >>"%LOG%" 2>&1
set "RC=%ERRORLEVEL%"
if not "%RC%"=="0" goto FAIL
echo [RESULT] JVM Cache and direct resource call tests exit=0
goto PASS

:RESOLVE_PROJECT
if not defined INPUT_PROJECT_ID (
  echo [ERROR] integration/full requires an explicit project_conf ID.
  echo [INFO] Usage: run-lineage-tests.bat %MODE% ^<project_conf_id^>
  goto FAIL
)

rem Strict ID validation: only digits, and exact directory must exist.
echo(%INPUT_PROJECT_ID%| findstr /R /X "[0-9][0-9]*" >nul
if errorlevel 1 (
  echo [ERROR] Invalid project_conf ID. Expected digits only: %INPUT_PROJECT_ID%
  goto FAIL
)

set "PROJECT_ID=%INPUT_PROJECT_ID%"
set "PROJECT_DIR=%ROOT%\project_conf\%PROJECT_ID%"
if not exist "%PROJECT_DIR%\" (
  echo [ERROR] Specified project_conf ID does not exist. No fallback is allowed.
  echo [ERROR] Requested ID: %INPUT_PROJECT_ID%
  echo [ERROR] Expected path: %PROJECT_DIR%
  goto FAIL
)

set "UP_DIR=%PROJECT_DIR%\templates\default_template_4ee"
set "DOWN_DIR=%PROJECT_DIR%\templates\default_template_4er"
if not exist "%UP_DIR%\" (
  echo [ERROR] Missing upDir: %UP_DIR%
  goto FAIL
)
if not exist "%DOWN_DIR%\" (
  echo [ERROR] Missing downDir: %DOWN_DIR%
  goto FAIL
)

set "DEMO_ROOT=%ROOT%\lineage-test-demo"
if not exist "%DEMO_ROOT%\pom.xml" (
  echo [ERROR] Demo source root not found: %DEMO_ROOT%
  goto FAIL
)

rem Prefer the known standard artifact. Otherwise accept exactly one non-source jar.
if exist "%DEMO_ROOT%\target\lineage-test-demo-1.0.0.jar" (
  set "DEMO_JAR=%DEMO_ROOT%\target\lineage-test-demo-1.0.0.jar"
) else (
  for /f "usebackq delims=" %%J in (`powershell -NoProfile -Command "$d='%DEMO_ROOT%\target'; if (Test-Path -LiteralPath $d) { $a=@(Get-ChildItem -LiteralPath $d -File -Filter '*.jar' | Where-Object { $_.Name -notmatch '(^|-)sources\.jar$|(^|-)javadoc\.jar$|original-' }); if ($a.Count -eq 1) { $a[0].FullName } }"`) do set "DEMO_JAR=%%J"
)
if not defined DEMO_JAR (
  echo [ERROR] Demo JAR not found or ambiguous under: %DEMO_ROOT%\target
  echo [INFO] Build the demo first, e.g. mvn -f lineage-test-demo/pom.xml package -DskipTests
  goto FAIL
)
if not exist "%DEMO_JAR%" (
  echo [ERROR] Demo JAR does not exist: %DEMO_JAR%
  goto FAIL
)

echo Requested project ID: %INPUT_PROJECT_ID%
echo Selected project_conf: %PROJECT_ID%
echo Using upDir : %UP_DIR%
echo Using downDir: %DOWN_DIR%
echo Demo JAR    : %DEMO_JAR%
echo Demo root   : %DEMO_ROOT%

if /I "%MODE%"=="integration" goto RUN_INTEGRATION
goto RUN_FULL

:RUN_INTEGRATION
echo [RUN] Resource and Feign integration
echo mvn -B -pl java-all-call-graph-server -Dlineage.upDir="%UP_DIR%" -Dlineage.downDir="%DOWN_DIR%" -Dlineage.jdbc.demoJar="%DEMO_JAR%" -Dlineage.overload.demoRoot="%DEMO_ROOT%" -Dtest=ServiceResourcesIntegrationAcceptanceTest,FeignIntegrationAcceptanceTest test>>"%LOG%"
call mvn -B -pl java-all-call-graph-server -Dlineage.upDir="%UP_DIR%" -Dlineage.downDir="%DOWN_DIR%" -Dlineage.jdbc.demoJar="%DEMO_JAR%" -Dlineage.overload.demoRoot="%DEMO_ROOT%" -Dtest=ServiceResourcesIntegrationAcceptanceTest,FeignIntegrationAcceptanceTest test >>"%LOG%" 2>&1
set "RC=%ERRORLEVEL%"
if not "%RC%"=="0" goto FAIL
echo [RESULT] Resource and Feign integration exit=0
goto PASS

:RUN_FULL
echo [RUN] Full historical regression
echo mvn -B -pl java-all-call-graph-server -Dlineage.upDir="%UP_DIR%" -Dlineage.downDir="%DOWN_DIR%" -Dlineage.jdbc.demoJar="%DEMO_JAR%" -Dlineage.overload.demoRoot="%DEMO_ROOT%" -Dlineage.feign.jacgDir="%UP_DIR%" -Dlineage.change.jacgDir="%UP_DIR%" -Dtest=DeclaredMemberTypeResolverTest,ServiceResourcesLocatorAcceptanceTest,StaticPropertyResolverAcceptanceTest,ResourceFoundationAcceptanceTest,WildcardMethodResolverTest,FeignAcceptanceTest,FeignIntegrationAcceptanceTest,EnterpriseFeignAcceptanceTest,OverloadAcceptanceTest,MixedLineageAcceptanceTest,MixedChangeAcceptanceTest,ServiceResourcesIntegrationAcceptanceTest,JvmCacheDetectorAcceptanceTest,ResourceDirectCallIntegrationTest test>>"%LOG%"
call mvn -B -pl java-all-call-graph-server -Dlineage.upDir="%UP_DIR%" -Dlineage.downDir="%DOWN_DIR%" -Dlineage.jdbc.demoJar="%DEMO_JAR%" -Dlineage.overload.demoRoot="%DEMO_ROOT%" -Dlineage.feign.jacgDir="%UP_DIR%" -Dlineage.change.jacgDir="%UP_DIR%" -Dtest=DeclaredMemberTypeResolverTest,ServiceResourcesLocatorAcceptanceTest,StaticPropertyResolverAcceptanceTest,ResourceFoundationAcceptanceTest,WildcardMethodResolverTest,FeignAcceptanceTest,FeignIntegrationAcceptanceTest,EnterpriseFeignAcceptanceTest,OverloadAcceptanceTest,MixedLineageAcceptanceTest,MixedChangeAcceptanceTest,ServiceResourcesIntegrationAcceptanceTest,JvmCacheDetectorAcceptanceTest,ResourceDirectCallIntegrationTest test >>"%LOG%" 2>&1
set "RC=%ERRORLEVEL%"
if not "%RC%"=="0" goto FAIL
echo [RESULT] Full historical regression exit=0
goto PASS

:PASS
(
  echo PASSED: %MODE%
  echo Exit code: 0
  if defined PROJECT_ID echo Project: %PROJECT_ID%
  echo Log: %LOG%
)>"%SUMMARY%"
echo [PASS] %MODE%
echo Report: %REPORT_DIR%
echo Summary: %SUMMARY%
exit /b 0

:FAIL
(
  echo FAILED: %MODE%
  echo Exit code: %RC%
  if defined INPUT_PROJECT_ID echo Requested project: %INPUT_PROJECT_ID%
  if defined PROJECT_ID echo Selected project: %PROJECT_ID%
  echo Log: %LOG%
)>"%SUMMARY%"
echo [FAILED] %MODE% exit=%RC%
echo See log: %LOG%
echo Summary: %SUMMARY%
exit /b %RC%

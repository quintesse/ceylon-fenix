@echo off
rem Ported from Eclipse Ceylon cli/bin/ceylon.bat (Apache-2.0).
setlocal DisableDelayedExpansion
set "CEYLON_HOME=%~dp0.."
if defined JAVA_HOME (set "JAVA=%JAVA_HOME%\bin\java.exe") else (set "JAVA=java.exe")
:scan
set "CEYLON_ARG=%~1"
if "%CEYLON_ARG%"=="" goto launch
if "%CEYLON_ARG:~0,7%"=="--java=" goto javaoption
if not "%CEYLON_ARG:~0,1%"=="-" goto launch
shift
goto scan
:javaoption
set "JAVA_OPTS=%JAVA_OPTS% %CEYLON_ARG:~7%"
shift
goto scan
:launch
"%JAVA%" %JAVA_OPTS% "-Dceylon.home=%CEYLON_HOME%" "-Dceylon.runtime.lib=%CEYLON_HOME%\lib" -cp "%CEYLON_HOME%\lib\*" org.eclipse.ceylon.common.tools.CeylonTool %*
exit /b %errorlevel%

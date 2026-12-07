@echo off
rem Ported from Eclipse Ceylon cli/bin/ceylon.bat (Apache-2.0).
setlocal DisableDelayedExpansion
set "CEYLON_HOME=%~dp0.."
if defined JAVA_HOME (set "JAVA=%JAVA_HOME%\bin\java.exe") else (set "JAVA=java.exe")
"%JAVA%" %JAVA_OPTS% "-Dceylon.home=%CEYLON_HOME%" "-Dceylon.runtime.lib=%CEYLON_HOME%\lib\runtime" -cp "%CEYLON_HOME%\lib\*" org.eclipse.ceylon.common.tools.CeylonTool %*
exit /b %errorlevel%

@echo off
setlocal
cd /d "%~dp0"
rem Find a full JDK, version 17 or newer. IntelliJ keeps its own in the .jdks folder.
set "JDK="
if defined JAVA_HOME call :check "%JAVA_HOME%"
for /d %%D in ("%USERPROFILE%\.jdks\*" "%ProgramFiles%\Java\*" "%ProgramFiles%\Eclipse Adoptium\*" "%ProgramFiles%\Microsoft\jdk*" "%ProgramFiles%\Amazon Corretto\*" "%ProgramFiles%\Zulu\*") do call :check "%%~D"
if defined JDK (
    set "JAVA=%JDK%\bin\java.exe"
    set "JAVAC=%JDK%\bin\javac.exe"
) else (
    set "JAVA=java"
    set "JAVAC=javac"
)
echo Using Java: %JAVA%
if not exist out mkdir out
"%JAVAC%" -encoding UTF-8 -cp "lib/*" -d out -sourcepath src src\Main.java tests\ProjectTest.java tests\DonationProxyTest.java tests\EventFlowTest.java tests\Phase2Test.java
if errorlevel 1 goto failed
if /i "%~1"=="test" goto test
"%JAVA%" -cp "out;lib/*" Main
if errorlevel 1 goto failed
exit /b 0
:test
for %%T in (ProjectTest DonationProxyTest EventFlowTest Phase2Test) do (
    "%JAVA%" -Djava.awt.headless=true -cp "out;lib/*" %%T
    if errorlevel 1 goto failed
)
echo All four test suites passed.
exit /b 0
:check
if defined JDK exit /b 0
if not exist "%~1\bin\javac.exe" exit /b 0
if not exist "%~1\release" exit /b 0
findstr /r /c:"JAVA_VERSION=.1[7-9]" /c:"JAVA_VERSION=.[2-9][0-9]" "%~1\release" >nul
if not errorlevel 1 set "JDK=%~1"
exit /b 0
:failed
echo.
echo It did not start. Take a screenshot of this window.
echo If it says that java or javac is not recognized, install JDK 17 or newer.
pause
exit /b 1

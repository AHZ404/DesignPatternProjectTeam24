@echo off
setlocal
cd /d "%~dp0"
if not exist out mkdir out
javac -encoding UTF-8 -cp "lib/*" -d out -sourcepath src src\Main.java tests\ProjectTest.java tests\DonationProxyTest.java tests\EventFlowTest.java
if errorlevel 1 goto failed
if /i "%~1"=="test" goto test
java -cp "out;lib/*" Main
if errorlevel 1 goto failed
exit /b 0
:test
for %%T in (ProjectTest DonationProxyTest EventFlowTest) do (
    java -Djava.awt.headless=true -cp "out;lib/*" %%T
    if errorlevel 1 goto failed
)
echo All three test suites passed.
exit /b 0
:failed
echo Check the error above. Install a full JDK 21 or newer and make sure java and javac are on PATH.
pause
exit /b 1

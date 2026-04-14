@REM Maven Wrapper script for Windows
@echo off

REM Prefer JAVA_HOME if set, but gracefully fall back to PATH java.
REM (Some Windows setups accidentally include trailing spaces in JAVA_HOME.)
if not "%JAVA_HOME%"=="" (
    for /f "tokens=* delims= " %%A in ("%JAVA_HOME%") do set "JAVA_HOME=%%A"
)

set MAVEN_PROJECTBASEDIR=%~dp0
cd /d "%MAVEN_PROJECTBASEDIR%"

set "WRAPPER_JAR=%MAVEN_PROJECTBASEDIR%.mvn\wrapper\maven-wrapper.jar"

if not exist "%WRAPPER_JAR%" (
    echo Maven Wrapper JAR not found. Downloading...
    powershell -Command "Invoke-WebRequest -Uri 'https://repo.maven.apache.org/maven2/org/apache/maven/wrapper/maven-wrapper/3.2.0/maven-wrapper-3.2.0.jar' -OutFile '%WRAPPER_JAR%' -UseBasicParsing"
)

set "JAVA_EXE=java"
if not "%JAVA_HOME%"=="" if exist "%JAVA_HOME%\bin\java.exe" set "JAVA_EXE=%JAVA_HOME%\bin\java.exe"

REM IMPORTANT: %MAVEN_PROJECTBASEDIR% ends with a trailing backslash. When quoted,
REM that can escape the closing quote in cmd.exe. Appending '.' avoids that.
"%JAVA_EXE%" -classpath "%WRAPPER_JAR%" -Dmaven.multiModuleProjectDirectory="%MAVEN_PROJECTBASEDIR%." org.apache.maven.wrapper.MavenWrapperMain %*
goto end

:error
exit /b 1

:end

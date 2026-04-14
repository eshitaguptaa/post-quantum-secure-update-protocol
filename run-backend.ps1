# Run Spring Boot backend using Maven Wrapper (no Maven install required)
Write-Host "Starting Post-Quantum Update Protocol Backend..." -ForegroundColor Cyan
& "$env:JAVA_HOME\bin\java.exe" -classpath ".mvn\wrapper\maven-wrapper.jar" "-Dmaven.multiModuleProjectDirectory=$PWD" org.apache.maven.wrapper.MavenWrapperMain spring-boot:run

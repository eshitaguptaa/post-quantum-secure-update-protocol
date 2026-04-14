## Installation & Running (Windows)

This project is a Java 17 + Maven Spring Boot app that runs a REST API on port **8081**.

### 1) Install prerequisites

- **JDK 17**
  - Install a Java 17 distribution (e.g., Temurin 17).
  - Verify:

```powershell
java -version
```
- **Maven Wrapper is included**
  - You do **not** need to install Maven separately.
  - This repo includes `mvnw.cmd` (Windows).

### 2) Build dependencies

From the repository root:

```powershell
.\mvnw.cmd -q -DskipTests clean package
```

If that succeeds, you should see a jar under `target\`.

### 3) Run the API

Option A (recommended for dev):

```powershell
.\mvnw.cmd spring-boot:run
```

Option B (run the packaged jar):

```powershell
java -jar target\post-quantum-update-protocol-1.0.0.jar
```

### 3b) Run the dashboard (optional UI)

From the repository root:

```powershell
cd .\dashboard
npm install
npm run dev
```

The dashboard runs on:

- `http://localhost:3000`

Note: the dashboard dev script is pinned to port 3000 to match backend CORS expectations. If port 3000 is in use, stop the other process and re-run `npm run dev`.

### 4) Call the endpoints

PowerShell examples:

```powershell
Invoke-RestMethod -Method Post http://localhost:8081/api/update/deploy
Invoke-RestMethod -Method Post http://localhost:8081/api/update/rollback-attack
Invoke-RestMethod -Method Post http://localhost:8081/api/update/mitm-attack
Invoke-RestMethod -Method Post http://localhost:8081/api/update/replay-attack
```

If you prefer `curl`:

```powershell
curl -X POST http://localhost:8081/api/update/deploy
```

### Troubleshooting

- **Port already in use**: change the port in `src/main/resources/application.properties` (property `server.port`).
- **Java version mismatch**: ensure `java -version` reports 17.x (the build targets Java 17).

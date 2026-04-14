## Post-Quantum Secure Update Protocol

A Java + Spring Boot reference implementation of a **post-quantum secure software update protocol** using **CRYSTALS-Kyber (KEM)** and **CRYSTALS-Dilithium (signatures)**, with **rollback protection** via hash chaining.  
This project exposes a small REST API you can use to simulate a secure update and common attacks (rollback / replay / MITM tampering).

### What’s in this repo

- **Spring Boot REST API** (port **8081**) with endpoints under ` /api/update/* `
- **Protocol simulation**: server prepares a signed+encrypted update bundle; client verifies, decrypts, and enforces anti-rollback checks
- **Attack simulations**:
  - Rollback attack (attempt to install v1.0 after v2.0)
  - Replay attack (re-send an old valid package)
  - MITM tampering (bit flips in AES-GCM ciphertext to trigger auth failure)

### Tech stack

- **Java 17**
- **Spring Boot 3.2**
- **Bouncy Castle** PQC provider (`bcprov-jdk18on`, `bcpkix-jdk18on`, `bcutil-jdk18on`)
- **SQLite JDBC** (used by the project for persistence alongside JSON, where applicable)

### Prerequisites

- **JDK 17** installed (`java -version` should show 17.x)
- **Maven Wrapper included**: use `mvnw.cmd` (Windows) / `./mvnw` (macOS/Linux)  
  - No system-wide Maven install is required.

### Install & run

Full step-by-step setup for Windows is in `INSTALL.md`.

From the repository root:

```bash
./mvnw spring-boot:run
```

The server starts on:

- `http://localhost:8081`

### API endpoints (examples)

All endpoints are `POST` and return a JSON response (`UpdateResponse`) containing `success`, `version`, `steps`, and `consoleLogs`.

- **Deploy secure update (v2.0)**

```bash
curl -X POST http://localhost:8081/api/update/deploy
```

- **Simulate rollback attack**

```bash
curl -X POST http://localhost:8081/api/update/rollback-attack
```

- **Simulate MITM / tampering attack**

```bash
curl -X POST http://localhost:8081/api/update/mitm-attack
```

- **Simulate replay attack**

```bash
curl -X POST http://localhost:8081/api/update/replay-attack
```

### Configuration

- **Server port**: set in `src/main/resources/application.properties` (`server.port=8081`).

### Build a runnable jar (optional)

```bash
./mvnw clean package
java -jar target/post-quantum-update-protocol-1.0.0.jar
```

### Notes

- This is a **reference / educational implementation** intended to demonstrate protocol flow and attack resistance. It is **not a production update system**.

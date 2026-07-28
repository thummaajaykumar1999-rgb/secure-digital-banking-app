# Build fix

The previous controller slice test loaded Spring Security's default filters, so POST requests were rejected with HTTP 403 before reaching `AuthController`.

The test now uses:

```java
@AutoConfigureMockMvc(addFilters = false)
```

This keeps the test focused on controller request validation and response handling. The full application context test still starts the real Spring Security configuration.

Run locally:

```powershell
mvn clean verify
```

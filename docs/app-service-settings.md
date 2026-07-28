# Azure App Service configuration

## Runtime

- Operating system: Linux
- Stack: Java
- Java version: 21
- Java web server stack: Java SE
- Startup command: leave empty for standard JAR deployment unless your platform configuration requires:
  `java -jar /home/site/wwwroot/banking-app.jar`

## Networking

- Disable public network access.
- Create an App Service Private Endpoint for inbound access.
- Configure Regional VNet Integration for outbound SQL and Key Vault connectivity.
- Link the private DNS zones to the application VNet.
- Enable `WEBSITE_VNET_ROUTE_ALL=1` when all outbound traffic must traverse the VNet.

## Managed identity

Enable the system-assigned managed identity and grant:

- Key Vault Secrets User, scoped to the required vault or individual secrets.
- No broad subscription Owner or Contributor role.

## Health check

Configure the App Service health-check path:

```text
/actuator/health
```

## Key Vault references

The pipeline sets the database and JWT settings as Key Vault references. The application
receives the resolved values as environment variables. This removes secret values from
source control, pipeline YAML, and normal application configuration files.

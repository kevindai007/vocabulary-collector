# Vocabulary Collector - Backend

This is the backend service for the Vocabulary Collector application, built with Spring Boot 3 and Java 21.

## Tech Stack

*   **Java**: 21
*   **Framework**: Spring Boot 3.2.2
*   **Database**: PostgreSQL
*   **Cache**: Redis
*   **Build Tool**: Maven

## Prerequisites

*   JDK 21 installed.
*   Maven installed (or use `./mvnw`).
*   PostgreSQL running (default port 5432).
*   Redis running (default port 6379).

## Configuration

The application requires the following environment variables. You can set them in your IDE (e.g., VS Code `launch.json`) or in a `.env` file in the root directory.

| Variable | Description | Example |
| :--- | :--- | :--- |
| `GOOGLE_CLIENT_ID` | OAuth2 Client ID for Google Sign-In | `12345...apps.googleusercontent.com` |
| `JWT_SECRET` | Secret key for signing internal JWTs | `verysecretkeyMustBeLongEnoughForHMAC256` |
| `AZURE_TRANSLATOR_KEY` | Azure Cognitive Services Translator Key | `4T7Doil...` |
| `AZURE_TRANSLATOR_REGION` | Azure Region | `northeurope` |
| `SPRING_PROFILES_ACTIVE`| (Optional) Active profile | `dev` |

## Running the Application

### Using Maven

```bash
cd backend
mvn spring-boot:run
```

### Using VS Code
1.  Open the project in VS Code.
2.  Ensure you have the "Extension Pack for Java" installed.
3.  Go to the "Run and Debug" view.
4.  Select "Spring Boot (Backend)" and click Play.

## Development Mode

To enable developer features (like generating test tokens without Google Sign-In), run with the `dev` profile:

```bash
# Maven
mvn spring-boot:run -Dspring-boot.run.profiles=dev

# VS Code
# Set "vmArgs": "-Dspring.profiles.active=dev" in launch.json
```

When active, you can use the Dev Token endpoint (see API Docs).

## V2 Features (2026-01)
- **Dashboard API**: `/v1/stats/heatmap`, `/v1/stats/sources`, `/v1/users/me/stats`.
- **Word Card Sync**: `/v1/vocab/batch` supports syncing mastery levels.
- **Filtering**: `/v1/vocab` supports `domain`, `masteryLevel`, and `sort`.
- **Export**: `/v1/export/csv` generates UTF-8 BOM CSV for Excel.
- **Database**: Added `domain`, `mastery_level`, `review_flag` to `vocab_items`. Auto-migration enabled via Hibernate `update`.

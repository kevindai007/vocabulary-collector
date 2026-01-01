# Vocabulary Collector API Documentation

## Base URL
`http://localhost:8080` (Default local)

## Authentication

All endpoints under `/v1/` require a Bearer Token in the Authorization header.
`Authorization: Bearer <your_jwt_token>`

---

## Auth Endpoints

### 1. Google Login (Primary)
Exchanges a Google ID Token for an internal Access Token.

*   **URL**: `/auth/google`
*   **Method**: `POST`
*   **Auth**: Public
*   **Request Body**:
    ```json
    {
      "idToken": "eyJhbGciOiJSUz..." // Google ID Token from frontend
    }
    ```
*   **Response** (`200 OK`):
    ```json
    {
      "accessToken": "eyJ...",
      "expiresIn": 31536000000,
      "user": {
        "sub": "google-user-id",
        "email": "user@example.com",
        "lastLoginAt": "2023-10-27T10:00:00Z",
        "totalWords": 120,
        "todayWords": 5
      }
    }
    ```

### 2. Dev Token (Development Only)
Generates a valid token for testing without Google.
**Requires**: `spring.profiles.active=dev`

*   **URL**: `/auth/dev/token`
*   **Method**: `POST`
*   **Query Params**: `sub` (User ID, e.g., `test-user`)
*   **Response** (`200 OK`):
    ```json
    {
      "token": "eyJ..."
    }
    ```

### 3. Get Current User Profile
Get the currently logged-in user's profile and live stats.
*   **URL**: `/auth/me`
*   **Method**: `GET`
*   **Auth**: Required (Bearer Token)
*   **Response** (`200 OK`): `UserDto` (see Data Models).

---

## Vocabulary Endpoints

### 1. Add Vocabulary
Save a new word or phrase.

*   **URL**: `/v1/vocab`
*   **Method**: `POST`
*   **Request Body**:
    ```json
    {
      "word": "Serendipity",
      "sourceLang": "en",
      "targetLang": "zh",
      "translation": "机缘巧合",
      "definition": "The occurrence of events by chance in a happy way.",
      "contextSentence": "It was pure serendipity that we met.",
      "url": "https://example.com/article",
      "pageTitle": "Interesting Article",
      "tags": ["new", "daily"]
    }
    ```
*   **Response** (`200 OK`): Returns the created `VocabDto` (see structure below).

### 2. Sync Vocabulary
Get all vocabulary items, optionally filtered by modification time.

*   **URL**: `/v1/vocab`
*   **Method**: `GET`
*   **Query Params**:
    *   `since`: (Optional) ISO-8601 Timestamp (e.g., `2023-10-27T00:00:00Z`). Returns items updated after this time.
*   **Response** (`200 OK`): Array of `VocabDto`.

### 3. Update Vocabulary
Partial update of a vocabulary item.

*   **URL**: `/v1/vocab/{id}`
*   **Method**: `PATCH`
*   **Request Body**: Any subset of fields to update.
    ```json
    {
      "translation": "Updated translation",
      "timesSeen": 5
    }
    ```
*   **Response** (`200 OK`): Updated `VocabDto`.

### 4. Delete Vocabulary

*   **URL**: `/v1/vocab/{id}`
*   **Method**: `DELETE`
*   **Response** (`204 No Content`): Empty body.

---

## Data Models

### VocabDto
```json
{
  "id": "uuid-string",
  "userSub": "google-user-id",
  "word": "string",
  "sourceLang": "string",
  "targetLang": "string",
  "translation": "string",
  "definition": "string",
  "contextSentence": "string",
  "url": "string",
  "pageTitle": "string",
  "tags": ["string"],
  "addedAt": "2023-10-27T10:00:00Z",
  "updatedAt": "2023-10-27T10:05:00Z",
  "lastSeenAt": "2023-10-27T10:05:00Z",
  "timesSeen": 1,
  "isDeleted": false
}
```

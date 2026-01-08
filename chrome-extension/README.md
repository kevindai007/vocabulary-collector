# Vocabulary Collector - Chrome Extension

A modern Chrome Extension (Manifest V3) designed to help English learners collect, translate, and sync vocabulary from any web page to a central cloud backend.

## 🚀 Features

*   **Google OAuth 2.0 Login**: Secure, one-click sign-in using your Google Account.
*   **Smart Text Capture**:
    *   **Selection Trigger**: Select any text on a page to trigger the floating action button.
    *   **Context Menu**: Right-click to "Save & Translate".
    *   **Sentence Extraction**: Automatically captures the surrounding sentence context (up to 240 chars) for better review.
*   **Live Dashboard**:
    *   **Real-time Stats**: View "Total Words" and "Words Today" directly in the popup.
    *   **Auto-Update**: Stats refresh instantly whenever you save a new word or open the extension.
*   **Instant Translation**:
    *   Integrates with Azure AI Translator (via Backend).
    *   Automatically detects source language and translates to target (default: English -> Chinese).
*   **Cloud Sync**:
    *   Real-time synchronization with the Spring Boot backend.
    *   Cross-device support (login on multiple browsers/devices).
*   **Glassmorphism UI**: Beautiful, modern floating bubble design injected into the page shadow DOM to avoid style conflicts.

## 🛠️ Technology Stack

*   **Core**: Chrome Extension Manifest V3
*   **Frontend**: Vanilla JavaScript (ES Modules), HTML5, CSS3
*   **Styling**: Custom CSS with Glassmorphism variables (No external frameworks)
*   **Communication**: Native Messaging (`chrome.runtime`, `chrome.tabs`)
*   **Design Pattern**:
    *   `Service Worker`: Handles Auth, API calls, and Context Menus.
    *   `Content Script`: Uses Shadow DOM for style isolation; handles DOM interaction.
    *   `Popup`: Provides dashboard entry and authentication status.

## 📂 Project Structure

```
chrome-extension/
├── manifest.json            # Extension Configuration & Permissions
├── icons/                   # App Icons
├── src/
│   ├── background/
│   │   ├── service_worker.js # Main Background Logic (Auth/API/Menus)
│   │   └── api.js            # API Client Wrapper (Fetch)
│   ├── content/
│   │   ├── content.js        # DOM Listener & Logic
│   │   ├── bubble.js         # Shadow DOM UI Renderer
│   │   └── styles.css        # Frontend Styles (Glassmorphism)
│   ├── popup/                # Extension Toolbar Popup
│   │   ├── popup.html
│   │   ├── popup.js
│   │   └── popup.css
│   └── utils/
│       ├── auth.js           # OAuth Utilities (launchWebAuthFlow)
│       └── storage.js        # Local Storage Wrapper
└── assets/                   # Static assets
```

## 🔌 Permissions

*   `identity`: For Google OAuth2 authentication.
*   `storage`: For caching JWT tokens and user preferences locally.
*   `activeTab`: To access the current page title and URL.
*   `scripting`: To inject the UI into pages.
*   `contextMenus`: To add the right-click menu item.

## 🚦 Installation & Setup

1.  **Backend Prerequisite**: Ensure the [Backend Application](../backend) is running on `http://localhost:8080`.
2.  **Configure OAuth**:
    *   Open `manifest.json`.
    *   Replace the `client_id` in the `oauth2` section with your **Google Web Application Client ID**.
    *   *Note*: Ensure your Google Cloud Console "Authorized redirect URIs" matches `https://<YOUR_EXT_ID>.chromiumapp.org/`.
3.  **Load Extension**:
    *   Open Chrome and navigate to `chrome://extensions`.
    *   Enable **Developer Mode** (top right toggle).
    *   Click **Load Unpacked**.
    *   Select the `chrome-extension` directory.

## 📖 Usage

1.  **Login**: Click the extension icon in the toolbar and select "Sign in with Google".
2.  **Capture**:
    *   **Method A**: Select text on any webpage. Click the small floating icon that appears.
    *   **Method B**: Right-click selected text → "Save & Translate".
3.  **Review (Dashboard)**:
    *   Open the popup and click **"Open Dashboard"**.
    *   **Stats**: View heatmap and source charts.
    *   **Word Card**: Enter "Word Card" mode to review words using Spaced Repetition concepts (Blurry/Known).
    *   **Export**: Click "Export CSV" to download your list for Anki/Excel.

## 🤝 Backend API Integration

The extension communicates with the following endpoints:

*   `POST /auth/google`: Exchanges Google ID Token for Backend JWT.
*   `POST /v1/vocab`: Saves vocabulary with context.
*   `GET /v1/vocab`: Syncs vocabulary history (Dashboard).
*   `GET /v1/stats/*`: Heatmap and source stats.
*   `POST /v1/vocab/batch`: Syncs review sessions.

---
*Built for the Advanced Agentic Coding Project.*

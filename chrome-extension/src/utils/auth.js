export async function getAuthToken(interactive = false) {
    const manifest = chrome.runtime.getManifest();
    const clientId = manifest.oauth2.client_id;
    const scopes = manifest.oauth2.scopes.join(' ');
    // Construct Redirect URI: https://<extension-id>.chromiumapp.org/
    const redirectUri = chrome.identity.getRedirectURL();

    // Auth Endpoint
    let authUrl = `https://accounts.google.com/o/oauth2/v2/auth`;
    authUrl += `?client_id=${clientId}`;
    authUrl += `&response_type=id_token`; // Request ID Token
    authUrl += `&redirect_uri=${encodeURIComponent(redirectUri)}`;
    authUrl += `&scope=${encodeURIComponent(scopes)}`;
    authUrl += `&nonce=${Math.random().toString(36).substring(2)}`; // Prevent replay
    authUrl += `&prompt=${interactive ? 'consent' : 'none'}`;

    return new Promise((resolve, reject) => {
        chrome.identity.launchWebAuthFlow({
            url: authUrl,
            interactive: interactive
        }, (redirectUrl) => {
            if (chrome.runtime.lastError) {
                // Determine if it's a "User interaction required" error for silent requests
                if (!interactive && chrome.runtime.lastError.message.includes('User interaction required')) {
                    resolve(null);
                    return;
                }
                reject(chrome.runtime.lastError);
                return;
            }
            if (redirectUrl) {
                // Parse id_token from hash: #id_token=...&...
                const url = new URL(redirectUrl);
                const hashParams = new URLSearchParams(url.hash.substring(1)); // Remove '#'
                const idToken = hashParams.get('id_token');
                if (idToken) {
                    resolve(idToken);
                } else {
                    reject(new Error("No id_token found in redirect"));
                }
            } else {
                // User cancelled or closed window
                reject(new Error("Authentication cancelled"));
            }
        });
    });
}

export async function getToken() {
    const result = await chrome.storage.local.get(['jwt']);
    return result.jwt;
}

export async function setToken(jwt) {
    await chrome.storage.local.set({ jwt });
}

export async function clearToken() {
    await chrome.storage.local.remove(['jwt']);
    await chrome.storage.local.remove(['user']);
}

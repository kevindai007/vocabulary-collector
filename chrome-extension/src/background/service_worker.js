import { VocabAPI } from './api.js';
import { getAuthToken, setToken } from '../utils/auth.js';

// Setup Context Menus
chrome.runtime.onInstalled.addListener(() => {
    chrome.contextMenus.create({
        id: "save-vocab",
        title: "Save & Translate '%s'",
        contexts: ["selection"]
    });
});

chrome.contextMenus.onClicked.addListener(async (info, tab) => {
    if (info.menuItemId === "save-vocab") {
        const word = info.selectionText;
        // Notify content script to show loading/processing
        try {
            await chrome.tabs.sendMessage(tab.id, { action: "show_bubble", word, type: "loading" });
            // We need context. For context menu, it's hard to get full sentence context without content script help.
            // So we might just trigger the bubble to open and let content script do the heavy lifting of extraction?
            // Actually, better flow:
            // 1. Context Click -> Send "trigger_save" to Content Script.
            // 2. Content Script extracts context -> sends "save_vocab" to Background.
            await chrome.tabs.sendMessage(tab.id, { action: "trigger_save_context_menu", word });
        } catch (e) {
            console.error("Could not send message to tab", e);
        }
    }
});

// Message Handling
chrome.runtime.onMessage.addListener((request, sender, sendResponse) => {
    if (request.action === "login") {
        handleLogin().then(sendResponse).catch((err) => sendResponse({ error: err.message }));
        return true; // async
    }

    if (request.action === "save_vocab") {
        VocabAPI.saveVocab(request.data)
            .then(res => sendResponse({ success: true, data: res }))
            .catch(err => sendResponse({ success: false, error: err.message }));
        return true;
    }
});

async function handleLogin() {
    try {
        const idToken = await getAuthToken(true);
        const response = await VocabAPI.loginGoogle(idToken);
        // Save Backend JWT
        if (response && response.accessToken) {
            await setToken(response.accessToken);
            await chrome.storage.local.set({ user: response.user });
            return { success: true, user: response.user };
        } else {
            throw new Error("Invalid response from backend");
        }
    } catch (e) {
        console.error("Login failed", e);
        throw e;
    }
}

import { getToken, clearToken } from '../utils/auth.js';
import { VocabAPI } from '../background/api.js';

const ui = {
    loading: document.getElementById('loading'),
    loginView: document.getElementById('login-view'),
    dashboardView: document.getElementById('dashboard-view'),
    errorView: document.getElementById('error-view'),

    loginBtn: document.getElementById('login-btn'),
    logoutBtn: document.getElementById('logout-btn'),
    syncBtn: document.getElementById('sync-btn'),

    userName: document.getElementById('user-name'),
    userAvatar: document.getElementById('user-avatar'),
    loadingMsg: document.querySelector('.error-msg')
};

function showView(viewId) {
    [ui.loading, ui.loginView, ui.dashboardView, ui.errorView].forEach(el => el.classList.add('hidden'));
    document.getElementById(viewId).classList.remove('hidden');
}

async function checkAuth() {
    showView('loading');
    try {
        const token = await getToken();
        if (token) {
            try {
                const updatedUser = await VocabAPI.getMe();
                await chrome.storage.local.set({ user: updatedUser });
                renderDashboard(updatedUser);
            } catch (e) {
                const stored = await chrome.storage.local.get(['user']);
                if (stored && stored.user) {
                    renderDashboard(stored.user);
                } else {
                    console.error("Fetch profile failed and no cache", e);
                    showView('login-view');
                }
            }
        } else {
            showView('login-view');
        }
    } catch (e) {
        showView('login-view');
    }
}

function renderDashboard(user) {
    ui.userName.textContent = user.name || 'User';
    if (user.picture) {
        ui.userAvatar.src = user.picture;
    }
    if (user.totalWords !== undefined) document.getElementById('total-words').textContent = user.totalWords;
    if (user.todayWords !== undefined) document.getElementById('today-words').textContent = user.todayWords;
    showView('dashboard-view');
}

ui.loginBtn.addEventListener('click', async () => {
    try {
        ui.loginBtn.disabled = true;
        ui.loginBtn.textContent = "Signing in...";

        const response = await chrome.runtime.sendMessage({ action: "login" });
        if (response.success) {
            renderDashboard(response.user);
        } else {
            throw new Error(response.error || "Login Failed");
        }
    } catch (e) {
        ui.loadingMsg.textContent = e.message;
        showView('error-view');
    } finally {
        ui.loginBtn.disabled = false;
        ui.loginBtn.innerHTML = '<span class="icon">G</span> Sign in with Google';
    }
});

ui.logoutBtn.addEventListener('click', async () => {
    await clearToken();
    showView('login-view');
});

ui.syncBtn.addEventListener('click', async () => {
    ui.syncBtn.textContent = "Syncing...";
    ui.syncBtn.disabled = true;
    try {
        // 1. Sync words
        await VocabAPI.syncVocab();

        // 2. Update user stats
        const updatedUser = await VocabAPI.getMe();
        await chrome.storage.local.set({ user: updatedUser });
        renderDashboard(updatedUser);

        ui.syncBtn.textContent = "Synced!";
        setTimeout(() => {
            ui.syncBtn.textContent = "Sync Now";
            ui.syncBtn.disabled = false;
        }, 2000);
    } catch (e) {
        console.error("Sync failed", e);
        ui.syncBtn.textContent = "Failed";
        setTimeout(() => {
            ui.syncBtn.textContent = "Sync Now";
            ui.syncBtn.disabled = false;
        }, 2000);
    }
});

document.getElementById('open-dashboard-btn').addEventListener('click', (e) => {
    e.preventDefault();
    chrome.tabs.create({ url: 'src/dashboard/dashboard.html' });
});

// Init
checkAuth();

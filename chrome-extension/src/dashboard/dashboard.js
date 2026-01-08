import { VocabAPI } from '../background/api.js';
import { getToken } from '../utils/auth.js';

// State
const state = {
    vocabList: [],
    currentReviewList: [],
    currentCardIndex: 0,
    filters: {
        domain: '',
        masteryLevel: '',
        sort: ''
    },
    reviewMode: 'default' // default, reverse, random
};

// Init
document.addEventListener('DOMContentLoaded', async () => {
    const token = await getToken();
    if (!token) {
        window.location.href = '../popup/popup.html'; // Redirect if no token
        return;
    }

    // Load Data
    await loadDashboard();
    setupEventListeners();
});

async function loadDashboard() {
    try {
        // Parallel Fetch
        const [user, stats, heatmap, sources, vocab] = await Promise.all([
            VocabAPI.getMe(),
            VocabAPI.getUserStats(),
            VocabAPI.getHeatmap(),
            VocabAPI.getSources(),
            VocabAPI.fetchList(state.filters) // Initial load
        ]);

        // Render
        document.getElementById('user-name').textContent = user.name || user.email;

        const avatarImg = document.getElementById('user-avatar');
        if (user.picture) {
            avatarImg.src = user.picture;
            avatarImg.style.display = 'block';
        } else {
            avatarImg.style.display = 'none';
        }

        // Stats
        document.getElementById('stat-total').textContent = stats.totalWords;
        document.getElementById('stat-today').textContent = stats.todayWords;
        // Mastery Rate (mocked in backend as 0, let's display nicely)
        document.getElementById('stat-mastery').textContent = (stats.masteryRate * 100).toFixed(0) + '%';

        renderHeatmap(heatmap);
        renderSources(sources);

        state.vocabList = vocab;
        renderTable(vocab);

        // Populate domain filter
        const domainSelect = document.getElementById('filter-domain');
        // Simple client-side extraction of unique domains from current list or sources
        // sources is better
        sources.forEach(s => {
            const opt = document.createElement('option');
            opt.value = s.domain;
            opt.textContent = `${s.domain} (${s.count})`;
            domainSelect.appendChild(opt);
        });

    } catch (e) {
        console.error("Dashboard Load Error", e);
        // Show error UI
    }
}

function renderHeatmap(data) {
    const container = document.getElementById('heatmap-container');
    container.innerHTML = '';

    // Create a 53-week x 7-day grid approx (= 371 days coverage)
    // We want to align so that the last column matches today's week,
    // and the last cell matches today's day of week.

    const today = new Date();
    // Normalize to midnight
    const end = new Date(today); end.setHours(0, 0, 0, 0);

    // We want roughly 52 weeks back. 
    // Let's start from 52 weeks ago on Sunday.
    const start = new Date(end);
    start.setDate(start.getDate() - 365);
    // Adjust start to previous Sunday to align grid
    const dayOfWeek = start.getDay(); // 0 is Sunday
    start.setDate(start.getDate() - dayOfWeek);

    const dateMap = new Map();
    data.forEach(d => dateMap.set(d.date.split('T')[0], d.count));

    // Total cells needed: (Today - Start) in days + 1 (plus buffer for end of week)
    // Actually simpler: just iterate until we pass 'end' or fill 53 cols.

    const currentIter = new Date(start);
    let loops = 0;
    // Safety break at 400 days
    while (currentIter <= end || loops < 371) {
        if (currentIter > end && currentIter.getDay() === 0) break; // Stop next Sunday

        const dateStr = currentIter.toISOString().split('T')[0];
        const count = dateMap.get(dateStr) || 0;

        const cell = document.createElement('div');
        cell.className = 'heatmap-cell';
        cell.title = `${dateStr}: ${count} words`;

        // Github colors
        if (count > 0) cell.classList.add('l1');
        if (count > 2) cell.classList.add('l2');
        if (count > 5) cell.classList.add('l3');
        if (count > 10) cell.classList.add('l4');

        container.appendChild(cell);

        currentIter.setDate(currentIter.getDate() + 1);
        loops++;
    }
}

function renderSources(data) {
    // Simple list or bars
    const container = document.getElementById('sources-list');
    container.innerHTML = '';

    // Top 5
    data.slice(0, 5).forEach(s => {
        const div = document.createElement('div');
        div.style.marginBottom = '5px';
        div.style.fontSize = '0.9rem';
        div.innerHTML = `<strong>${s.domain}</strong>: ${s.count}`;
        container.appendChild(div);
    });
}

function renderTable(list) {
    const tbody = document.querySelector('#vocab-table tbody');
    tbody.innerHTML = '';

    list.forEach(item => {
        const tr = document.createElement('tr');
        tr.innerHTML = `
            <td><strong>${escapeHp(item.word)}</strong></td>
            <td>${escapeHp(item.translation)}</td>
            <td>${item.domain || '-'}</td>
            <td>${new Date(item.addedAt).toLocaleDateString()}</td>
            <td>${getMasteryLabel(item.masteryLevel)}</td>
        `;
        tbody.appendChild(tr);
    });
}

// Navigation
function setupEventListeners() {
    // Nav
    document.getElementById('nav-dashboard').addEventListener('click', () => switchView('dashboard'));
    document.getElementById('nav-wordcard').addEventListener('click', () => switchView('wordcard'));

    // Filters
    document.getElementById('filter-domain').addEventListener('change', (e) => {
        state.filters.domain = e.target.value;
        refreshTable();
    });
    document.getElementById('filter-mastery').addEventListener('change', (e) => {
        state.filters.masteryLevel = e.target.value;
        refreshTable();
    });

    // Export
    document.getElementById('btn-export').addEventListener('click', async () => {
        const token = await getToken();
        // Needed to pass token? 
        // If token is in local storage, simple link click might not work if backend requires Bearer header.
        // Actually, standard way is making a fetch with Blob response or using cookie auth.
        // Since we use Bearer, we must fetch and create Blob URL.
        try {
            const response = await fetch(VocabAPI.getExportUrl(), {
                headers: { 'Authorization': `Bearer ${token}` }
            });
            const blob = await response.blob();
            const url = window.URL.createObjectURL(blob);
            const a = document.createElement('a');
            a.href = url;
            a.download = 'vocabulary_backup.csv';
            a.click();
        } catch (e) { console.error(e); }
    });

    // Word Card
    // document.getElementById('btn-wc-start').addEventListener('click', startReview); // Removed
    document.getElementById('flashcard').addEventListener('click', () => {
        document.getElementById('flashcard').classList.toggle('flipped');
    });
    // document.getElementById('btn-exit-wc').addEventListener('click', () => switchView('dashboard')); // Removed from HTML

    document.querySelectorAll('.wc-rate-btn').forEach(btn => {
        btn.addEventListener('click', (e) => {
            // Traverse up in case user clicked icon/text
            const button = e.target.closest('.wc-rate-btn');
            if (button) rateCard(parseInt(button.dataset.level));
        });
    });

    // Nav Buttons
    document.getElementById('btn-next').addEventListener('click', () => {
        state.currentCardIndex++;
        showCard(state.currentCardIndex);
    });

    document.getElementById('btn-prev').addEventListener('click', () => {
        if (state.currentCardIndex > 0) {
            state.currentCardIndex--;
            showCard(state.currentCardIndex);
        }
    });

    // Mode Toggles
    document.querySelectorAll('.mode-btn').forEach(btn => {
        btn.addEventListener('click', (e) => {
            // Update UI
            document.querySelectorAll('.mode-btn').forEach(b => b.classList.remove('active'));
            e.target.classList.add('active');

            // Update State & Restart
            state.reviewMode = e.target.dataset.mode;
            startReview();
        });
    });

    // Keyboard
    document.addEventListener('keydown', (e) => {
        if (!document.getElementById('view-wordcard').classList.contains('active')) return;
        if (state.currentReviewList.length === 0) return;

        if (e.code === 'Space') {
            document.getElementById('flashcard').classList.toggle('flipped');
        } else if (e.code === 'ArrowRight') {
            rateCard(2); // Known
        } else if (e.code === 'ArrowLeft') {
            rateCard(1); // Blurry
        }
    });
}

function switchView(view) {
    document.querySelectorAll('.view-section').forEach(el => el.classList.remove('active'));
    document.getElementById(`view-${view}`).classList.add('active');

    document.querySelectorAll('nav button').forEach(el => el.classList.remove('active'));
    document.getElementById(`nav-${view}`).classList.add('active');

    if (view === 'wordcard') {
        startReview();
    }
}

async function refreshTable() {
    state.vocabList = await VocabAPI.fetchList(state.filters);
    renderTable(state.vocabList);
}

// Word Card Logic
function startReview() {
    // Use current filtered list for review
    state.currentReviewList = [...state.vocabList]; // Copy

    // Apply Mode (State already updated by toggle)
    if (state.reviewMode === 'random') {
        state.currentReviewList.sort(() => Math.random() - 0.5);
    } else if (state.reviewMode === 'reverse') {
        state.currentReviewList.reverse();
    }
    // Default is as-is

    state.currentCardIndex = 0;

    if (state.currentReviewList.length === 0) {
        alert("No words to review!");
        return;
    }

    showCard(0);
    // document.getElementById('btn-wc-start').style.display = 'none'; // Removed
    document.getElementById('flashcard').style.display = 'flex'; // Ensure visible
    document.getElementById('review-actions').style.display = 'flex';
}

function showCard(index) {
    if (index >= state.currentReviewList.length) {
        finishReview();
        return;
    }
    const item = state.currentReviewList[index];
    const card = document.getElementById('flashcard');
    card.classList.remove('flipped');

    document.getElementById('card-front-text').textContent = item.word;
    document.getElementById('card-front-sub').textContent = item.definition || ''; // Or use IPA?

    document.getElementById('card-back-translation').textContent = item.translation;
    const ctx = item.contextSentence || "No context";
    // Highlight word in context
    const regex = new RegExp(`(${item.word})`, 'gi');
    document.getElementById('card-back-context').innerHTML = ctx.replace(regex, '<b>$1</b>');
    document.getElementById('card-back-tags').textContent = (item.tags || []).join(', ');

    // Update progress
    document.getElementById('review-progress').textContent = `${index + 1} / ${state.currentReviewList.length}`;
    const pct = ((index + 1) / state.currentReviewList.length) * 100;
    const fill = document.getElementById('progress-fill');
    if (fill) fill.style.width = `${pct}%`;
}

async function rateCard(level) {
    const item = state.currentReviewList[state.currentCardIndex];

    // Save locally to batch later, or fire and forget?
    // PRD V2: "Word Card Session: Client sends batch updates". 
    // Let's implement batching properly: accumulate in a buffer, or send individual updates for now to be safe, 
    // BUT the prompt requested batch.

    // Simplified: Send update now. But wait, "Batch Operations (for Word Card session sync)".
    // So we should collect them.
    // However, for simplicity/reliability without complex queue logic in this JS file:
    // We will just invoke batchUpdate API with single item array for now, OR accumulate and send at end.
    // Accumulating at end is risky if user closes tab.
    // Let's send immediately for V2 MVP reliability, using the batch endpoint as a single item wrapper if we want,
    // or just use batch endpoint to update multiple fields (mastery + lastSeen + timesSeen).

    const update = {
        id: item.id,
        masteryLevel: level,
        lastSeenAt: new Date().toISOString()
    };

    // Fire and forget (optimistic)
    VocabAPI.batchUpdate([update]); // Batch endpoint accepts list

    state.currentCardIndex++;
    showCard(state.currentCardIndex);
}

function finishReview() {
    alert("Session Complete!");
    // document.getElementById('btn-wc-start').style.display = 'inline-block'; // Removed
    document.getElementById('review-actions').style.display = 'none';
    document.getElementById('flashcard').classList.remove('flipped');
    document.getElementById('card-front-text').textContent = "Complete!";

    // Auto-exit or stay? User can click exit.
    // Maybe hide card?
    // document.getElementById('flashcard').style.display = 'none';
    switchView('dashboard'); // Auto-return to dashboard makes sense

    // Refresh stats
    loadDashboard();
}

function escapeHp(str) {
    if (!str) return '';
    return str.replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;")
        .replace(/"/g, "&quot;").replace(/'/g, "&#039;");
}

function getMasteryLabel(level) {
    if (!level) return "New";
    if (level === 1) return "Blurry";
    if (level === 2) return "Known";
    return level;
}

// Initialize UI
const bubble = new window.VocabBubble();
let lastSelection = null;

document.addEventListener('mouseup', (event) => {
    // Determine if click is inside our bubble
    if (bubble.host.contains(event.target)) {
        return;
    }

    const selection = window.getSelection();
    const text = selection.toString().trim();

    if (text.length > 0 && text.length < 50 && /^[a-zA-Z\s-]+$/.test(text)) {
        // Valid selection
        const range = selection.getRangeAt(0);
        const rect = range.getBoundingClientRect();

        // Calculate page coordinates
        const x = rect.left + window.scrollX;
        const y = rect.bottom + window.scrollY;

        lastSelection = {
            text,
            range: range.cloneRange()
        };

        bubble.showFAB(x, y, text, () => {
            saveSelection(text, extractContext(range));
        });
    } else {
        // Hide only if not clicking inside bubble components (handled by first check mostly, but just in case)
        // actually we want to hide if user clicks away.
        // We need to distinguish between FAB click and Outside click.
        // The bubble.showFAB installs a click handler on FAB.
        // If we reach here, text is empty or invalid. Hide.
        bubble.hide();
    }
});

// Message Listener
chrome.runtime.onMessage.addListener((request, sender, sendResponse) => {
    if (request.action === "trigger_save_context_menu") {
        // Selection might be lost if context menu was used, but usually Chrome keeps it?
        // Actually, 'selection' context menu keeps selection.
        const selection = window.getSelection();
        const text = request.word || selection.toString().trim();
        if (text) {
            const context = extractContext(selection.rangeCount > 0 ? selection.getRangeAt(0) : null);
            const rect = selection.rangeCount > 0 ? selection.getRangeAt(0).getBoundingClientRect() : { left: 0, bottom: 0, width: 0, height: 0 };

            let x = rect.left + window.scrollX;
            let y = rect.bottom + window.scrollY;

            // Fallback if coordinates are 0 (selection lost or invalid)
            if (rect.width === 0 && rect.height === 0) {
                // Center of screen
                x = window.scrollX + (window.innerWidth / 2);
                y = window.scrollY + (window.innerHeight / 2);
            }

            bubble.showLoading(x, y);
            saveSelection(text, context);
        }
    }
    if (request.action === "show_bubble") {
        // Just show loading if not already
        // This might be redundant if we handle logic here.
    }
});

function extractContext(range) {
    if (!range) return "";
    // Simple heuristic: expand to sentence boundaries.
    // This is hard to do perfectly in DOM.
    // We can try `range.commonAncestorContainer.textContent`.
    let container = range.commonAncestorContainer;
    if (container.nodeType === 3) { // Text node
        container = container.parentElement;
    }

    let text = container.textContent;
    // We want to find the sentence containing the selection.
    // For now, return the whole paragraph or a window around.
    // Truncate to 240 chars as per PRD.
    // Let's just take the textContent of the block element.
    const selectedText = range.toString();
    // Try to find selectedText in text.
    if (text.length > 240) {
        // Find index and truncate
        const idx = text.indexOf(selectedText);
        if (idx !== -1) {
            const start = Math.max(0, idx - 100);
            const end = Math.min(text.length, idx + selectedText.length + 100);
            return "..." + text.substring(start, end) + "...";
        }
        return text.substring(0, 240);
    }
    return text;
}

async function saveSelection(word, context) {
    bubble.showLoading();

    const payload = {
        word: word,
        contextSentence: context,
        url: window.location.href,
        pageTitle: document.title,
        sourceLang: "en",
        targetLang: "zh"
    };

    try {
        const response = await chrome.runtime.sendMessage({
            action: "save_vocab",
            data: payload
        });

        if (response.success) {
            bubble.showResult(response.data);
        } else {
            bubble.showError("Save failed: " + response.error);
        }
    } catch (e) {
        bubble.showError("Error: " + e.message);
    }
}

class VocabBubble {
    constructor() {
        this.host = document.createElement('div');
        this.host.style.position = 'absolute';
        this.host.style.zIndex = '2147483647';
        this.host.style.top = '0';
        this.host.style.left = '0';
        // Need to append to body but position absolutely based on "absolute" page coords
        document.body.appendChild(this.host);

        this.shadow = this.host.attachShadow({ mode: 'open' });

        // Inject Styles
        const link = document.createElement('link');
        link.setAttribute('rel', 'stylesheet');
        link.setAttribute('href', chrome.runtime.getURL('src/content/styles.css'));
        this.shadow.appendChild(link);

        this.container = document.createElement('div');
        this.container.className = 'vc-container';
        this.shadow.appendChild(this.container);

        this.currentWord = null;
    }

    showFAB(x, y, word, onClick) {
        this.currentWord = word;
        this.container.innerHTML = `
            <div class="vc-fab" title="Save & Translate">
                <svg viewBox="0 0 24 24"><path d="M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm-1 15h-4v-4h4v4zm1-4h-4v-2h4v2zm0-4h-4V7h4v2zm5 8h-4v-4h4v4zm0-6h-4V7h4v4z"/></svg>
            </div>
        `;
        this.updatePosition(x, y);

        const fab = this.container.querySelector('.vc-fab');
        fab.addEventListener('click', onClick);
        fab.addEventListener('mousedown', (e) => e.stopPropagation()); // Prevent selection clear
    }

    showLoading(x, y) {
        this.container.innerHTML = `
            <div class="vc-bubble">
                <div class="vc-loader"></div>
            </div>
        `;
        if (x && y) this.updatePosition(x, y);
    }

    showResult(data) {
        // data = VocabDto
        this.container.innerHTML = `
            <div class="vc-bubble">
                <div class="vc-header">
                    <span class="vc-word">${data.word}</span>
                </div>
                <div class="vc-translation">${data.translation}</div>
                ${data.definition ? `<div class="vc-definition">${data.definition}</div>` : ''}
                <div class="vc-controls">
                   <!-- Icons for future: Sound, Edit, Delete -->
                   <button class="vc-btn" id="vc-close">✕</button>
                </div>
            </div>
        `;

        this.container.querySelector('#vc-close').addEventListener('click', () => {
            this.hide();
        });
    }

    showError(msg) {
        this.container.innerHTML = `
            <div class="vc-bubble">
                 <div class="vc-error">${msg}</div>
            </div>
        `;
        setTimeout(() => this.hide(), 3000);
    }

    updatePosition(x, y) {
        // Simple positioning. 
        // We need to account for scrollY since 'absolute' is relative to document, not viewport.
        // Actually, if we use position: absolute on body, it uses page coordinates.
        // x, y passed here should be pageX, pageY.

        // Offset to show above/below selection
        this.container.style.left = `${x}px`;
        this.container.style.top = `${y + 10}px`;
    }

    hide() {
        this.container.innerHTML = '';
        this.currentWord = null;
    }
}

// Attach to window so content.js can access
window.VocabBubble = VocabBubble;

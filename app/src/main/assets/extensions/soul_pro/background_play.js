// Background Play Fix: Keep video/audio playing in background & prevent auto-pause on tab switch or screen off
(function() {
    try {
        let lastUserTap = 0;
        let lastBackgroundEvent = 0;

        const markTap = function() { lastUserTap = Date.now(); };
        window.addEventListener('pointerdown', markTap, true);
        window.addEventListener('touchstart', markTap, true);
        window.addEventListener('keydown', markTap, true);

        // 1. Spoof document visibility as always visible
        Object.defineProperty(document, 'hidden', { get: () => false, configurable: true });
        Object.defineProperty(document, 'webkitHidden', { get: () => false, configurable: true });
        Object.defineProperty(document, 'visibilityState', { get: () => 'visible', configurable: true });
        Object.defineProperty(document, 'webkitVisibilityState', { get: () => 'visible', configurable: true });
        document.hasFocus = function() { return true; };

        // 2. Swallow visibility / pagehide / freeze events before players hear them
        const blockHandler = function(e) {
            lastBackgroundEvent = Date.now();
            e.stopImmediatePropagation();
        };
        for (const evt of ['visibilitychange', 'webkitvisibilitychange', 'pagehide', 'freeze', 'blur']) {
            window.addEventListener(evt, blockHandler, true);
            document.addEventListener(evt, blockHandler, true);
        }

        // 3. Intercept registration of pause-on-blur / visibility listeners
        const origAddEventListener = EventTarget.prototype.addEventListener;
        EventTarget.prototype.addEventListener = function(type, listener, options) {
            if (type === 'blur' && (this === window || this === document)) {
                return;
            }
            if (type === 'visibilitychange' || type === 'webkitvisibilitychange' || type === 'pagehide' || type === 'freeze') {
                return;
            }
            return origAddEventListener.call(this, type, listener, options);
        };

        // 4. Guard against site-initiated pause() right after backgrounding without a user tap
        const origPause = HTMLMediaElement.prototype.pause;
        HTMLMediaElement.prototype.pause = function() {
            const now = Date.now();
            const recentBackground = (now - lastBackgroundEvent) < 1200;
            const recentUserTap = (now - lastUserTap) < 600;
            if (recentBackground && !recentUserTap && !this.ended) {
                return;
            }
            return origPause.apply(this, arguments);
        };
    } catch(e) {}
})();

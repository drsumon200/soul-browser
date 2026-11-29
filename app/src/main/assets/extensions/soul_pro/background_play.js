// Background Play Fix: Keep video/audio playing in background & prevent auto-pause on tab switch or screen off
(function() {
    try {
        // 1. Spoof document visibility as always visible
        Object.defineProperty(document, 'hidden', { get: () => false, configurable: true });
        Object.defineProperty(document, 'webkitHidden', { get: () => false, configurable: true });
        Object.defineProperty(document, 'visibilityState', { get: () => 'visible', configurable: true });
        Object.defineProperty(document, 'webkitVisibilityState', { get: () => 'visible', configurable: true });
        document.hasFocus = function() { return true; };

        // 2. Swallow visibility / pagehide / freeze events before players hear them
        const blockedEvents = new Set(['visibilitychange', 'webkitvisibilitychange', 'pagehide', 'freeze', 'blur']);
        const blockHandler = function(e) {
            if (e.type === 'visibilitychange' || e.type === 'webkitvisibilitychange' || e.type === 'pagehide' || e.type === 'freeze') {
                e.stopImmediatePropagation();
            }
        };
        for (const evt of ['visibilitychange', 'webkitvisibilitychange', 'pagehide', 'freeze']) {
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
    } catch(e) {}
})();

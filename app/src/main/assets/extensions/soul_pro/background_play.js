// Background Play Fix: Keep video/audio playing in background & prevent auto-pause on tab switch or screen off
(function() {
    try {
        const PORT_NAME = "soulNative";
        let bgPlayEnabled = true;
        let hasSessionOverride = false;
        let lastUserTap = 0;
        let lastBackgroundEvent = 0;

        const markTap = function() { lastUserTap = Date.now(); };
        window.addEventListener("pointerdown", markTap, true);
        window.addEventListener("touchstart", markTap, true);
        window.addEventListener("keydown", markTap, true);

        const origHiddenDesc =
            Object.getOwnPropertyDescriptor(Document.prototype, "hidden") ||
            Object.getOwnPropertyDescriptor(document, "hidden");
        const origWebkitHiddenDesc =
            Object.getOwnPropertyDescriptor(Document.prototype, "webkitHidden") ||
            Object.getOwnPropertyDescriptor(document, "webkitHidden");
        const origVisDesc =
            Object.getOwnPropertyDescriptor(Document.prototype, "visibilityState") ||
            Object.getOwnPropertyDescriptor(document, "visibilityState");
        const origWebkitVisDesc =
            Object.getOwnPropertyDescriptor(Document.prototype, "webkitVisibilityState") ||
            Object.getOwnPropertyDescriptor(document, "webkitVisibilityState");
        const origHasFocus = document.hasFocus ? document.hasFocus.bind(document) : function() { return true; };

        // 1. Spoof document visibility as always visible when background play is enabled
        Object.defineProperty(document, "hidden", {
            get: () => (bgPlayEnabled ? false : (origHiddenDesc && origHiddenDesc.get ? origHiddenDesc.get.call(document) : false)),
            configurable: true
        });
        Object.defineProperty(document, "webkitHidden", {
            get: () => (bgPlayEnabled ? false : (origWebkitHiddenDesc && origWebkitHiddenDesc.get ? origWebkitHiddenDesc.get.call(document) : false)),
            configurable: true
        });
        Object.defineProperty(document, "visibilityState", {
            get: () => (bgPlayEnabled ? "visible" : (origVisDesc && origVisDesc.get ? origVisDesc.get.call(document) : "visible")),
            configurable: true
        });
        Object.defineProperty(document, "webkitVisibilityState", {
            get: () => (bgPlayEnabled ? "visible" : (origWebkitVisDesc && origWebkitVisDesc.get ? origWebkitVisDesc.get.call(document) : "visible")),
            configurable: true
        });
        document.hasFocus = function() {
            return bgPlayEnabled ? true : origHasFocus();
        };

        // 2. Swallow visibility / pagehide / freeze / window blur events when background play is enabled
        const blockHandler = function(e) {
            if (!bgPlayEnabled) return;
            if (e.type === "blur" && e.target !== window && e.target !== document) return;
            lastBackgroundEvent = Date.now();
            e.stopImmediatePropagation();
        };
        for (const evt of ["visibilitychange", "webkitvisibilitychange", "pagehide", "freeze", "blur"]) {
            window.addEventListener(evt, blockHandler, true);
            document.addEventListener(evt, blockHandler, true);
        }

        // 3. Guard against site-initiated pause() right after backgrounding without a user tap
        const origPause = HTMLMediaElement.prototype.pause;
        HTMLMediaElement.prototype.pause = function() {
            if (bgPlayEnabled) {
                const now = Date.now();
                const recentBackground = (now - lastBackgroundEvent) < 1200;
                const recentUserTap = (now - lastUserTap) < 600;
                if (recentBackground && !recentUserTap && !this.ended) {
                    return;
                }
            }
            return origPause.apply(this, arguments);
        };

        function setEnabled(enabled) {
            bgPlayEnabled = !!enabled;
        }
        window.__soulSetBackgroundPlay = setEnabled;

        function handleMsg(msg) {
            if (!msg || typeof msg !== "object") return;
            if (msg.action === "set_background_play" || msg.type === "soul_background_play") {
                hasSessionOverride = true;
                setEnabled(!!msg.enabled);
            } else if (msg.action === "config_update" || msg.type === "soul_config") {
                if (msg.action === "config_update" || msg.resetOverride) hasSessionOverride = false;
                if (!hasSessionOverride && typeof msg.backgroundPlay === "boolean") {
                    setEnabled(msg.backgroundPlay);
                }
            }
        }

        if (typeof browser !== "undefined" && browser.runtime) {
            if (browser.runtime.onMessage) {
                browser.runtime.onMessage.addListener((msg) => { handleMsg(msg); });
            }
            try {
                const port = browser.runtime.connectNative(PORT_NAME);
                if (port && port.onMessage) {
                    port.onMessage.addListener((msg) => { handleMsg(msg); });
                }
            } catch (e) {}
            try {
                browser.runtime.sendNativeMessage(PORT_NAME, { action: "get_config" })
                    .then((cfg) => {
                        if (cfg && typeof cfg.backgroundPlay === "boolean") {
                            if (cfg.bgPlaySessionOverride) hasSessionOverride = true;
                            if (!hasSessionOverride || cfg.bgPlaySessionOverride) {
                                setEnabled(cfg.backgroundPlay);
                            }
                        }
                    })
                    .catch(() => {});
            } catch (e) {}
            try {
                browser.runtime.sendMessage({ type: "get_soul_config" })
                    .then((cfg) => {
                        if (!hasSessionOverride && cfg && typeof cfg.backgroundPlay === "boolean") {
                            setEnabled(cfg.backgroundPlay);
                        }
                    })
                    .catch(() => {});
            } catch (e) {}
        }
    } catch (e) {}
})();

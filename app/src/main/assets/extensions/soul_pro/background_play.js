// Background Play Fix: Keep video/audio playing in background & prevent auto-pause on tab switch or screen off
(function() {
    try {
        const PORT_NAME = "soulNative";
        let bgPlayEnabled = true;
        let hasSessionOverride = false;
        let lastUserTap = 0;
        let lastBackgroundEvent = 0;
        let isMediaPlaying = false;
        const playingMedia = new WeakSet();
        const activeMediaElements = new Set();

        const USER_TAP_GRACE_MS = 700;

        const isMediaEl = function(el) {
            return !!el && (el instanceof HTMLMediaElement || el.tagName === "VIDEO" || el.tagName === "AUDIO");
        };

        const addPlayingMedia = function(el) {
            if (!el) return;
            playingMedia.add(el);
            try { if (el.wrappedJSObject) playingMedia.add(el.wrappedJSObject); } catch (e) {}
            activeMediaElements.add(el);
            isMediaPlaying = true;
        };

        const deletePlayingMedia = function(el) {
            if (!el) return;
            playingMedia.delete(el);
            try { if (el.wrappedJSObject) playingMedia.delete(el.wrappedJSObject); } catch (e) {}
            activeMediaElements.delete(el);
        };

        const hasPlayingMedia = function(el) {
            if (!el) return false;
            if (playingMedia.has(el)) return true;
            try { return !!(el.wrappedJSObject && playingMedia.has(el.wrappedJSObject)); } catch (e) { return false; }
        };

        const hasRecentUserTap = function() {
            return (Date.now() - lastUserTap) <= USER_TAP_GRACE_MS;
        };

        const refreshIsMediaPlaying = function() {
            for (const el of Array.from(activeMediaElements)) {
                if (!el || !el.isConnected || el.ended || !hasPlayingMedia(el)) {
                    activeMediaElements.delete(el);
                }
            }
            isMediaPlaying = activeMediaElements.size > 0;
        };

        const markTap = function() { lastUserTap = Date.now(); };
        window.addEventListener("pointerdown", markTap, true);
        window.addEventListener("touchstart", markTap, true);
        window.addEventListener("click", markTap, true);
        window.addEventListener("keydown", markTap, true);

        const scheduleResumeCheck = function(targetEl) {
            setTimeout(() => {
                if (!bgPlayEnabled || hasRecentUserTap()) return;
                const candidates = new Set();
                if (targetEl && isMediaEl(targetEl)) candidates.add(targetEl);
                for (const el of activeMediaElements) candidates.add(el);
                document.querySelectorAll("video, audio").forEach((el) => {
                    if (hasPlayingMedia(el)) candidates.add(el);
                });
                for (const el of candidates) {
                    if (el && hasPlayingMedia(el) && el.paused && !el.ended) {
                        try {
                            const p = el.play();
                            if (p && typeof p.catch === "function") p.catch(() => {});
                        } catch (e) {}
                    }
                }
            }, 120);
        };

        document.addEventListener("play", function(e) {
            const el = e && e.target;
            if (!isMediaEl(el)) return;
            addPlayingMedia(el);
        }, true);

        document.addEventListener("playing", function(e) {
            const el = e && e.target;
            if (!isMediaEl(el)) return;
            addPlayingMedia(el);
        }, true);

        document.addEventListener("pause", function(e) {
            const el = e && e.target;
            if (!isMediaEl(el)) return;
            if (!bgPlayEnabled || hasRecentUserTap() || el.ended) {
                deletePlayingMedia(el);
                refreshIsMediaPlaying();
                return;
            }
            // Engine or page paused active media without a user tap right after backgrounding
            if (hasPlayingMedia(el)) {
                scheduleResumeCheck(el);
            }
        }, true);

        document.addEventListener("ended", function(e) {
            const el = e && e.target;
            if (!isMediaEl(el)) return;
            deletePlayingMedia(el);
            refreshIsMediaPlaying();
        }, true);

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

        const getHidden = () => (bgPlayEnabled ? false : (origHiddenDesc && origHiddenDesc.get ? origHiddenDesc.get.call(document) : false));
        const getWebkitHidden = () => (bgPlayEnabled ? false : (origWebkitHiddenDesc && origWebkitHiddenDesc.get ? origWebkitHiddenDesc.get.call(document) : false));
        const getVisState = () => (bgPlayEnabled ? "visible" : (origVisDesc && origVisDesc.get ? origVisDesc.get.call(document) : "visible"));
        const getWebkitVisState = () => (bgPlayEnabled ? "visible" : (origWebkitVisDesc && origWebkitVisDesc.get ? origWebkitVisDesc.get.call(document) : "visible"));
        const getHasFocus = () => (bgPlayEnabled ? true : origHasFocus());

        // 1. Spoof document visibility as always visible when background play is enabled
        Object.defineProperty(document, "hidden", { get: getHidden, configurable: true });
        Object.defineProperty(document, "webkitHidden", { get: getWebkitHidden, configurable: true });
        Object.defineProperty(document, "visibilityState", { get: getVisState, configurable: true });
        Object.defineProperty(document, "webkitVisibilityState", { get: getWebkitVisState, configurable: true });
        document.hasFocus = getHasFocus;

        // Also expose visibility spoofing to page JS world in GeckoView content scripts
        try {
            const pageDoc = document.wrappedJSObject;
            const pageWin = window.wrappedJSObject;
            if (pageDoc && pageWin && typeof exportFunction === "function") {
                const defPageGetter = (prop, fn) => {
                    try {
                        Object.defineProperty(pageDoc, prop, {
                            get: exportFunction(fn, pageWin),
                            configurable: true
                        });
                    } catch (e) {}
                };
                defPageGetter("hidden", getHidden);
                defPageGetter("webkitHidden", getWebkitHidden);
                defPageGetter("visibilityState", getVisState);
                defPageGetter("webkitVisibilityState", getWebkitVisState);
                try {
                    exportFunction(getHasFocus, pageDoc, { defineAs: "hasFocus" });
                } catch (e) {}
            }
        } catch (e) {}

        // 2. Swallow visibility / pagehide / freeze / window blur events when background play is enabled
        const blockHandler = function(e) {
            if (!bgPlayEnabled) return;
            if (e.type === "blur" && e.target !== window && e.target !== document) return;
            lastBackgroundEvent = Date.now();
            e.stopImmediatePropagation();
            if (isMediaPlaying || activeMediaElements.size > 0) {
                scheduleResumeCheck(null);
            }
        };
        for (const evt of ["visibilitychange", "webkitvisibilitychange", "pagehide", "freeze", "blur"]) {
            window.addEventListener(evt, blockHandler, true);
            document.addEventListener(evt, blockHandler, true);
        }

        // 3. Guard against programmatic pause() without a recent user tap
        const shouldBlockPause = function(el) {
            if (!bgPlayEnabled || !el || el.ended) return false;
            if (hasRecentUserTap()) {
                deletePlayingMedia(el);
                refreshIsMediaPlaying();
                return false;
            }
            const recentBackground = (Date.now() - lastBackgroundEvent) < 2000;
            return hasPlayingMedia(el) || isMediaPlaying || !el.paused || recentBackground;
        };

        const origPause = HTMLMediaElement.prototype.pause;
        HTMLMediaElement.prototype.pause = function() {
            if (shouldBlockPause(this)) {
                return;
            }
            return origPause.apply(this, arguments);
        };

        try {
            const pageWin = window.wrappedJSObject;
            const pageMediaProto = pageWin && pageWin.HTMLMediaElement && pageWin.HTMLMediaElement.prototype;
            if (pageMediaProto && typeof exportFunction === "function") {
                const pageOrigPause = pageMediaProto.pause;
                exportFunction(function() {
                    if (shouldBlockPause(this)) {
                        return;
                    }
                    return pageOrigPause.call(this);
                }, pageMediaProto, { defineAs: "pause" });
            }
        } catch (e) {}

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

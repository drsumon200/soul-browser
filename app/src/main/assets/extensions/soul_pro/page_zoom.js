(() => {
    const PORT_NAME = "soulNative";
    let currentZoomPercent = 100;
    let hasSessionOverride = false;

    function clampPercent(raw) {
        const num = Number(raw);
        if (!Number.isFinite(num)) return 100;
        return Math.min(175, Math.max(75, Math.round(num)));
    }

    function applyStyle() {
        const root = document.documentElement;
        if (!root) return;
        root.style.zoom = currentZoomPercent === 100 ? "" : String(currentZoomPercent / 100);
    }

    function apply(percent) {
        currentZoomPercent = clampPercent(percent);
        applyStyle();
    }

    window.__soulApplyTextZoom = apply;

    document.addEventListener("DOMContentLoaded", () => {
        if (currentZoomPercent !== 100) applyStyle();
    });

    function handleMsg(msg) {
        if (!msg || typeof msg !== "object") return;
        if (msg.action === "set_text_zoom" || msg.type === "soul_text_zoom") {
            hasSessionOverride = true;
            apply(msg.percent);
        } else if (msg.action === "config_update" || msg.type === "soul_config") {
            if (msg.action === "config_update" || msg.resetOverride) hasSessionOverride = false;
            if (!hasSessionOverride && typeof msg.textZoomPercent === "number") {
                apply(msg.textZoomPercent);
            }
        }
    }

    try {
        if (typeof browser !== "undefined" && browser.runtime) {
            if (browser.runtime.onMessage) {
                browser.runtime.onMessage.addListener((msg) => {
                    handleMsg(msg);
                });
            }
            try {
                const port = browser.runtime.connectNative(PORT_NAME);
                if (port && port.onMessage) {
                    port.onMessage.addListener((msg) => {
                        handleMsg(msg);
                    });
                }
            } catch (e) {}
            try {
                browser.runtime.sendNativeMessage(PORT_NAME, { action: "get_config" })
                    .then((cfg) => {
                        if (cfg && typeof cfg.textZoomPercent === "number") {
                            if (cfg.textZoomSessionOverride) hasSessionOverride = true;
                            if (!hasSessionOverride || cfg.textZoomSessionOverride) {
                                apply(cfg.textZoomPercent);
                            }
                        }
                    })
                    .catch(() => {});
            } catch (e) {}
            try {
                browser.runtime.sendMessage({ type: "get_soul_config" })
                    .then((cfg) => {
                        if (!hasSessionOverride && cfg && typeof cfg.textZoomPercent === "number") {
                            apply(cfg.textZoomPercent);
                        }
                    })
                    .catch(() => {});
            } catch (e) {}
        }
    } catch (e) {}
})();

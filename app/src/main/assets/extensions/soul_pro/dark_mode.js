(() => {
    const ID = "__soul_forced_dark_style";
    const PORT_NAME = "soulNative";
    let currentEnabled = false;
    let hasSessionOverride = false;

    function attachStyle() {
        const old = document.getElementById(ID);
        if (!currentEnabled) {
            if (old) old.remove();
            return;
        }
        if (old) return;
        const target = document.head || document.documentElement;
        if (!target) return;
        const s = document.createElement("style");
        s.id = ID;
        s.textContent =
            "html{filter:invert(90%) hue-rotate(180deg)!important;background:#101116!important}" +
            "img,video,canvas,iframe,svg:not(svg svg){filter:invert(100%) hue-rotate(180deg)!important}";
        target.appendChild(s);
    }

    function apply(enabled) {
        currentEnabled = !!enabled;
        attachStyle();
    }

    window.__soulApplyDarkMode = apply;

    document.addEventListener("DOMContentLoaded", () => {
        if (currentEnabled) attachStyle();
    });

    function handleNativeMsg(msg) {
        if (!msg || typeof msg !== "object") return;
        if (msg.action === "set_dark_mode" || msg.type === "soul_dark_mode") {
            hasSessionOverride = true;
            apply(!!msg.enabled);
        } else if (msg.action === "config_update" || msg.type === "soul_config") {
            if (msg.action === "config_update" || msg.resetOverride) hasSessionOverride = false;
            if (!hasSessionOverride && typeof msg.darkMode === "boolean") {
                apply(msg.darkMode);
            }
        }
    }

    try {
        if (typeof browser !== "undefined" && browser.runtime) {
            if (browser.runtime.onMessage) {
                browser.runtime.onMessage.addListener((msg) => {
                    handleNativeMsg(msg);
                });
            }
            try {
                const port = browser.runtime.connectNative(PORT_NAME);
                if (port && port.onMessage) {
                    port.onMessage.addListener((msg) => {
                        handleNativeMsg(msg);
                    });
                }
            } catch (e) {}
            try {
                browser.runtime.sendNativeMessage(PORT_NAME, { action: "get_config" })
                    .then((cfg) => {
                        if (cfg && typeof cfg.darkMode === "boolean") {
                            if (cfg.darkSessionOverride) hasSessionOverride = true;
                            if (!hasSessionOverride || cfg.darkSessionOverride) {
                                apply(cfg.darkMode);
                            }
                        }
                    })
                    .catch(() => {});
            } catch (e) {}
            try {
                browser.runtime.sendMessage({ type: "get_soul_config" })
                    .then((cfg) => {
                        if (!hasSessionOverride && cfg && typeof cfg.darkMode === "boolean") {
                            apply(cfg.darkMode);
                        }
                    })
                    .catch(() => {});
            } catch (e) {}
        }
    } catch (e) {}
})();

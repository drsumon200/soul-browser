(() => {
    const PORT_NAME = "soulNative";
    let config = { darkMode: false, backgroundPlay: true };
    let port = null;
    let reconnectDelayMs = 400;
    let reconnectAttempts = 0;

    function pushToTabs(msg, activeOnly) {
        try {
            const query = activeOnly ? { active: true } : {};
            browser.tabs.query(query).then((tabs) => {
                for (const tab of tabs) {
                    if (tab && tab.id != null) {
                        browser.tabs.sendMessage(tab.id, msg).catch(() => {});
                    }
                }
            }).catch(() => {});
        } catch (e) {}
    }

    function applyIncomingMessage(msg) {
        if (!msg || typeof msg !== "object") return;
        reconnectAttempts = 0;
        if (msg.action === "config_update") {
            if (typeof msg.darkMode === "boolean") config.darkMode = msg.darkMode;
            if (typeof msg.backgroundPlay === "boolean") config.backgroundPlay = msg.backgroundPlay;
            pushToTabs({
                type: "soul_config",
                darkMode: config.darkMode,
                backgroundPlay: config.backgroundPlay,
                resetOverride: true
            }, false);
        } else if (msg.action === "set_dark_mode") {
            pushToTabs({ type: "soul_dark_mode", enabled: !!msg.enabled }, true);
        } else if (msg.action === "set_background_play") {
            const enabled = !!msg.enabled;
            config.backgroundPlay = enabled;
            pushToTabs({ type: "soul_background_play", enabled }, false);
        }
    }

    function scheduleReconnect() {
        if (reconnectAttempts >= 12) return;
        reconnectAttempts++;
        setTimeout(connectNativePort, reconnectDelayMs);
        reconnectDelayMs = Math.min(reconnectDelayMs * 2, 5000);
    }

    function connectNativePort() {
        try {
            port = browser.runtime.connectNative(PORT_NAME);
            reconnectDelayMs = 400;
            port.onMessage.addListener((msg) => {
                applyIncomingMessage(msg);
            });
            port.onDisconnect.addListener(() => {
                port = null;
                scheduleReconnect();
            });
        } catch (e) {
            port = null;
            scheduleReconnect();
        }
    }

    browser.runtime.onMessage.addListener((msg) => {
        if (!msg || msg.type !== "get_soul_config") return undefined;
        return browser.runtime.sendNativeMessage(PORT_NAME, { action: "get_config" })
            .then((nativeCfg) => {
                if (nativeCfg && typeof nativeCfg === "object") {
                    if (typeof nativeCfg.darkMode === "boolean") config.darkMode = nativeCfg.darkMode;
                    if (typeof nativeCfg.backgroundPlay === "boolean") config.backgroundPlay = nativeCfg.backgroundPlay;
                }
                return { darkMode: config.darkMode, backgroundPlay: config.backgroundPlay };
            })
            .catch(() => ({ darkMode: config.darkMode, backgroundPlay: config.backgroundPlay }));
    });

    connectNativePort();
})();

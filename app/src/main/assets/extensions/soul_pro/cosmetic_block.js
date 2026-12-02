(() => {
    const ID = "__soul_cosmetic_block_style";
    const selectors = [
        ".adsbygoogle", "ins.adsbygoogle", "[id^='google_ads_']", "[id^='div-gpt-ad']",
        ".taboola-container", "#taboola-below-article-thumbnails", ".outbrain-widget",
        ".OUTBRAIN", "[data-ad-slot]", ".sponsored-banner", ".cookie-consent-banner",
        "#onetrust-banner-sdk", ".qc-cmp2-container"
    ];

    function inject() {
        if (document.getElementById(ID)) return;
        const target = document.head || document.documentElement;
        if (!target) return;
        const style = document.createElement("style");
        style.id = ID;
        style.textContent = selectors.join(",") + "{display:none!important;visibility:hidden!important}";
        target.appendChild(style);
    }

    inject();
    document.addEventListener("DOMContentLoaded", inject, { once: true });
})();

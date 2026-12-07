() => {
    const clean = (text) => (text || "").replace(/\s+/g, " ").trim();
    const shared = "header, footer, .govuk-header, .govuk-service-navigation, .govuk-footer";
    const main = document.querySelector("main");
    const links = [];
    document.querySelectorAll("a[href]").forEach((link) => {
        const inMain = main && main.contains(link);
        const inShared = !inMain && link.closest(shared);
        if (!inMain && !inShared) return;
        links.push({ href: link.href, text: clean(link.textContent), shared: Boolean(inShared) });
    });
    const tabs = Array.from(document.querySelectorAll(".govuk-tabs__list a.govuk-tabs__tab")).map((tab) => ({
        id: (tab.getAttribute("href") || "").replace(/^#/, ""),
        text: clean(tab.textContent),
    }));
    return JSON.stringify({ title: clean((document.querySelector("h1") || {}).textContent) || clean(document.title), links, tabs });
}

const state = {
    token: localStorage.getItem("mandateIqToken") || "",
    selectedClientId: localStorage.getItem("mandateIqSelectedClientId") || "",
    clients: [],
    target: {},
    savedTarget: null,
    targetCheck: { seq: 0, status: "idle", notes: [], message: "" }
};

const colors = {
    GLOBAL_EQUITY: "#3B82F6",
    GCC_EQUITY: "#06B6D4",
    BONDS: "#34D399",
    CASH: "rgba(241, 245, 249, 0.20)",
    ALTERNATIVES: "#FBBF24",
    REAL_ESTATE: "#8B5CF6"
};

const defaultTarget = [
    ["GLOBAL_EQUITY", 45],
    ["GCC_EQUITY", 15],
    ["BONDS", 20],
    ["CASH", 10],
    ["ALTERNATIVES", 5],
    ["REAL_ESTATE", 5]
];

const assetOrder = defaultTarget.map(([assetClass]) => assetClass);

// Model portfolios that satisfy AllocationSuitabilityService for each risk category.
const modelPortfolios = {
    CONSERVATIVE: { GLOBAL_EQUITY: 20, GCC_EQUITY: 10, BONDS: 45, CASH: 15, ALTERNATIVES: 5, REAL_ESTATE: 5 },
    BALANCED: { GLOBAL_EQUITY: 35, GCC_EQUITY: 15, BONDS: 30, CASH: 10, ALTERNATIVES: 5, REAL_ESTATE: 5 },
    GROWTH: { GLOBAL_EQUITY: 45, GCC_EQUITY: 15, BONDS: 20, CASH: 5, ALTERNATIVES: 10, REAL_ESTATE: 5 },
    AGGRESSIVE: Object.fromEntries(defaultTarget)
};

const sampleHoldings = [
    { symbol: "VT", name: "Vanguard Total World Stock ETF", assetClass: "GLOBAL_EQUITY", marketValue: 50000, currency: "USD" },
    { symbol: "DFMGI", name: "Dubai Financial Market Index Fund", assetClass: "GCC_EQUITY", marketValue: 10000, currency: "USD" },
    { symbol: "BND", name: "Total Bond Market ETF", assetClass: "BONDS", marketValue: 25000, currency: "USD" },
    { symbol: "CASH", name: "Cash Sweep", assetClass: "CASH", marketValue: 15000, currency: "USD" }
];

const $ = (id) => document.getElementById(id);

function escapeHtml(value) {
    return String(value ?? "")
        .replaceAll("&", "&amp;")
        .replaceAll("<", "&lt;")
        .replaceAll(">", "&gt;")
        .replaceAll("\"", "&quot;")
        .replaceAll("'", "&#39;");
}

function classToken(value) {
    return String(value ?? "").toLowerCase().replace(/[^a-z0-9_-]/g, "");
}

function boundedPercent(value) {
    const number = Number(value || 0);
    if (!Number.isFinite(number)) {
        return 0;
    }
    return Math.max(0, Math.min(100, number));
}

function colorFor(assetClass) {
    return colors[assetClass] || "var(--text-muted)";
}

const demoClient = {
    name: "Aisha Rahman",
    email: "aisha@example.com",
    country: "United Arab Emirates",
    age: 42,
    investmentHorizon: "LONG",
    liquidityNeeds: "MEDIUM",
    incomeStability: "HIGH",
    riskTolerance: "HIGH",
    investmentObjective: "CAPITAL_GROWTH"
};

function money(value) {
    return Number(value || 0).toLocaleString(undefined, {
        style: "currency",
        currency: "USD",
        maximumFractionDigits: 0
    });
}

function pct(value) {
    return `${Number(value || 0).toFixed(2)}%`;
}

function formatLabel(value) {
    if (!value) {
        return "-";
    }
    return String(value)
        .toLowerCase()
        .split("_")
        .map((word) => {
            const upper = word.toUpperCase();
            if (upper === "GCC" || upper === "ETF" || upper === "USD") {
                return upper;
            }
            return word.charAt(0).toUpperCase() + word.slice(1);
        })
        .join(" ");
}

function formatRecommendationText(text) {
    let output = text || "";
    Object.keys(colors).forEach((assetClass) => {
        output = output.replaceAll(assetClass, formatLabel(assetClass));
    });
    return output;
}

function uniqueClients(clients) {
    const byEmail = new Map();
    clients.forEach((client) => {
        const key = client.email?.toLowerCase() || client.id;
        const existing = byEmail.get(key);
        if (!existing || Number(client.riskScore || 0) > Number(existing.riskScore || 0)) {
            byEmail.set(key, client);
        }
    });
    return [...byEmail.values()].sort((a, b) => a.name.localeCompare(b.name));
}

function notice(message, type = "success") {
    const box = $("notice");
    box.textContent = message;
    box.className = `status-badge ${type === "error" ? "error" : ""}`;
}

function clearNotice() {
    $("notice").className = "status-badge";
    $("notice").textContent = "Risk scoring updates on creation";
}

function relativeTime(isoString) {
    if (!isoString) {
        return "none";
    }
    const seconds = Math.max(0, Math.round((Date.now() - new Date(isoString).getTime()) / 1000));
    if (seconds < 60) {
        return "just now";
    }
    const units = [["d", 86400], ["h", 3600], ["m", 60]];
    const [unit, size] = units.find(([, unitSeconds]) => seconds >= unitSeconds);
    return `${Math.floor(seconds / size)}${unit} ago`;
}

function compactMoney(value) {
    return Number(value || 0).toLocaleString(undefined, {
        style: "currency",
        currency: "USD",
        notation: "compact",
        maximumFractionDigits: 1
    });
}

function renderSummary(summary) {
    const strip = $("bookSummary");
    if (!summary) {
        strip.innerHTML = `<span class="ticker-empty">${state.token ? "Book summary unavailable" : "Log in to see your book"}</span>`;
        return;
    }
    const countTone = (count) => (count > 0 ? "negative" : "positive");
    const items = [
        ["AUM", compactMoney(summary.totalAssetsUnderManagement), "", "Total market value of all client holdings"],
        ["CLIENTS", `${summary.clientCount}`, "", `${summary.fundedClientCount} funded`],
        ["OUTSIDE BAND", `${summary.clientsOutsideDriftBand}`, countTone(summary.clientsOutsideDriftBand),
            `Funded clients drifted more than ${Number(summary.driftThresholdPercentage)}% from target in any asset class`],
        ["UNSUITABLE", `${summary.clientsWithUnsuitableTarget}`, countTone(summary.clientsWithUnsuitableTarget),
            "Saved targets that no longer pass the client's risk category"],
        ["NO TARGET", `${summary.clientsWithoutTarget}`, summary.clientsWithoutTarget > 0 ? "warning-text" : "positive",
            "Clients without a saved target allocation"],
        ["LAST ACTIVITY", relativeTime(summary.lastActivityAt), "",
            summary.lastActivityType ? formatLabel(summary.lastActivityType) : "No activity yet"]
    ];
    strip.innerHTML = items.map(([label, value, tone, title]) => `
        <span title="${escapeHtml(title)}">${label} <strong class="${tone}">${escapeHtml(value)}</strong></span>
    `).join("");
}

async function loadSummary() {
    if (!state.token) {
        renderSummary(null);
        return;
    }
    try {
        renderSummary(await request("/api/v1/advisor/summary"));
    } catch {
        renderSummary(null);
    }
}

function updateTimestamp() {
    $("lastUpdated").textContent = `Last updated ${new Date().toLocaleTimeString([], { hour: "2-digit", minute: "2-digit" })}`;
}

async function request(path, options = {}) {
    const headers = { "Content-Type": "application/json", ...(options.headers || {}) };
    if (state.token) {
        headers.Authorization = `Bearer ${state.token}`;
    }

    const response = await fetch(path, { ...options, headers });
    const text = await response.text();
    let data = null;
    if (text) {
        try {
            data = JSON.parse(text);
        } catch {
            data = null;
        }
    }

    if (response.status === 401 && state.token && !path.startsWith("/api/v1/auth/")) {
        expireSession();
        throw new Error("Your session expired. Log in again to continue.");
    }

    if (!response.ok) {
        throw new Error(data?.messages?.join(" ") || `Request failed with ${response.status} ${response.statusText}`.trim());
    }

    return data;
}

function expireSession() {
    state.token = "";
    localStorage.removeItem("mandateIqToken");
    syncSession();
}

async function safely(action, button) {
    if (button?.disabled) {
        return;
    }
    if (button) {
        button.disabled = true;
        button.classList.add("is-busy");
        button.setAttribute("aria-busy", "true");
    }
    try {
        clearNotice();
        await action();
    } catch (error) {
        notice(error.message, "error");
    } finally {
        if (button) {
            button.disabled = false;
            button.classList.remove("is-busy");
            button.removeAttribute("aria-busy");
            if (button.id === "saveTargetBtn") {
                updateTargetSummary();
            }
        }
    }
}

function syncSession() {
    if (!state.token) {
        renderSummary(null);
    }
    $("sessionState").textContent = state.token ? "Online" : "Offline";
    $("sessionState").classList.toggle("offline", !state.token);
}

function currentPage() {
    const page = window.location.hash.replace("#", "");
    return ["profile", "overview", "drift", "trades", "activity"].includes(page) ? page : "overview";
}

function route() {
    const activePage = currentPage();
    document.querySelectorAll(".page").forEach((page) => {
        page.classList.toggle("active", page.id === `page-${activePage}`);
    });
    document.querySelectorAll(".page-tabs a").forEach((tab) => {
        tab.classList.toggle("active", tab.dataset.page === activePage);
    });
    if (!window.location.hash) {
        history.replaceState(null, "", "#overview");
    }
    if (activePage === "activity" && state.token) {
        safely(loadActivity);
    }
}

async function login() {
    const data = await request("/api/v1/auth/login", {
        method: "POST",
        body: JSON.stringify({ email: $("email").value, password: $("password").value })
    });
    state.token = data.token;
    localStorage.setItem("mandateIqToken", state.token);
    syncSession();
    notice(`Signed in as ${data.email}`);
    await loadEverything();
}

async function register() {
    const data = await request("/api/v1/auth/register", {
        method: "POST",
        body: JSON.stringify({ name: "Dashboard Advisor", email: $("email").value, password: $("password").value })
    });
    state.token = data.token;
    localStorage.setItem("mandateIqToken", state.token);
    syncSession();
    notice(`Registered ${data.email}`);
    await loadEverything();
}

function logout() {
    state.token = "";
    state.selectedClientId = "";
    state.clients = [];
    localStorage.removeItem("mandateIqToken");
    localStorage.removeItem("mandateIqSelectedClientId");
    syncSession();
    renderClients([]);
    renderClient(null);
    notice("Session cleared");
}

function clientPayload() {
    return {
        name: $("clientName").value,
        email: $("clientEmail").value,
        country: $("clientCountry").value,
        age: Number($("clientAge").value),
        investmentHorizon: $("investmentHorizon").value,
        liquidityNeeds: $("liquidityNeeds").value,
        incomeStability: $("incomeStability").value,
        riskTolerance: $("riskTolerance").value,
        investmentObjective: $("investmentObjective").value
    };
}

async function createClient() {
    const client = await request("/api/v1/clients", {
        method: "POST",
        body: JSON.stringify(clientPayload())
    });
    state.selectedClientId = client.id;
    localStorage.setItem("mandateIqSelectedClientId", client.id);
    notice(`Created ${client.name}`);
    await loadClients();
    loadSummary();
    updateTimestamp();
}

async function loadClients() {
    const clients = await request("/api/v1/clients");
    state.clients = uniqueClients(clients);
    if (!state.selectedClientId && clients.length) {
        state.selectedClientId = state.clients[0].id;
        localStorage.setItem("mandateIqSelectedClientId", state.selectedClientId);
    }
    if (!state.clients.some((client) => client.id === state.selectedClientId) && state.clients.length) {
        state.selectedClientId = state.clients[0].id;
        localStorage.setItem("mandateIqSelectedClientId", state.selectedClientId);
    }
    renderClients(state.clients);
    renderClient(state.clients.find((client) => client.id === state.selectedClientId) || null);
    updateTimestamp();
}

function renderClients(clients) {
    const list = $("clientList");
    if (!clients.length) {
        list.className = "client-list muted";
        list.textContent = "No clients yet";
        return;
    }

    list.className = "client-list";
    list.innerHTML = clients.map((client) => `
        <div class="client-card ${client.id === state.selectedClientId ? "active" : ""}" data-client-id="${escapeHtml(client.id)}" tabindex="0">
            <strong>${escapeHtml(client.name)}</strong>
            <span>${escapeHtml(client.id.slice(0, 8).toUpperCase())} / ${escapeHtml(formatLabel(client.riskCategory))}</span>
        </div>
    `).join("");

    list.querySelectorAll(".client-card").forEach((tile) => {
        tile.addEventListener("click", () => safely(async () => {
            state.selectedClientId = tile.dataset.clientId;
            localStorage.setItem("mandateIqSelectedClientId", state.selectedClientId);
            renderClients(state.clients);
            renderClient(state.clients.find((client) => client.id === state.selectedClientId));
            await loadClientData();
        }));
    });
}

function setFieldValue(id, value) {
    const field = $(id);
    if (field) {
        field.value = value ?? "";
    }
}

function populateProfileFields(client) {
    if (!client) {
        setFieldValue("clientName", "");
        setFieldValue("clientEmail", "");
        setFieldValue("clientCountry", "");
        setFieldValue("clientAge", "");
        setFieldValue("investmentHorizon", "LONG");
        setFieldValue("liquidityNeeds", "MEDIUM");
        setFieldValue("incomeStability", "HIGH");
        setFieldValue("riskTolerance", "HIGH");
        setFieldValue("investmentObjective", "CAPITAL_GROWTH");
        return;
    }
    setFieldValue("clientName", client.name);
    setFieldValue("clientEmail", client.email);
    setFieldValue("clientCountry", client.country);
    setFieldValue("clientAge", client.age);
    setFieldValue("investmentHorizon", client.investmentHorizon);
    setFieldValue("liquidityNeeds", client.liquidityNeeds);
    setFieldValue("incomeStability", client.incomeStability);
    setFieldValue("riskTolerance", client.riskTolerance);
    setFieldValue("investmentObjective", client.investmentObjective);
}

function renderClient(client) {
    $("pageTitle").textContent = client ? client.name : "Select or create a client";
    $("selectedClientName").textContent = client?.name || "No client selected";
    $("riskCategory").textContent = client ? formatLabel(client.riskCategory) : "-";
    $("riskScore").textContent = client?.riskScore ?? "-";
    $("clientCountryBadge").textContent = client?.country || "No country";
    $("breadcrumbClient").textContent = client?.name || "No Client";
    $("profileClientName").textContent = client?.name || "No client selected";
    $("profileRiskCategory").textContent = client ? formatLabel(client.riskCategory) : "-";
    $("profileRiskScore").textContent = client?.riskScore ?? "-";
    $("riskMeterFill").style.width = client ? `${Math.min((client.riskScore / 30) * 100, 100)}%` : "0%";
    populateProfileFields(client);
    if (!client) {
        setTarget(Object.fromEntries(defaultTarget), null);
    } else {
        updateTargetSummary();
    }
}

function selectedClientId() {
    if (!state.selectedClientId) {
        throw new Error("Create or select a client first.");
    }
    return state.selectedClientId;
}

function selectedClient() {
    return state.clients.find((client) => client.id === state.selectedClientId) || null;
}

function modelFor(riskCategory) {
    return { ...(modelPortfolios[riskCategory] || modelPortfolios.BALANCED) };
}

function normalizedTarget(map) {
    return Object.fromEntries(assetOrder.map((assetClass) => [assetClass, Number(map?.[assetClass] || 0)]));
}

function hundredths(value) {
    return Math.round(Number(value || 0) * 100);
}

function targetTotalHundredths() {
    return assetOrder.reduce((sum, assetClass) => sum + hundredths(state.target[assetClass]), 0);
}

function targetIsDirty() {
    if (!state.savedTarget) {
        return true;
    }
    return assetOrder.some((assetClass) => hundredths(state.target[assetClass]) !== hundredths(state.savedTarget[assetClass]));
}

function targetPayload() {
    return {
        allocations: assetOrder.map((assetClass) => ({ assetClass, percentage: Number(state.target[assetClass] || 0) }))
    };
}

function setTarget(map, savedMap) {
    state.target = normalizedTarget(map);
    state.savedTarget = savedMap ? normalizedTarget(savedMap) : null;
    renderTargetEditor();
    scheduleTargetCheck();
}

function renderTargetEditor() {
    $("targetAllocation").innerHTML = assetOrder.map((assetClass) => {
        const label = escapeHtml(formatLabel(assetClass));
        const value = Number(state.target[assetClass] || 0);
        return `
            <div class="allocation-row editable" data-asset="${assetClass}">
                <label class="asset-label" for="target-${assetClass}">
                    <span class="swatch" style="background:${colorFor(assetClass)}"></span>${label}
                </label>
                <input class="target-range" type="range" min="0" max="100" step="1" value="${value}"
                       data-target-range="${assetClass}" aria-label="${label} target percentage"
                       style="accent-color:${colorFor(assetClass)}">
                <div class="pct-field">
                    <input class="pct-input" id="target-${assetClass}" type="number" min="0" max="100" step="0.5"
                           inputmode="decimal" value="${value}" data-target-input="${assetClass}">
                    <span>%</span>
                </div>
            </div>
        `;
    }).join("");
    updateTargetSummary();
}

function onTargetInput(event) {
    const rangeAsset = event.target.dataset.targetRange;
    const inputAsset = event.target.dataset.targetInput;
    const assetClass = rangeAsset || inputAsset;
    if (!assetClass) {
        return;
    }
    const parsed = Number.parseFloat(event.target.value);
    const value = Number.isFinite(parsed) ? Math.max(0, Math.min(100, parsed)) : 0;
    state.target[assetClass] = value;
    const row = event.target.closest(".allocation-row");
    if (rangeAsset) {
        row.querySelector("[data-target-input]").value = value;
    } else {
        row.querySelector("[data-target-range]").value = value;
    }
    scheduleTargetCheck();
}

function onTargetInputBlur(event) {
    const assetClass = event.target.dataset.targetInput;
    if (assetClass) {
        event.target.value = Number(state.target[assetClass] || 0);
    }
}

let targetCheckTimer = null;

function scheduleTargetCheck() {
    clearTimeout(targetCheckTimer);
    const check = state.targetCheck;
    check.seq += 1;
    check.notes = [];
    check.message = "";
    const client = selectedClient();
    if (!client || !state.token || targetTotalHundredths() !== 10000) {
        check.status = "idle";
        updateTargetSummary();
        return;
    }
    check.status = "checking";
    updateTargetSummary();
    const seq = check.seq;
    targetCheckTimer = setTimeout(async () => {
        try {
            const data = await request(`/api/v1/clients/${client.id}/target-allocation/check`, {
                method: "POST",
                body: JSON.stringify(targetPayload())
            });
            if (seq !== check.seq) {
                return;
            }
            check.notes = data.suitabilityNotes || [];
            check.status = check.notes.length ? "unsuitable" : "suitable";
        } catch (error) {
            if (seq !== check.seq) {
                return;
            }
            check.status = "error";
            check.message = error.message;
        }
        updateTargetSummary();
    }, 300);
}

function withArticle(word) {
    return `${/^[aeiou]/i.test(word) ? "an" : "a"} ${word}`;
}

function updateTargetSummary() {
    const totalEl = $("targetTotal");
    if (!totalEl) {
        return;
    }
    const total = targetTotalHundredths();
    const client = selectedClient();
    const check = state.targetCheck;
    const dirty = targetIsDirty();

    totalEl.textContent = pct(total / 100);
    totalEl.className = total === 10000 ? "total-ok" : "total-off";
    const fill = $("targetTotalFill");
    fill.style.width = `${Math.min(total / 100, 100)}%`;
    fill.className = `total-fill ${total === 10000 ? "ok" : total > 10000 ? "over" : ""}`;

    let tone = "";
    let html = "";
    if (total !== 10000) {
        tone = "warning";
        const diff = Math.abs(total - 10000) / 100;
        html = total < 10000 ? `Allocate <strong>${pct(diff)}</strong> more to reach 100%.` : `Over by <strong>${pct(diff)}</strong>. Reduce a slice to reach 100%.`;
    } else if (!client) {
        html = "Select a client to check this mix against their risk category.";
    } else if (!state.token) {
        html = "Log in to check suitability and save.";
    } else if (check.status === "checking") {
        html = "Checking suitability…";
    } else if (check.status === "unsuitable") {
        tone = "warning";
        html = `<strong>Not suitable for ${escapeHtml(withArticle(formatLabel(client.riskCategory)))} client:</strong>
            <ul>${check.notes.map((note) => `<li>${escapeHtml(note)}</li>`).join("")}</ul>`;
    } else if (check.status === "error") {
        tone = "warning";
        html = escapeHtml(check.message);
    } else if (check.status === "suitable") {
        tone = "positive";
        html = dirty
            ? `Suitable for ${escapeHtml(withArticle(formatLabel(client.riskCategory)))} client. Unsaved changes.`
            : `Saved and suitable for ${escapeHtml(withArticle(formatLabel(client.riskCategory)))} client.`;
    }
    const feedback = $("targetFeedback");
    feedback.className = `target-feedback ${tone}`;
    feedback.innerHTML = html;

    const saveBtn = $("saveTargetBtn");
    if (!saveBtn.classList.contains("is-busy")) {
        saveBtn.disabled = !(client && state.token && total === 10000 && check.status === "suitable" && dirty);
    }
    $("resetTargetBtn").disabled = !state.savedTarget || !dirty;
    const modelBtn = $("useModelBtn");
    modelBtn.disabled = !client;
    modelBtn.textContent = client ? `Use ${formatLabel(client.riskCategory)} model` : "Use model portfolio";
}

async function saveTarget() {
    const payload = targetPayload();
    await request(`/api/v1/clients/${selectedClientId()}/target-allocation`, {
        method: "PUT",
        body: JSON.stringify(payload)
    });
    state.savedTarget = normalizedTarget(state.target);
    updateTargetSummary();
    notice("Target allocation saved");
    await Promise.allSettled([loadDrift(), loadRecommendations(), loadSummary()]);
    updateTimestamp();
}

async function loadTargetAllocation() {
    const data = await request(`/api/v1/clients/${selectedClientId()}/target-allocation`);
    if (data.allocations?.length) {
        const saved = Object.fromEntries(data.allocations.map((slice) => [slice.assetClass, Number(slice.percentage)]));
        setTarget(saved, saved);
    } else {
        setTarget(modelFor(selectedClient()?.riskCategory), null);
    }
}

async function addSampleHoldings() {
    const existing = await request(`/api/v1/clients/${selectedClientId()}/holdings`);
    const existingSymbols = new Set(existing.map((holding) => holding.symbol));
    for (const holding of sampleHoldings) {
        if (existingSymbols.has(holding.symbol)) {
            continue;
        }
        await request(`/api/v1/clients/${selectedClientId()}/holdings`, {
            method: "POST",
            body: JSON.stringify(holding)
        });
    }
    notice("Sample holdings added");
    await loadHoldings();
    await loadCurrentAllocation();
    loadSummary();
    updateTimestamp();
}

async function addHoldingFromForm(event) {
    event?.preventDefault();
    const symbol = $("holdingSymbol").value.trim().toUpperCase();
    await request(`/api/v1/clients/${selectedClientId()}/holdings`, {
        method: "POST",
        body: JSON.stringify({
            symbol,
            name: $("holdingName").value.trim(),
            assetClass: $("holdingAssetClass").value,
            marketValue: Number($("holdingMarketValue").value),
            currency: $("holdingCurrency").value.trim().toUpperCase()
        })
    });
    notice(`Added holding ${symbol}`);
    await loadHoldings();
    await loadCurrentAllocation();
    await Promise.allSettled([loadDrift(), loadRecommendations(), loadSummary()]);
    updateTimestamp();
}

async function loadHoldings() {
    const holdings = await request(`/api/v1/clients/${selectedClientId()}/holdings`);
    const target = $("holdingsList");

    if (!holdings.length) {
        target.className = "table-wrap muted";
        target.innerHTML = `
            <div class="empty-state">
                <strong>No holdings yet</strong>
                <p>Add a custom holding above, or load the demo mandate to calculate exposure, drift, and recommendations.</p>
                <button class="ghost-button compact-button" data-empty-action="holdings">Add sample holdings</button>
            </div>
        `;
        return;
    }

    target.className = "table-wrap";
    target.innerHTML = `
        <table>
            <thead>
            <tr>
                <th>Ticker</th>
                <th>Asset Class</th>
                <th class="right-align">Value</th>
                <th>Name</th>
            </tr>
            </thead>
            <tbody>
            ${holdings.map((holding) => `
                <tr>
                    <td class="ticker-symbol">${escapeHtml(holding.symbol)}</td>
                    <td>${escapeHtml(formatLabel(holding.assetClass))}</td>
                    <td class="currency-value">${money(holding.marketValue)}</td>
                    <td>${escapeHtml(holding.name)}</td>
                </tr>
            `).join("")}
            </tbody>
        </table>
    `;
}

async function loadCurrentAllocation() {
    const data = await request(`/api/v1/clients/${selectedClientId()}/holdings/allocation`);
    $("portfolioValue").textContent = money(data.totalPortfolioValue);
    renderDonut(data.allocations);
    updateTimestamp();
}

function renderDonut(allocations) {
    const donut = $("allocationDonut");
    const legend = $("allocationLegend");
    if (!allocations.length) {
        donut.style.background = "conic-gradient(var(--bg-elevated) 0 100%)";
        legend.className = "legend muted";
        legend.textContent = "No holdings loaded";
        return;
    }

    let cursor = 0;
    const stops = allocations.map((item) => {
        const start = cursor;
        cursor += boundedPercent(item.percentage);
        return `${colorFor(item.assetClass)} ${start}% ${cursor}%`;
    }).join(", ");
    donut.style.background = `conic-gradient(${stops})`;
    legend.className = "legend";
    legend.innerHTML = allocations.map((item) => `
        <div class="legend-row">
            <span class="swatch" style="background:${colorFor(item.assetClass)}"></span>
            <span>${escapeHtml(formatLabel(item.assetClass))}</span>
            <strong>${pct(item.percentage)}</strong>
        </div>
    `).join("");
}

async function loadDrift() {
    const data = await request(`/api/v1/clients/${selectedClientId()}/drift?threshold=5`);
    $("driftStatus").textContent = data.portfolioOutsideThreshold ? "Review" : "Within Band";
    $("driftStatus").className = `drift-status-pill ${data.portfolioOutsideThreshold ? "warning" : ""}`;
    const target = $("driftReport");
    target.className = "drift-list";
    target.innerHTML = data.lines.map((line) => {
        const delta = Number(line.driftPercentage);
        const deltaClass = delta >= 0 ? "up" : "down";
        const deltaPrefix = delta >= 0 ? "+" : "-";
        return `
            <div class="drift-row">
                <span class="asset-name">${escapeHtml(formatLabel(line.assetClass))}</span>
                <div class="dual-bars">
                    <div class="drift-track">
                        <div class="target-fill" style="width:${boundedPercent(line.targetPercentage)}%"></div>
                    </div>
                    <div class="drift-track">
                        <div class="current-fill" style="width:${boundedPercent(line.currentPercentage)}%; background:${colorFor(line.assetClass)}"></div>
                    </div>
                </div>
                <span class="delta ${deltaClass}">${deltaPrefix}${pct(Math.abs(delta))}</span>
            </div>
        `;
    }).join("");
    updateTimestamp();
}

async function loadRecommendations() {
    const data = await request(`/api/v1/clients/${selectedClientId()}/recommendations/rebalance`);
    const target = $("recommendations");

    if (!data.adjustments.length) {
        target.className = "ticket-grid muted";
        target.innerHTML = `
            <div class="empty-state">
                <strong>No recommendations generated</strong>
                <p>Run the drift engine after adding target allocation and holdings.</p>
                <button class="ghost-button compact-button" data-empty-action="recommendations">Generate recommendations</button>
            </div>
        `;
        return;
    }

    target.className = "ticket-grid";
    target.innerHTML = data.adjustments.map((item) => `
        <article class="ticket ${classToken(item.action)}">
            <div class="ticket-heading">
                <span class="action-badge ${classToken(item.action)}">${escapeHtml(item.action)}</span>
                <span class="asset">${escapeHtml(formatLabel(item.assetClass))}</span>
            </div>
            <div class="amount">${money(item.amount)}</div>
            <p class="rationale">${escapeHtml(formatRecommendationText(item.explanation))}</p>
            ${item.suitabilityWarnings?.length ? `<div class="warning-strip">${item.suitabilityWarnings.map(formatRecommendationText).map(escapeHtml).join(" ")}</div>` : ""}
        </article>
    `).join("");
    updateTimestamp();
}

async function recordTransactionFromForm(event) {
    event?.preventDefault();
    const transactionType = $("transactionType").value;
    await request(`/api/v1/clients/${selectedClientId()}/transactions`, {
        method: "POST",
        body: JSON.stringify({
            type: transactionType,
            symbol: $("transactionSymbol").value.trim().toUpperCase(),
            assetClass: $("transactionAssetClass").value,
            amount: Number($("transactionAmount").value),
            currency: $("transactionCurrency").value.trim().toUpperCase(),
            description: $("transactionDescription").value.trim()
        })
    });
    notice(`${formatLabel(transactionType)} transaction recorded`);
    await loadTransactions();
    await loadCurrentAllocation();
    loadSummary();
    updateTimestamp();
}

async function addDeposit() {
    setFieldValue("transactionType", "DEPOSIT");
    setFieldValue("transactionSymbol", "CASH");
    setFieldValue("transactionAssetClass", "CASH");
    setFieldValue("transactionAmount", 10000);
    setFieldValue("transactionCurrency", "USD");
    setFieldValue("transactionDescription", "Dashboard deposit");
    await recordTransactionFromForm();
}

async function loadTransactions() {
    const data = await request(`/api/v1/clients/${selectedClientId()}/transactions`);
    const target = $("transactions");

    if (!data.transactions.length) {
        target.className = "table-wrap muted";
        target.innerHTML = `
            <div class="empty-state">
                <strong>No transactions loaded</strong>
                <p>Choose a type, symbol, asset class, amount, currency, and description in the form above.</p>
                <button class="ghost-button compact-button" data-empty-action="deposit">Record form values</button>
            </div>
        `;
        return;
    }

    const reversedIds = new Set(data.transactions.map((item) => item.reversalOf).filter(Boolean));
    target.className = "table-wrap";
    target.innerHTML = `
        <table>
            <thead>
            <tr>
                <th>Type</th>
                <th>Asset Class</th>
                <th class="right-align">Amount</th>
                <th>Description</th>
                <th>Date</th>
                <th class="right-align">Action</th>
            </tr>
            </thead>
            <tbody>
            ${data.transactions.map((item) => `
                <tr class="${reversedIds.has(item.id) ? "is-reversed" : ""}">
                    <td><span class="transaction-badge ${classToken(item.type)}">${escapeHtml(formatLabel(item.type))}</span></td>
                    <td>${item.assetClass ? escapeHtml(formatLabel(item.assetClass)) : "-"}</td>
                    <td class="currency-value">${money(item.amount)}</td>
                    <td>${escapeHtml(shortenIds(item.description || ""))}</td>
                    <td class="date-cell" title="${escapeHtml(new Date(item.createdAt).toLocaleString())}">${escapeHtml(shortDate(item.createdAt))}</td>
                    <td class="right-align action-cell" data-transaction-id="${escapeHtml(item.id)}">${transactionAction(item, reversedIds)}</td>
                </tr>
            `).join("")}
            </tbody>
        </table>
    `;
    updateTimestamp();
}

function shortenIds(text) {
    return text.replace(/\b([0-9a-f]{8})-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\b/gi, (_, head) => head.toUpperCase());
}

function shortDate(isoString) {
    if (!isoString) {
        return "-";
    }
    return new Date(isoString).toLocaleDateString(undefined, { month: "short", day: "numeric", hour: "2-digit", minute: "2-digit" });
}

function transactionAction(item, reversedIds) {
    if (item.type === "REVERSAL") {
        return `<span class="ledger-note">Reverses earlier entry</span>`;
    }
    if (reversedIds.has(item.id)) {
        return `<span class="ledger-note">Reversed</span>`;
    }
    return `<button class="ghost-button compact-button" data-reverse="${escapeHtml(item.id)}">Reverse</button>`;
}

function openReversalForm(cell) {
    const transactionId = cell.dataset.transactionId;
    cell.innerHTML = `
        <form class="reversal-form" data-reversal-form="${escapeHtml(transactionId)}">
            <input name="reason" placeholder="Reason for reversal" aria-label="Reason for reversal" required maxlength="400">
            <button type="submit" class="primary-button compact-button">Confirm</button>
            <button type="button" class="ghost-button compact-button" data-cancel-reversal>Cancel</button>
        </form>
    `;
    cell.querySelector("input").focus();
}

async function reverseTransaction(transactionId, reason) {
    await request(`/api/v1/clients/${selectedClientId()}/transactions/${transactionId}/reversals`, {
        method: "POST",
        body: JSON.stringify({ reason })
    });
    notice("Transaction reversed");
    await loadTransactions();
    await Promise.allSettled([loadCurrentAllocation(), loadSummary(), currentPage() === "activity" ? loadActivity() : null]);
}

function bindLedgerActions() {
    const ledger = $("transactions");
    ledger.addEventListener("click", (event) => {
        const reverseButton = event.target.closest("[data-reverse]");
        if (reverseButton) {
            openReversalForm(reverseButton.closest(".action-cell"));
            return;
        }
        if (event.target.closest("[data-cancel-reversal]")) {
            safely(loadTransactions);
        }
    });
    ledger.addEventListener("submit", (event) => {
        const form = event.target.closest("[data-reversal-form]");
        if (!form) {
            return;
        }
        event.preventDefault();
        const reason = form.elements.reason.value.trim();
        if (!reason) {
            return;
        }
        safely(() => reverseTransaction(form.dataset.reversalForm, reason), form.querySelector("button[type=submit]"));
    });
}

const activityLabels = {
    CLIENT_CREATED: "Client created",
    RISK_PROFILE_CALCULATED: "Risk profile",
    TARGET_ALLOCATION_CHANGED: "Target changed",
    TRANSACTION_ADDED: "Transaction",
    TRANSACTION_REVERSED: "Reversal",
    DRIFT_REPORT_GENERATED: "Drift report",
    RECOMMENDATION_GENERATED: "Recommendations"
};

async function loadActivity() {
    const target = $("activityFeed");
    const allClients = $("activityScope").value === "all";
    if (!allClients && !state.selectedClientId) {
        target.className = "table-wrap muted";
        target.innerHTML = `<div class="empty-state"><strong>No client selected</strong><p>Pick a client, or switch the scope to all clients.</p></div>`;
        return;
    }
    const params = new URLSearchParams({ limit: "100", includeReportViews: String($("activityIncludeViews").checked) });
    if (!allClients) {
        params.set("clientId", state.selectedClientId);
    }
    const data = await request(`/api/v1/audit-logs?${params}`);
    if (!data.entries.length) {
        target.className = "table-wrap muted";
        target.innerHTML = `<div class="empty-state"><strong>No activity yet</strong><p>Changes to clients, targets and the ledger show up here.</p></div>`;
        return;
    }
    target.className = "table-wrap";
    target.innerHTML = `
        <table>
            <thead>
            <tr>
                <th>When</th>
                <th>Action</th>
                ${allClients ? "<th>Client</th>" : ""}
                <th>Details</th>
            </tr>
            </thead>
            <tbody>
            ${data.entries.map((entry) => `
                <tr>
                    <td class="date-cell" title="${escapeHtml(new Date(entry.timestamp).toLocaleString())}">${escapeHtml(relativeTime(entry.timestamp))}</td>
                    <td><span class="activity-badge ${classToken(entry.actionType)}">${escapeHtml(activityLabels[entry.actionType] || formatLabel(entry.actionType))}</span></td>
                    ${allClients ? `<td>${escapeHtml(entry.clientName || "-")}</td>` : ""}
                    <td>${escapeHtml(formatRecommendationText(entry.summary))}</td>
                </tr>
            `).join("")}
            </tbody>
        </table>
    `;
}

async function loadClientData() {
    await Promise.allSettled([
        loadTargetAllocation(),
        loadHoldings(),
        loadCurrentAllocation(),
        loadDrift(),
        loadRecommendations(),
        loadTransactions(),
        currentPage() === "activity" ? loadActivity() : null
    ]);
}

async function loadEverything() {
    loadSummary();
    await loadClients();
    if (state.selectedClientId) {
        await loadClientData();
    }
}

async function runDemo() {
    if (!state.token) {
        try {
            await login();
        } catch {
            await register();
        }
    }

    await loadClients();
    const existingDemoClient = state.clients
        .filter((client) => client.email?.toLowerCase() === demoClient.email)
        .sort((a, b) => Number(b.riskScore || 0) - Number(a.riskScore || 0))[0];
    if (existingDemoClient) {
        state.selectedClientId = existingDemoClient.id;
        localStorage.setItem("mandateIqSelectedClientId", existingDemoClient.id);
        renderClients(state.clients);
        renderClient(existingDemoClient);
    } else {
        Object.entries(demoClient).forEach(([key, value]) => {
            const fieldMap = {
                name: "clientName",
                email: "clientEmail",
                country: "clientCountry",
                age: "clientAge",
                investmentHorizon: "investmentHorizon",
                liquidityNeeds: "liquidityNeeds",
                incomeStability: "incomeStability",
                riskTolerance: "riskTolerance",
                investmentObjective: "investmentObjective"
            };
            setFieldValue(fieldMap[key], value);
        });
        await createClient();
    }

    setTarget(modelFor(selectedClient()?.riskCategory), null);
    await saveTarget();
    await addSampleHoldings();
    await loadDrift();
    await loadRecommendations();
    await ensureDeposit();
    await loadSummary();
    notice("Demo mandate built");
}

async function ensureDeposit() {
    const ledger = await request(`/api/v1/clients/${selectedClientId()}/transactions`);
    const hasDashboardDeposit = ledger.transactions.some((transaction) => transaction.description === "Dashboard deposit");
    if (!hasDashboardDeposit) {
        await addDeposit();
    } else {
        await loadTransactions();
    }
}

function bindEmptyStateActions() {
    document.addEventListener("click", (event) => {
        const button = event.target?.closest?.("[data-empty-action]");
        const action = button?.dataset.emptyAction;
        if (!action) {
            return;
        }
        if (action === "holdings") {
            safely(addSampleHoldings, button);
        }
        if (action === "recommendations") {
            safely(loadRecommendations, button);
        }
        if (action === "deposit") {
            safely(recordTransactionFromForm, button);
        }
    });
}

function onClick(id, action) {
    const button = $(id);
    button.addEventListener("click", () => safely(action, button));
}

function onSubmit(formId, action) {
    const form = $(formId);
    form.addEventListener("submit", (event) => {
        event.preventDefault();
        safely(() => action(event), form.querySelector("button[type=submit]"));
    });
}

function bind() {
    onClick("loginBtn", login);
    onClick("registerBtn", register);
    $("logoutBtn").addEventListener("click", logout);
    onClick("refreshClientsBtn", loadEverything);
    onClick("createClientBtn", createClient);
    onClick("runDemoBtn", runDemo);
    onClick("loadEverythingBtn", loadEverything);
    onClick("addSampleHoldingsBtn", addSampleHoldings);
    onSubmit("holdingForm", addHoldingFromForm);
    onClick("loadHoldingsBtn", loadHoldings);
    onClick("loadAllocationBtn", loadCurrentAllocation);
    onClick("loadDriftBtn", loadDrift);
    onClick("loadRecommendationsBtn", loadRecommendations);
    onSubmit("transactionForm", recordTransactionFromForm);
    onClick("loadTransactionsBtn", loadTransactions);
    onClick("saveTargetBtn", saveTarget);
    onClick("loadActivityBtn", loadActivity);
    $("activityScope").addEventListener("change", () => safely(loadActivity));
    $("activityIncludeViews").addEventListener("change", () => safely(loadActivity));
    bindLedgerActions();
    $("resetTargetBtn").addEventListener("click", () => setTarget(state.savedTarget, state.savedTarget));
    $("useModelBtn").addEventListener("click", () => setTarget(modelFor(selectedClient()?.riskCategory), state.savedTarget));
    $("targetAllocation").addEventListener("input", onTargetInput);
    $("targetAllocation").addEventListener("focusout", onTargetInputBlur);
    window.addEventListener("hashchange", route);
    bindEmptyStateActions();
}

syncSession();
bind();
setTarget(Object.fromEntries(defaultTarget), null);
route();
updateTimestamp();

if (state.token) {
    safely(loadEverything);
}

setInterval(loadSummary, 60000);

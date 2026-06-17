const state = {
    token: localStorage.getItem("mandateIqToken") || "",
    selectedClientId: localStorage.getItem("mandateIqSelectedClientId") || "",
    clients: []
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
    const data = text ? JSON.parse(text) : null;

    if (!response.ok) {
        throw new Error(data?.messages?.join(" ") || `Request failed with ${response.status}`);
    }

    return data;
}

async function safely(action) {
    try {
        clearNotice();
        await action();
    } catch (error) {
        notice(error.message, "error");
    }
}

function syncSession() {
    $("sessionState").textContent = state.token ? "Online" : "Offline";
}

function currentPage() {
    const page = window.location.hash.replace("#", "");
    return ["profile", "overview", "drift", "trades"].includes(page) ? page : "overview";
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
}

function selectedClientId() {
    if (!state.selectedClientId) {
        throw new Error("Create or select a client first.");
    }
    return state.selectedClientId;
}

async function saveTarget() {
    const allocations = defaultTarget.map(([assetClass, percentage]) => ({ assetClass, percentage }));
    await request(`/api/v1/clients/${selectedClientId()}/target-allocation`, {
        method: "PUT",
        body: JSON.stringify({ allocations })
    });
    renderTarget(allocations);
    notice("Target allocation saved");
    updateTimestamp();
}

async function loadTargetAllocation() {
    const data = await request(`/api/v1/clients/${selectedClientId()}/target-allocation`);
    if (data.allocations?.length) {
        renderTarget(data.allocations);
    } else {
        renderTarget(defaultTarget.map(([assetClass, percentage]) => ({ assetClass, percentage })));
    }
}

function renderTarget(allocations) {
    $("targetAllocation").innerHTML = allocations.map((slice) => `
        <div class="allocation-row">
            <span>${escapeHtml(formatLabel(slice.assetClass))}</span>
            <div class="progress-track">
                <div class="progress-fill" style="width:${boundedPercent(slice.percentage)}%; background:${colorFor(slice.assetClass)}"></div>
            </div>
            <strong>${pct(slice.percentage)}</strong>
        </div>
    `).join("");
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
    await Promise.allSettled([loadDrift(), loadRecommendations()]);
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

    target.className = "table-wrap";
    target.innerHTML = `
        <table>
            <thead>
            <tr>
                <th>Type</th>
                <th>Asset Class</th>
                <th class="right-align">Amount</th>
                <th>Description</th>
            </tr>
            </thead>
            <tbody>
            ${data.transactions.map((item) => `
                <tr>
                    <td><span class="transaction-badge ${classToken(item.type)}">${escapeHtml(formatLabel(item.type))}</span></td>
                    <td>${item.assetClass ? escapeHtml(formatLabel(item.assetClass)) : "-"}</td>
                    <td class="currency-value">${money(item.amount)}</td>
                    <td>${escapeHtml(item.description || "")}</td>
                </tr>
            `).join("")}
            </tbody>
        </table>
    `;
    updateTimestamp();
}

async function loadClientData() {
    await Promise.allSettled([
        loadTargetAllocation(),
        loadHoldings(),
        loadCurrentAllocation(),
        loadDrift(),
        loadRecommendations(),
        loadTransactions()
    ]);
}

async function loadEverything() {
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

    await saveTarget();
    await addSampleHoldings();
    await loadDrift();
    await loadRecommendations();
    await ensureDeposit();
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
        const action = event.target?.dataset?.emptyAction;
        if (!action) {
            return;
        }
        if (action === "holdings") {
            safely(addSampleHoldings);
        }
        if (action === "recommendations") {
            safely(loadRecommendations);
        }
        if (action === "deposit") {
            safely(recordTransactionFromForm);
        }
    });
}

function bind() {
    $("loginBtn").addEventListener("click", () => safely(login));
    $("registerBtn").addEventListener("click", () => safely(register));
    $("logoutBtn").addEventListener("click", logout);
    $("refreshClientsBtn").addEventListener("click", () => safely(loadEverything));
    $("createClientBtn").addEventListener("click", () => safely(createClient));
    $("runDemoBtn").addEventListener("click", () => safely(runDemo));
    $("loadEverythingBtn").addEventListener("click", () => safely(loadEverything));
    $("saveAllocationBtn").addEventListener("click", () => safely(saveTarget));
    $("addSampleHoldingsBtn").addEventListener("click", () => safely(addSampleHoldings));
    $("holdingForm").addEventListener("submit", (event) => safely(() => addHoldingFromForm(event)));
    $("loadHoldingsBtn").addEventListener("click", () => safely(loadHoldings));
    $("loadAllocationBtn").addEventListener("click", () => safely(loadCurrentAllocation));
    $("loadDriftBtn").addEventListener("click", () => safely(loadDrift));
    $("loadRecommendationsBtn").addEventListener("click", () => safely(loadRecommendations));
    $("transactionForm").addEventListener("submit", (event) => safely(() => recordTransactionFromForm(event)));
    $("loadTransactionsBtn").addEventListener("click", () => safely(loadTransactions));
    window.addEventListener("hashchange", route);
    bindEmptyStateActions();
}

renderTarget(defaultTarget.map(([assetClass, percentage]) => ({ assetClass, percentage })));
syncSession();
bind();
route();
updateTimestamp();

if (state.token) {
    safely(loadEverything);
}

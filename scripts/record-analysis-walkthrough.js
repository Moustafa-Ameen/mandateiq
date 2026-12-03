const fs = require("fs");
const http = require("http");
const path = require("path");
const { randomUUID } = require("crypto");

const { chromium } = require("playwright");

const root = path.resolve(__dirname, "..");
const dashboardDir = path.join(root, "src", "main", "resources", "static", "dashboard");
const outputDir = path.join(root, "outputs", "linkedin-videos");
const port = 8091;
const baseUrl = `http://127.0.0.1:${port}/dashboard/`;

fs.mkdirSync(outputDir, { recursive: true });

const client = {
    id: randomUUID(),
    name: "Aisha Rahman",
    email: "aisha@example.com",
    country: "United Arab Emirates",
    age: 42,
    investmentHorizon: "LONG",
    liquidityNeeds: "MEDIUM",
    incomeStability: "HIGH",
    riskTolerance: "HIGH",
    investmentObjective: "CAPITAL_GROWTH",
    riskScore: 25,
    riskCategory: "AGGRESSIVE",
    createdAt: new Date().toISOString(),
    updatedAt: new Date().toISOString()
};

const target = [
    { assetClass: "GLOBAL_EQUITY", percentage: 45 },
    { assetClass: "GCC_EQUITY", percentage: 15 },
    { assetClass: "BONDS", percentage: 20 },
    { assetClass: "CASH", percentage: 10 },
    { assetClass: "ALTERNATIVES", percentage: 5 },
    { assetClass: "REAL_ESTATE", percentage: 5 }
];

const holdings = [
    { id: randomUUID(), symbol: "VT", name: "Vanguard Total World Stock ETF", assetClass: "GLOBAL_EQUITY", marketValue: 62000, currency: "USD" },
    { id: randomUUID(), symbol: "DFMGI", name: "Dubai Financial Market Index Fund", assetClass: "GCC_EQUITY", marketValue: 8000, currency: "USD" },
    { id: randomUUID(), symbol: "BND", name: "Total Bond Market ETF", assetClass: "BONDS", marketValue: 12000, currency: "USD" },
    { id: randomUUID(), symbol: "CASH", name: "Cash Sweep", assetClass: "CASH", marketValue: 18000, currency: "USD" }
];

const transactions = [
    {
        id: randomUUID(),
        type: "DEPOSIT",
        symbol: "CASH",
        assetClass: "CASH",
        amount: 100000,
        currency: "USD",
        description: "Initial funded mandate",
        createdAt: new Date().toISOString()
    }
];

const allocation = {
    totalPortfolioValue: 100000,
    allocations: [
        { assetClass: "GLOBAL_EQUITY", percentage: 62 },
        { assetClass: "CASH", percentage: 18 },
        { assetClass: "BONDS", percentage: 12 },
        { assetClass: "GCC_EQUITY", percentage: 8 }
    ]
};

const driftReport = {
    totalPortfolioValue: 100000,
    thresholdPercentage: 5,
    portfolioOutsideThreshold: true,
    lines: [
        { assetClass: "GLOBAL_EQUITY", targetPercentage: 45, currentPercentage: 62, driftPercentage: 17, outsideThreshold: true },
        { assetClass: "GCC_EQUITY", targetPercentage: 15, currentPercentage: 8, driftPercentage: -7, outsideThreshold: true },
        { assetClass: "BONDS", targetPercentage: 20, currentPercentage: 12, driftPercentage: -8, outsideThreshold: true },
        { assetClass: "CASH", targetPercentage: 10, currentPercentage: 18, driftPercentage: 8, outsideThreshold: true },
        { assetClass: "ALTERNATIVES", targetPercentage: 5, currentPercentage: 0, driftPercentage: -5, outsideThreshold: false },
        { assetClass: "REAL_ESTATE", targetPercentage: 5, currentPercentage: 0, driftPercentage: -5, outsideThreshold: false }
    ]
};

const recommendations = {
    totalPortfolioValue: 100000,
    adjustments: [
        {
            assetClass: "GLOBAL_EQUITY",
            action: "SELL",
            amount: 17000,
            currentPercentage: 62,
            targetPercentage: 45,
            explanation: "SELL 17000.00 of GLOBAL_EQUITY to reduce concentration risk and move closer to the 45.00% mandate target.",
            suitabilityWarnings: []
        },
        {
            assetClass: "BONDS",
            action: "BUY",
            amount: 8000,
            currentPercentage: 12,
            targetPercentage: 20,
            explanation: "BUY 8000.00 of BONDS to restore defensive allocation and reduce portfolio volatility.",
            suitabilityWarnings: []
        },
        {
            assetClass: "GCC_EQUITY",
            action: "BUY",
            amount: 7000,
            currentPercentage: 8,
            targetPercentage: 15,
            explanation: "BUY 7000.00 of GCC_EQUITY to bring regional exposure back toward mandate policy.",
            suitabilityWarnings: []
        },
        {
            assetClass: "CASH",
            action: "SELL",
            amount: 8000,
            currentPercentage: 18,
            targetPercentage: 10,
            explanation: "SELL 8000.00 of CASH to reduce idle capital above the 10.00% target.",
            suitabilityWarnings: []
        }
    ],
    portfolioWarnings: []
};

function sendJson(response, data, status = 200) {
    response.writeHead(status, {
        "content-type": "application/json",
        "cache-control": "no-store"
    });
    response.end(JSON.stringify(data));
}

function readBody(request) {
    return new Promise((resolve) => {
        let body = "";
        request.on("data", (chunk) => {
            body += chunk;
        });
        request.on("end", () => {
            resolve(body ? JSON.parse(body) : {});
        });
    });
}

function serveFile(response, filePath, contentType) {
    response.writeHead(200, { "content-type": contentType });
    response.end(fs.readFileSync(filePath));
}

function createServer() {
    return http.createServer(async (request, response) => {
        const url = new URL(request.url, `http://127.0.0.1:${port}`);
        if (url.pathname === "/" || url.pathname === "/dashboard/") {
            return serveFile(response, path.join(dashboardDir, "index.html"), "text/html; charset=utf-8");
        }
        if (url.pathname === "/dashboard/styles.css") {
            return serveFile(response, path.join(dashboardDir, "styles.css"), "text/css; charset=utf-8");
        }
        if (url.pathname === "/dashboard/app.js") {
            return serveFile(response, path.join(dashboardDir, "app.js"), "application/javascript; charset=utf-8");
        }
        if (url.pathname.includes("/auth/login") || url.pathname.includes("/auth/register")) {
            return sendJson(response, {
                advisorId: randomUUID(),
                name: "MandateIQ Demo Advisor",
                email: "advisor@mandateiq.demo",
                token: "demo-token"
            });
        }
        if (url.pathname === "/api/v1/clients" && request.method === "GET") {
            return sendJson(response, [client]);
        }
        if (url.pathname === "/api/v1/clients" && request.method === "POST") {
            await readBody(request);
            return sendJson(response, client, 201);
        }
        if (url.pathname.endsWith("/target-allocation/check")) {
            const payload = await readBody(request);
            return sendJson(response, { allocations: payload.allocations || target, suitabilityNotes: [] });
        }
        if (url.pathname.endsWith("/target-allocation") && request.method === "PUT") {
            await readBody(request);
            return sendJson(response, { clientId: client.id, allocations: target });
        }
        if (url.pathname.endsWith("/target-allocation")) {
            return sendJson(response, { clientId: client.id, allocations: target });
        }
        if (url.pathname.endsWith("/holdings") && request.method === "POST") {
            await readBody(request);
            return sendJson(response, holdings[0], 201);
        }
        if (url.pathname.endsWith("/holdings")) {
            return sendJson(response, holdings);
        }
        if (url.pathname.endsWith("/holdings/allocation")) {
            return sendJson(response, allocation);
        }
        if (url.pathname.endsWith("/drift")) {
            return sendJson(response, driftReport);
        }
        if (url.pathname.endsWith("/recommendations/rebalance")) {
            return sendJson(response, recommendations);
        }
        if (url.pathname.endsWith("/transactions") && request.method === "POST") {
            const payload = await readBody(request);
            const created = {
                id: randomUUID(),
                ...payload,
                createdAt: new Date().toISOString()
            };
            transactions.unshift(created);
            return sendJson(response, created, 201);
        }
        if (url.pathname.endsWith("/transactions")) {
            return sendJson(response, { transactions });
        }
        response.writeHead(404);
        response.end("Not found");
    });
}

async function launchBrowser() {
    try {
        return await chromium.launch({ channel: "chrome", headless: true });
    } catch {
        return chromium.launch({ headless: true });
    }
}

async function installCursor(page) {
    await page.evaluate(() => {
        const cursor = document.createElement("div");
        cursor.dataset.demoCursor = "true";
        cursor.innerHTML = `
            <svg width="26" height="32" viewBox="0 0 26 32" fill="none" xmlns="http://www.w3.org/2000/svg">
                <path d="M2 2L22 19.5L12.2 20.7L8.1 30L2 2Z" fill="white" stroke="#0B0F1A" stroke-width="2" stroke-linejoin="round"/>
                <path d="M12.2 20.7L17 29" stroke="#0B0F1A" stroke-width="2" stroke-linecap="round"/>
            </svg>`;
        Object.assign(cursor.style, {
            position: "fixed",
            left: "0",
            top: "0",
            zIndex: "10000",
            pointerEvents: "none",
            filter: "drop-shadow(0 10px 18px rgba(0,0,0,.35))",
            transform: "translate(1180px, 28px)",
            transition: "transform 260ms ease"
        });
        document.body.appendChild(cursor);
    });
}

async function moveCursor(page, x, y, duration = 320) {
    await page.evaluate(({ x, y, duration }) => {
        const cursor = document.querySelector("[data-demo-cursor]");
        cursor.style.transitionDuration = `${duration}ms`;
        cursor.style.transform = `translate(${x}px, ${y}px)`;
    }, { x, y, duration });
    await page.mouse.move(x, y, { steps: 14 });
    await page.waitForTimeout(duration + 90);
}

async function center(page, selector) {
    const box = await page.locator(selector).boundingBox();
    return { x: box.x + box.width / 2, y: box.y + box.height / 2 };
}

async function clickLikeUser(page, selector) {
    const point = await center(page, selector);
    await moveCursor(page, point.x, point.y);
    await page.locator(selector).click();
    await page.waitForTimeout(500);
}

async function typeLikeUser(page, selector, text) {
    const point = await center(page, selector);
    await moveCursor(page, point.x, point.y);
    await page.locator(selector).click();
    await page.locator(selector).fill("");
    await page.locator(selector).type(text, { delay: 75 });
    await page.waitForTimeout(350);
}

async function selectLikeUser(page, selector, value) {
    await clickLikeUser(page, selector);
    await page.locator(selector).selectOption(value);
    await page.waitForTimeout(450);
}

async function record() {
    const browser = await launchBrowser();
    const context = await browser.newContext({
        viewport: { width: 1600, height: 900 },
        recordVideo: {
            dir: outputDir,
            size: { width: 1600, height: 900 }
        }
    });
    const page = await context.newPage();

    await page.goto(`${baseUrl}#overview`, { waitUntil: "domcontentloaded" });
    await installCursor(page);
    await page.waitForTimeout(1200);

    await clickLikeUser(page, "#runDemoBtn");
    await page.waitForFunction(() => document.querySelector("#portfolioValue")?.textContent.includes("100,000"), { timeout: 15000 });
    await moveCursor(page, 900, 280, 500);
    await page.waitForTimeout(1600);
    await moveCursor(page, 1130, 270, 500);
    await page.waitForTimeout(1600);

    await clickLikeUser(page, "a[href='#drift']");
    await page.waitForTimeout(1800);
    await moveCursor(page, 1040, 300, 500);
    await page.waitForTimeout(2300);

    await clickLikeUser(page, "a[href='#trades']");
    await page.waitForTimeout(1500);
    await moveCursor(page, 520, 315, 500);
    await page.waitForTimeout(1700);

    await selectLikeUser(page, "#transactionType", "BUY");
    await typeLikeUser(page, "#transactionSymbol", "BND");
    await selectLikeUser(page, "#transactionAssetClass", "BONDS");
    await typeLikeUser(page, "#transactionAmount", "8000");
    await typeLikeUser(page, "#transactionDescription", "Rebalance buy per recommendation");
    await moveCursor(page, 1450, 647, 350);
    await page.waitForTimeout(1000);
    await clickLikeUser(page, "#recordTransactionBtn");
    await page.waitForTimeout(2000);

    await page.screenshot({ path: path.join(outputDir, "mandateiq-analysis-recommendations-check.png"), fullPage: false });
    const videoPath = await page.video().path();
    await context.close();
    await browser.close();

    const finalPath = path.join(outputDir, "mandateiq-analysis-recommendations.webm");
    fs.copyFileSync(videoPath, finalPath);
    return finalPath;
}

async function main() {
    const server = createServer();
    await new Promise((resolve) => server.listen(port, "127.0.0.1", resolve));
    try {
        const finalPath = await record();
        console.log(`Analysis walkthrough created: ${finalPath}`);
    } finally {
        server.close();
    }
}

main().catch((error) => {
    console.error(error.stack || error.message);
    process.exit(1);
});

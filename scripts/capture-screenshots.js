// Captures README screenshots from a running MandateIQ instance.
// Usage: docker compose up --build -d && node scripts/capture-screenshots.js [baseUrl]
const fs = require("fs");
const path = require("path");
const { chromium } = require("playwright");

const baseUrl = (process.argv[2] || "http://localhost:8080").replace(/\/$/, "");
const outputDir = path.resolve(__dirname, "..", "docs", "screenshots");

async function launchBrowser() {
    try {
        return await chromium.launch({ channel: "chrome", headless: true });
    } catch {
        return chromium.launch({ headless: true });
    }
}

async function setTarget(page, values) {
    for (const [assetClass, value] of Object.entries(values)) {
        await page.fill(`[data-target-input=${assetClass}]`, String(value));
    }
    await page.waitForTimeout(1200);
}

async function main() {
    fs.mkdirSync(outputDir, { recursive: true });
    const browser = await launchBrowser();
    const page = await browser.newPage({ viewport: { width: 1440, height: 900 }, deviceScaleFactor: 1 });

    await page.goto(`${baseUrl}/dashboard/#overview`);
    await page.evaluate(() => localStorage.clear());
    await page.reload();
    await page.click("#runDemoBtn");
    await page.waitForFunction(() => document.querySelector("#notice")?.textContent.includes("Demo mandate built"), null, { timeout: 30000 });
    await page.waitForTimeout(500);
    await page.screenshot({ path: path.join(outputDir, "overview.png") });

    await page.goto(`${baseUrl}/dashboard/#drift`);
    await page.waitForTimeout(800);
    // Show live suitability feedback on an unsaved, too-defensive mix.
    await setTarget(page, { GLOBAL_EQUITY: 30, BONDS: 35 });
    await page.locator(".target-card .card-label").click();
    await page.screenshot({ path: path.join(outputDir, "target-editor.png") });
    await page.click("#resetTargetBtn");

    await page.goto(`${baseUrl}/dashboard/#trades`);
    await page.waitForTimeout(800);
    await page.screenshot({ path: path.join(outputDir, "trades.png") });

    await page.goto(`${baseUrl}/dashboard/#activity`);
    await page.selectOption("#activityScope", "all");
    await page.waitForTimeout(1000);
    await page.screenshot({ path: path.join(outputDir, "activity.png") });

    await browser.close();
    console.log(`Screenshots written to ${outputDir}`);
}

main().catch((error) => {
    console.error(error.stack || error.message);
    process.exit(1);
});

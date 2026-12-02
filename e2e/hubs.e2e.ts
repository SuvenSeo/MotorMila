import { expect, SEED, test } from "./fixtures";

test.describe("make / model hubs", () => {
  test("model hub renders market data and recent listings", async ({ page, pageErrors }) => {
    await page.goto("/cars/toyota/prius");

    await expect(page).toHaveTitle(/Toyota Prius — Prices & Listings in Sri Lanka/);
    await expect(page.getByRole("heading", { level: 1, name: "Toyota Prius" })).toBeVisible();
    await expect(page.getByRole("heading", { name: /mileage vs\. asking price/i })).toBeVisible();
    await expect(page.getByRole("heading", { name: "Recent listings" })).toBeVisible();
    // The hub rail links with the listing's visible title, not an aria label.
    await expect(page.getByRole("link", { name: /Toyota Prius · 20/ }).first()).toBeVisible();
    await expect(page.getByRole("link", { name: /(Honda|Suzuki|Nissan) [A-Z]/ })).toHaveCount(0);

    await page.waitForLoadState("networkidle");
    expect(pageErrors.messages, pageErrors.messages.join("\n")).toEqual([]);
  });

  test("model hub links back to its make hub", async ({ page }) => {
    await page.goto(`/cars/toyota/prius`);
    await page.locator('a[href="/cars/toyota"]').first().click();
    await expect(page).toHaveURL(/\/cars\/toyota$/);
    await expect(page.getByRole("heading", { level: 1, name: new RegExp(SEED.prius.make) })).toBeVisible();
  });
});

import { render, screen, fireEvent, waitFor } from "@testing-library/react";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { describe, expect, it, vi } from "vitest";
import { AppPreferencesProvider } from "@/lib/appPreferences";
import { TestRouter } from "@/test/testUtils";

vi.mock("@/services/api", () => ({
  getPriceIndex: vi.fn(),
}));

import PriceIndexPage from "@/pages/PriceIndexPage";
import * as api from "@/services/api";
import type { PriceIndex } from "@/types/car";

const INDEX: PriceIndex = {
  base_period: "2026-01",
  points: [
    { period: "2026-01", index_value: 100, mom_change_pct: null },
    { period: "2026-02", index_value: 101.4, mom_change_pct: 1.4 },
    { period: "2026-03", index_value: 99.2, mom_change_pct: -2.2 },
  ],
  segments: {
    Toyota: [
      { period: "2026-01", index_value: 100, mom_change_pct: null },
      { period: "2026-02", index_value: 102.6, mom_change_pct: 2.6 },
      { period: "2026-03", index_value: 101.1, mom_change_pct: -1.5 },
    ],
    Nissan: [
      { period: "2026-01", index_value: 100, mom_change_pct: null },
      { period: "2026-02", index_value: 98.4, mom_change_pct: -1.6 },
      { period: "2026-03", index_value: 97.3, mom_change_pct: -1.1 },
    ],
  },
};

function renderPage() {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <AppPreferencesProvider>
      <QueryClientProvider client={client}>
        <TestRouter initialEntries={["/price-index"]}>
          <PriceIndexPage />
        </TestRouter>
      </QueryClientProvider>
    </AppPreferencesProvider>,
  );
}

const lineClasses = () =>
  Array.from(document.querySelectorAll("path.pi-chart__line")).map((p) => p.getAttribute("class") ?? "");

describe("PriceIndexPage series", () => {
  it("gives every picked make its own line colour and a matching legend swatch", async () => {
    vi.mocked(api.getPriceIndex).mockResolvedValue(INDEX);
    renderPage();

    fireEvent.click(await screen.findByRole("button", { name: "Toyota" }));
    fireEvent.click(await screen.findByRole("button", { name: "Nissan" }));

    await waitFor(() => expect(document.querySelectorAll("path.pi-chart__line")).toHaveLength(3));

    const classes = lineClasses();
    expect(classes[0]).toContain("pi-chart__line--main");
    expect(classes[1]).toContain("pi-chart__line--c1");
    expect(classes[2]).toContain("pi-chart__line--c2");
    expect(new Set(classes).size).toBe(3);

    const swatches = Array.from(document.querySelectorAll(".pi-legend .pi-swatch")).map(
      (s) => s.getAttribute("class") ?? "",
    );
    expect(swatches).toHaveLength(3);
    expect(swatches[0]).toContain("pi-swatch");
    expect(swatches[1]).toContain("pi-swatch--c1");
    expect(swatches[2]).toContain("pi-swatch--c2");
  });
});

import { MemoryRouter } from "react-router-dom";
import { fireEvent, render, screen, act } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { SiteHeader } from "@/components/header/SiteHeader";
import { AppPreferencesProvider } from "@/lib/appPreferences";
import { AuthProvider } from "@/lib/authContext";
import { COMMAND_PALETTE_OPEN_EVENT } from "@/lib/commandPalette";

vi.mock("@/services/api", () => ({
  getPipelineStatus: vi.fn().mockResolvedValue({ overall_status: "ok", jobs: [] }),
}));
vi.mock("@/hooks/useLiveMarketSnapshot", () => ({
  useLiveMarketSnapshot: () => ({ priced_listings: 178177 }),
}));

async function renderHeader(path = "/") {
  await act(async () => {
    render(
      <AuthProvider>
        <AppPreferencesProvider>
          <MemoryRouter initialEntries={[path]} future={{ v7_startTransition: true, v7_relativeSplatPath: true }}>
            <SiteHeader />
          </MemoryRouter>
        </AppPreferencesProvider>
      </AuthProvider>,
    );
  });
}

describe("SiteHeader", () => {
  beforeEach(() => {
    Object.defineProperty(window, "scrollY", { configurable: true, writable: true, value: 0 });
  });

  it("shows the five primary destinations in the primary navigation", async () => {
    await renderHeader();
    const primary = screen.getByRole("navigation", { name: /primary navigation/i });
    for (const name of ["Buy", "Prices", "Tools", "Sell", "Saved"]) {
      expect(Array.from(primary.querySelectorAll("a")).some((a) => a.textContent === name)).toBe(true);
    }
  });

  it("marks the active destination with aria-current", async () => {
    await renderHeader("/trends");
    const primary = screen.getByRole("navigation", { name: /primary navigation/i });
    const prices = Array.from(primary.querySelectorAll("a")).find((a) => a.textContent === "Prices");
    expect(prices).toHaveAttribute("aria-current", "page");
    expect(prices).toHaveAttribute("data-active", "true");
    const buy = Array.from(primary.querySelectorAll("a")).find((a) => a.textContent === "Buy");
    expect(buy).not.toHaveAttribute("aria-current");
  });

  it("opens a destination panel from its caret button, with the section's links, and closes it on Escape", async () => {
    await renderHeader();
    const caret = screen.getByRole("button", { name: /show prices links/i });
    expect(caret).toHaveAttribute("aria-expanded", "false");
    act(() => {
      fireEvent.click(caret);
    });
    expect(caret).toHaveAttribute("aria-expanded", "true");
    const panel = document.getElementById("mm-header-panel")!;
    expect(panel).toHaveAttribute("data-open", "true");
    expect(panel.textContent).toMatch(/price trends/i);
    expect(panel.textContent).toMatch(/what's my vehicle worth/i);
    act(() => {
      fireEvent.keyDown(window, { key: "Escape" });
    });
    expect(caret).toHaveAttribute("aria-expanded", "false");
    // Closed: kept for its fade-out, but out of the a11y tree and tab order.
    expect(panel).not.toHaveAttribute("data-open");
    expect(panel).toHaveAttribute("aria-hidden", "true");
  });

  it("opens the command palette from the search field", async () => {
    await renderHeader();
    const listener = vi.fn();
    window.addEventListener(COMMAND_PALETTE_OPEN_EVENT, listener);
    fireEvent.click(screen.getByRole("button", { name: /search .*vehicles/i }));
    expect(listener).toHaveBeenCalledTimes(1);
    window.removeEventListener(COMMAND_PALETTE_OPEN_EVENT, listener);
  });

  it("turns solid once the page scrolls", async () => {
    const raf = vi.spyOn(window, "requestAnimationFrame").mockImplementation((cb: FrameRequestCallback) => {
      cb(0);
      return 0;
    });
    await renderHeader();
    const header = document.querySelector("header.mm-header")!;
    expect(header).toHaveAttribute("data-solid", "false");
    act(() => {
      (window as unknown as { scrollY: number }).scrollY = 200;
      window.dispatchEvent(new Event("scroll"));
    });
    expect(header).toHaveAttribute("data-solid", "true");
    act(() => {
      (window as unknown as { scrollY: number }).scrollY = 0;
      window.dispatchEvent(new Event("scroll"));
    });
    expect(header).toHaveAttribute("data-solid", "false");
    raf.mockRestore();
  });

  it("opens the sign-in portal shell with every entry action", async () => {
    await renderHeader();
    fireEvent.click(screen.getAllByRole("button", { name: /^sign in$/i })[0]);
    expect(await screen.findByRole("dialog")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: /sign in with email and password/i })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: /keep browsing without signing in/i })).toBeInTheDocument();
  });

  it("opens a More menu holding only routes the destinations do not reach", async () => {
    await renderHeader();
    const trigger = screen.getByRole("button", { name: /^more$/i });
    expect(trigger).toHaveAttribute("aria-haspopup", "menu");
    act(() => {
      trigger.focus();
      fireEvent.keyDown(trigger, { key: "Enter" });
    });
    const menu = await screen.findByRole("menu");
    const items = Array.from(menu.querySelectorAll('[role="menuitem"]')).map((el) => el.textContent ?? "");
    expect(items.some((text) => /pricing/i.test(text))).toBe(true);
    expect(items.some((text) => /how it works/i.test(text))).toBe(true);
    expect(items.some((text) => /price trends|import tax calculator|sell your vehicle|browse all vehicles/i.test(text))).toBe(false);
  });

  it("opens the full menu on phones with every destination", async () => {
    await renderHeader();
    fireEvent.click(screen.getByRole("button", { name: /open menu/i }));
    const dialog = await screen.findByRole("dialog");
    for (const name of ["Buy", "Prices", "Tools", "Sell", "Saved"]) {
      expect(Array.from(dialog.querySelectorAll("a")).some((a) => a.textContent?.trim() === name)).toBe(true);
    }
  });
});

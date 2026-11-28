import type { ReactNode } from "react";
import { MemoryRouter } from "react-router-dom";
import { fireEvent, render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { AppPreferencesProvider } from "@/lib/appPreferences";
import {
  ChartCard,
  DocumentLayout,
  FaqList,
  PageHero,
  ResultPanel,
  StatStrip,
  ToolLayout,
} from "@/components/page";

function wrap(node: ReactNode) {
  return render(
    <AppPreferencesProvider>
      <MemoryRouter future={{ v7_startTransition: true, v7_relativeSplatPath: true }}>{node}</MemoryRouter>
    </AppPreferencesProvider>,
  );
}

const photo = { src: "/assets/photo.webp", srcSm: "/assets/photo-sm.webp" };

describe("page templates (Phase 0)", () => {
  it("photo hero runs the header transparent and sets a two-tone h1", () => {
    const { container } = wrap(<PageHero variant="photo" image={photo} title="Colombo's market," accent="priced every day." />);
    const section = container.querySelector("section")!;
    expect(section).toHaveAttribute("data-nav-stage", "photo");
    const h1 = screen.getByRole("heading", { level: 1 });
    expect(h1).toHaveTextContent("Colombo's market,priced every day.");
    expect(h1.querySelector(".pg-hero__accent")).not.toBeNull();
  });

  it("split and compact heroes do not claim the photo stage", () => {
    const { container } = wrap(
      <>
        <PageHero variant="split" image={photo} title="Trends" />
        <PageHero variant="compact" title="Calculator" />
      </>,
    );
    expect(container.querySelector("[data-nav-stage]")).toBeNull();
    expect(screen.getAllByRole("heading", { level: 1 })).toHaveLength(2);
  });

  it("stat strip shows at most three numbers", () => {
    wrap(
      <StatStrip
        items={[
          { label: "A", value: "1" },
          { label: "B", value: "2" },
          { label: "C", value: "3" },
          { label: "D", value: "4" },
        ]}
      />,
    );
    expect(screen.queryByText("D")).not.toBeInTheDocument();
    expect(screen.getByText("C")).toBeInTheDocument();
  });

  it("result panel announces its value and lists the breakdown", () => {
    const { container } = wrap(
      <ResultPanel
        label="Monthly payment"
        value="Rs 118,668"
        rows={[
          { label: "Deposit", value: 3_400_000, display: "Rs 3.4 Mn" },
          { label: "Loan", value: 5_100_000, display: "Rs 5.1 Mn" },
        ]}
      />,
    );
    expect(container.querySelector('[aria-live="polite"]')).toHaveTextContent("Rs 118,668");
    expect(container.querySelectorAll(".pg-result__bar > span")).toHaveLength(2);
    expect(screen.getByText("Loan")).toBeInTheDocument();
  });

  it("chart card switches to an accessible table of the same figures", () => {
    wrap(
      <ChartCard title="Median by district" table={{ columns: ["District", "Median"], rows: [["Colombo", "7.5"]] }}>
        <div>chart</div>
      </ChartCard>,
    );
    expect(screen.getByText("chart")).toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: "Table" }));
    expect(screen.getByRole("table")).toBeInTheDocument();
    expect(screen.getByRole("cell", { name: "Colombo" })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Table" })).toHaveAttribute("aria-pressed", "true");
  });

  it("FAQ renders disclosures and escapes its structured data", () => {
    const { container } = wrap(<FaqList items={[{ q: "Is it free?", a: "Yes </script><b>" }]} />);
    expect(container.querySelector("details summary")).toHaveTextContent("Is it free?");
    const json = container.querySelector('script[type="application/ld+json"]')!.innerHTML;
    expect(json).not.toContain("</script>");
    expect(JSON.parse(json).mainEntity[0].acceptedAnswer.text).toBe("Yes </script><b>");
  });

  it("tool layout gives phones a bar that jumps to the result", () => {
    wrap(
      <ToolLayout hero={<PageHero variant="compact" title="Afford" />} result={<p>result body</p>} summary={{ label: "Monthly", value: "Rs 1" }}>
        <p>inputs</p>
      </ToolLayout>,
    );
    const jump = screen.getByRole("link", { name: "See details" });
    const target = document.getElementById(jump.getAttribute("href")!.slice(1));
    expect(target).not.toBeNull();
    expect(target).toHaveTextContent("result body");
  });

  it("document layout lists its sections on this page", () => {
    wrap(
      <DocumentLayout hero={<PageHero variant="compact" title="Terms" />} toc={[{ id: "one", title: "First" }]} updated="Last updated today">
        <h2 id="one">First</h2>
      </DocumentLayout>,
    );
    expect(screen.getAllByRole("link", { name: "First" }).length).toBeGreaterThan(0);
    expect(screen.getByText("Last updated today")).toBeInTheDocument();
  });
});

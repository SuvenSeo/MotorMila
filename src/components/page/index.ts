/**
 * Page templates and shared sections (Phase 0 of docs/design/REDESIGN-PLAN.md).
 * Every page other than the homepage is built from these.
 *
 *   Heroes    PageHero variant="photo" | "split" | "compact"
 *   Layouts   ToolLayout · ReportLayout (+ ReportBlock, SectionTabs) · AccountLayout · DocumentLayout
 *   Sections  PageSection · StatStrip · PhotoCard · ChartCard · ListingRail · FaqList · EmptyPanel · ResultPanel
 */
export { PageHero, type PageHeroProps } from "./PageHero";
export { PageSection, StatStrip, type StatItem } from "./PageSection";
export { PhotoCard, ChartCard, ResultPanel, EmptyPanel, FaqList, type FaqItem, type ResultRow } from "./Cards";
export { ListingRail } from "./ListingRail";
export { ToolLayout, ReportLayout, ReportBlock, SectionTabs, AccountLayout, DocumentLayout, type ReportSection } from "./Layouts";

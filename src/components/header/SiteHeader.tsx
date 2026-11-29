import { useCallback, useEffect, useRef, useState } from "react";
import { Link, useLocation, useNavigate } from "react-router-dom";
import { ArrowUpRight, ChevronDown, Crown, LogOut, Menu, MessageSquare, Search, Settings, UserCircle2 } from "lucide-react";
import { BrandLogo } from "@/components/BrandLogo";
import { ThemeToggle } from "@/components/ThemeToggle";
import { LocaleSwitcher } from "@/components/LocaleSwitcher";
import { NotificationBell } from "@/components/NotificationBell";
import { SignInPortalModal } from "@/components/SignInPortalModal";
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuLabel,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from "@/components/ui/dropdown-menu";
import { Sheet, SheetContent, SheetDescription, SheetTitle } from "@/components/ui/sheet";
import { useAppPreferences } from "@/lib/appPreferences";
import { useAuth } from "@/lib/authContext";
import { openCommandPalette } from "@/lib/commandPalette";
import { openFeedbackDialog } from "@/lib/feedbackEvents";
import { prefetchRoute } from "@/lib/routePrefetch";
import { useLiveMarketSnapshot } from "@/hooks/useLiveMarketSnapshot";
import { MORE_LINKS, NAV_DESTINATIONS, isDestinationActive, type NavDestination, type NavDestinationId, type NavLinkItem } from "@/lib/siteNav";
import { cn } from "@/lib/utils";
import navBuy from "../../../assets/nav/nav-buy.webp";
import navPrices from "../../../assets/nav/nav-prices.webp";
import navTools from "../../../assets/nav/nav-tools.webp";
import navSell from "../../../assets/nav/nav-sell.webp";
import "@/styles/site-header.css";

/** Destinations that open a mega panel; "saved" is a plain link. */
const PANEL_IMAGES: Partial<Record<NavDestinationId, string>> = {
  buy: navBuy,
  prices: navPrices,
  tools: navTools,
  sell: navSell,
};

const PANEL_COPY: Partial<Record<NavDestinationId, { titleKey: string; title: string; bodyKey: string; body: string }>> = {
  buy: { titleKey: "shell.header.buyTitle", title: "Every vehicle for sale, in one place", bodyKey: "shell.header.buyBody", body: "Ads from Sri Lanka's marketplaces, each with a fair-price check." },
  prices: { titleKey: "shell.header.pricesTitle", title: "Know what it's really worth", bodyKey: "shell.header.pricesBody", body: "Price trends, valuations and the tax changes that move them." },
  tools: { titleKey: "shell.header.toolsTitle", title: "Tools for the whole deal", bodyKey: "shell.header.toolsBody", body: "Import tax, budget, leasing and a safe ownership transfer." },
  sell: { titleKey: "shell.header.sellTitle", title: "Sell at the right price", bodyKey: "shell.header.sellBody", body: "See what similar vehicles ask before you list yours." },
};

/** Warm the panel photos the first time the pointer reaches the nav, so a
 *  panel never opens on an empty card. */
let panelImagesWarmed = false;
function warmPanelImages() {
  if (panelImagesWarmed || typeof Image === "undefined") return;
  panelImagesWarmed = true;
  for (const src of Object.values(PANEL_IMAGES)) {
    if (!src) continue;
    const img = new Image();
    img.decoding = "async";
    img.src = src;
  }
}

/** Past this scroll offset the bar turns solid. */
const SOLID_AT = 8;
/** Phones: hide the bar after scrolling this far down; any scroll up reveals it. */
const HIDE_AFTER = 120;
const PANEL_CLOSE_DELAY = 140;

/**
 * Site header (2026-11 rebuild).
 *
 * One 64px bar: brand · five destinations + More (lg+) · a search field that
 * opens the command palette · theme, language, alerts, account. Buy, Prices,
 * Tools and Sell open a full-width panel on hover or from their caret
 * button: a photo card on the left, the section's links on the right.
 * Transparent with white type at the top of a photo stage (any page that
 * renders [data-nav-stage], e.g. the home hero), solid with a blur once the
 * page scrolls. Phones get a full-screen menu sheet; the bottom nav keeps
 * the five destinations in reach.
 *
 * Scroll never re-renders React: one passive rAF listener writes data-*
 * attributes on the header, only when a value flips.
 */
export function SiteHeader() {
  const { t } = useAppPreferences();
  const { pathname } = useLocation();
  const navigate = useNavigate();
  const { user, logout, isAuthenticated, hasProAccess } = useAuth();
  const snapshot = useLiveMarketSnapshot();
  const headerRef = useRef<HTMLElement>(null);
  const [openPanel, setOpenPanel] = useState<NavDestinationId | null>(null);
  const [menuOpen, setMenuOpen] = useState(false);
  const [signInOpen, setSignInOpen] = useState(false);
  const closeTimer = useRef(0);
  const listRef = useRef<HTMLUListElement>(null);
  const panelRef = useRef<HTMLDivElement>(null);
  // The last panel shown stays rendered while it animates closed.
  const [shownPanel, setShownPanel] = useState<NavDestinationId | null>(null);
  useEffect(() => {
    if (openPanel) setShownPanel(openPanel);
  }, [openPanel]);
  // A closed panel leaves the tab order and the accessibility tree.
  useEffect(() => {
    const el = panelRef.current;
    if (!el) return;
    (el as HTMLElement & { inert: boolean }).inert = !openPanel;
  }, [openPanel]);
  /** When hover last opened a panel — a click right after must not close it again. */
  const hoverOpenedAt = useRef(0);

  const label = useCallback((item: { labelKey: string; fallback: string }) => t(item.labelKey, item.fallback), [t]);

  // ── Scroll state (DOM attributes only) ───────────────────────────────
  useEffect(() => {
    const header = headerRef.current;
    if (!header) return;
    let lastY = window.scrollY;
    let frame = 0;
    const paint = () => {
      frame = 0;
      const y = window.scrollY;
      const solid = String(y > SOLID_AT);
      if (header.dataset.solid !== solid) header.dataset.solid = solid;
      const down = y > lastY + 4;
      const up = y < lastY - 4;
      if (down && y > HIDE_AFTER && header.dataset.hidden !== "true") header.dataset.hidden = "true";
      else if ((up || y <= HIDE_AFTER) && header.dataset.hidden !== "false") header.dataset.hidden = "false";
      if (down || up) lastY = y;
    };
    const onScroll = () => {
      if (!frame) frame = window.requestAnimationFrame(paint);
    };
    paint();
    window.addEventListener("scroll", onScroll, { passive: true });
    return () => {
      window.removeEventListener("scroll", onScroll);
      if (frame) window.cancelAnimationFrame(frame);
    };
  }, []);

  // Route change: panels and menu close.
  useEffect(() => {
    setOpenPanel(null);
    setMenuOpen(false);
  }, [pathname]);

  // Escape closes an open panel and returns focus to its caret.
  useEffect(() => {
    if (!openPanel) return;
    const onKey = (e: KeyboardEvent) => {
      if (e.key !== "Escape") return;
      const id = openPanel;
      setOpenPanel(null);
      headerRef.current?.querySelector<HTMLButtonElement>(`[data-caret="${id}"]`)?.focus();
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [openPanel]);

  useEffect(() => () => window.clearTimeout(closeTimer.current), []);

  const showPanel = (id: NavDestinationId, fromHover = false) => {
    window.clearTimeout(closeTimer.current);
    if (fromHover && openPanel !== id) hoverOpenedAt.current = Date.now();
    setOpenPanel(id);
  };
  const toggleFromCaret = (id: NavDestinationId) => {
    window.clearTimeout(closeTimer.current);
    const justHovered = Date.now() - hoverOpenedAt.current < 600;
    setOpenPanel((cur) => (cur === id && !justHovered ? null : id));
    hoverOpenedAt.current = 0;
  };
  const hidePanelSoon = () => {
    window.clearTimeout(closeTimer.current);
    closeTimer.current = window.setTimeout(() => setOpenPanel(null), PANEL_CLOSE_DELAY);
  };

  const handleLogout = async () => {
    await logout();
    navigate("/");
  };

  const pricedCount = Number(snapshot?.priced_listings ?? 0);
  const searchLabel =
    pricedCount > 0
      ? t("shell.header.searchCount", "Search {n} vehicles", { n: pricedCount.toLocaleString() })
      : t("shell.header.search", "Search vehicles");
  const isMac = typeof navigator !== "undefined" && /Mac|iPhone|iPad/.test(navigator.platform || navigator.userAgent);

  const panelDest = shownPanel ? NAV_DESTINATIONS.find((d) => d.id === shownPanel) ?? null : null;

  // Sliding hover highlight: positioned straight on the DOM (CSS vars), so
  // moving between destinations never re-renders React.
  const moveHoverPill = (target: HTMLElement) => {
    const list = listRef.current;
    if (!list) return;
    const entering = list.dataset.hovering !== "true";
    if (entering) list.dataset.snap = "true";
    list.style.setProperty("--mm-hover-x", `${target.offsetLeft}px`);
    list.style.setProperty("--mm-hover-w", `${target.offsetWidth}px`);
    list.dataset.hovering = "true";
    if (entering) window.requestAnimationFrame(() => window.requestAnimationFrame(() => delete list.dataset.snap));
  };
  const hideHoverPill = () => {
    const list = listRef.current;
    if (list) list.dataset.hovering = "false";
  };

  return (
    <header
      ref={headerRef}
      className="mm-header"
      data-solid="false"
      data-hidden="false"
      data-panel={openPanel ? "open" : undefined}
      style={{
        paddingLeft: "env(safe-area-inset-left, 0px)",
        paddingRight: "env(safe-area-inset-right, 0px)",
      }}
    >
      <div aria-hidden className="mm-header__bg" />
      <div className="mm-header__bar">
        <Link to="/" className="mm-header__brand" aria-label={t("nav.homeAria", "Motormila home")}>
          <BrandLogo size="nav" showTagline={false} />
        </Link>

        <nav
          className="mm-header__nav"
          aria-label={t("nav.primaryNavigation", "Primary navigation")}
          onPointerEnter={warmPanelImages}
          onFocusCapture={warmPanelImages}
        >
          <ul className="mm-header__list" ref={listRef} onPointerLeave={hideHoverPill}>
            <li aria-hidden className="mm-nav-hover" />
            {NAV_DESTINATIONS.map((dest) => {
              const active = isDestinationActive(dest, pathname);
              const hasPanel = Boolean(PANEL_IMAGES[dest.id]);
              return (
                <li
                  key={dest.id}
                  className="mm-header__item"
                  onPointerEnter={(e) => {
                    if (e.pointerType !== "mouse") return;
                    moveHoverPill(e.currentTarget);
                    if (hasPanel) showPanel(dest.id, true);
                  }}
                  onPointerLeave={hasPanel ? (e) => e.pointerType === "mouse" && hidePanelSoon() : undefined}
                >
                  <Link
                    to={dest.href}
                    className="mm-nav-link"
                    data-active={active ? "true" : undefined}
                    aria-current={active ? "page" : undefined}
                    onPointerEnter={() => prefetchRoute(dest.href)}
                  >
                    {label(dest)}
                  </Link>
                  {hasPanel ? (
                    <button
                      type="button"
                      className="mm-nav-caret"
                      data-caret={dest.id}
                      aria-expanded={openPanel === dest.id}
                      aria-controls="mm-header-panel"
                      aria-label={t("shell.header.showLinks", "Show {label} links", { label: label(dest) })}
                      onClick={() => toggleFromCaret(dest.id)}
                    >
                      <ChevronDown aria-hidden className="h-3.5 w-3.5" />
                    </button>
                  ) : null}
                </li>
              );
            })}
            <li className="mm-header__item" onPointerEnter={(e) => e.pointerType === "mouse" && moveHoverPill(e.currentTarget)}>
              <MoreMenu pathname={pathname} />
            </li>
          </ul>
        </nav>

        <div className="mm-header__end">
          <button
            type="button"
            className="mm-search"
            onClick={openCommandPalette}
            aria-label={`${searchLabel} ${isMac ? "⌘K" : "Ctrl K"}`}
          >
            <Search aria-hidden className="h-4 w-4 shrink-0" />
            <span className="mm-search__label num">{searchLabel}</span>
            <kbd aria-hidden className="mm-search__kbd" data-shortcut={isMac ? "⌘K" : "Ctrl K"} />
          </button>

          <ThemeToggle />
          <div className="hidden md:flex">
            <LocaleSwitcher />
          </div>
          <NotificationBell />

          {isAuthenticated && user ? (
            <DropdownMenu>
              <DropdownMenuTrigger asChild>
                <button type="button" className="mm-account" aria-label={t("shell.nav.account", "Your account")}>
                  <UserCircle2 aria-hidden className="h-[18px] w-[18px]" />
                  <span className="mm-account__name">{user.name || t("shell.nav.account", "Your account")}</span>
                  <ChevronDown aria-hidden className="h-3 w-3 opacity-60" />
                </button>
              </DropdownMenuTrigger>
              <DropdownMenuContent align="end" sideOffset={10} className="w-56">
                <DropdownMenuLabel className="text-caption font-medium text-muted-foreground">
                  {user.name ? <span className="block truncate text-footnote font-semibold text-foreground">{user.name}</span> : null}
                  {hasProAccess ? t("common.pro", "Pro") : t("shell.nav.freePlan", "Free plan")}
                </DropdownMenuLabel>
                {hasProAccess ? (
                  <DropdownMenuItem onSelect={() => navigate("/pro")}>
                    <Crown aria-hidden className="mr-2 h-3.5 w-3.5" /> {t("nav.proDashboard", "Pro Dashboard")}
                  </DropdownMenuItem>
                ) : null}
                <DropdownMenuItem onSelect={() => navigate("/profile")}>
                  <UserCircle2 aria-hidden className="mr-2 h-3.5 w-3.5" /> {t("nav.myListings", "My listings")}
                </DropdownMenuItem>
                <DropdownMenuItem onSelect={() => navigate("/settings")}>
                  <Settings aria-hidden className="mr-2 h-3.5 w-3.5" /> {t("nav.settings", "Settings")}
                </DropdownMenuItem>
                <DropdownMenuSeparator />
                <DropdownMenuItem onSelect={handleLogout} className="text-destructive focus:text-destructive">
                  <LogOut aria-hidden className="mr-2 h-3.5 w-3.5" /> {t("nav.signOut", "Sign out")}
                </DropdownMenuItem>
              </DropdownMenuContent>
            </DropdownMenu>
          ) : (
            <button type="button" className="mm-signin" onClick={() => setSignInOpen(true)}>
              {t("nav.signIn", "Sign In")}
            </button>
          )}

          <button
            type="button"
            className="mm-icon-btn lg:hidden"
            onClick={() => setMenuOpen(true)}
            aria-label={t("nav.openMenu", "Open menu")}
            aria-expanded={menuOpen}
            aria-controls="mm-site-menu"
          >
            <Menu aria-hidden className="h-5 w-5" />
          </button>
        </div>
      </div>

      {/* Mega panel (lg+) */}
      <div
        id="mm-header-panel"
        ref={panelRef}
        className="mm-panel"
        data-open={openPanel ? "true" : undefined}
        aria-hidden={openPanel ? undefined : true}
        onPointerEnter={(e) => e.pointerType === "mouse" && openPanel && showPanel(openPanel)}
        onPointerLeave={(e) => e.pointerType === "mouse" && hidePanelSoon()}
      >
        {panelDest ? <MegaPanel key={panelDest.id} dest={panelDest} pathname={pathname} onPick={() => setOpenPanel(null)} /> : null}
      </div>

      {/* Phone / tablet menu */}
      <Sheet open={menuOpen} onOpenChange={setMenuOpen}>
        <SheetContent id="mm-site-menu" side="right" className="mm-menu w-full max-w-none overflow-y-auto p-0 sm:max-w-md">
          <SheetTitle className="sr-only">{t("nav.navigationMenu", "Navigation menu")}</SheetTitle>
          <SheetDescription className="sr-only">{t("shell.header.menuDescription", "Every section of Motormila")}</SheetDescription>
          <div className="mm-menu__top">
            <BrandLogo size="nav" showTagline={false} />
          </div>
          <button
            type="button"
            className="mm-menu__search"
            onClick={() => {
              setMenuOpen(false);
              openCommandPalette();
            }}
          >
            <Search aria-hidden className="h-4 w-4" />
            <span className="num">{searchLabel}</span>
          </button>
          <div className="mm-menu__sections">
            {NAV_DESTINATIONS.map((dest) => (
              <section key={dest.id} className="mm-menu__section">
                <Link
                  to={dest.href}
                  className="mm-menu__heading"
                  data-active={isDestinationActive(dest, pathname) ? "true" : undefined}
                  aria-current={isDestinationActive(dest, pathname) ? "page" : undefined}
                >
                  {label(dest)}
                  <ArrowUpRight aria-hidden className="h-4 w-4 opacity-50" />
                </Link>
                <LinkList items={dest.items} pathname={pathname} compact />
              </section>
            ))}
            <section className="mm-menu__section">
              <p className="mm-menu__heading mm-menu__heading--static">{t("footer.more", "More")}</p>
              <LinkList items={MORE_LINKS} pathname={pathname} compact />
              <button
                type="button"
                className="mm-link mm-link--compact"
                onClick={() => {
                  setMenuOpen(false);
                  openFeedbackDialog();
                }}
              >
                <span className="mm-link__icon"><MessageSquare aria-hidden className="h-4 w-4" /></span>
                <span className="mm-link__title">{t("shell.nav.feedback", "Send feedback")}</span>
              </button>
            </section>
          </div>
          <div className="mm-menu__foot">
            <LocaleSwitcher showName />
            {isAuthenticated && user ? (
              <button type="button" className="mm-signin mm-signin--ghost" onClick={handleLogout}>
                <LogOut aria-hidden className="h-4 w-4" /> {t("nav.signOut", "Sign out")}
              </button>
            ) : (
              <button
                type="button"
                className="mm-signin"
                onClick={() => {
                  setMenuOpen(false);
                  setSignInOpen(true);
                }}
              >
                {t("nav.signIn", "Sign In")}
              </button>
            )}
          </div>
        </SheetContent>
      </Sheet>

      <SignInPortalModal open={signInOpen} onOpenChange={setSignInOpen} />
    </header>
  );
}

function MegaPanel({ dest, pathname, onPick }: { dest: NavDestination; pathname: string; onPick: () => void }) {
  const { t } = useAppPreferences();
  const image = PANEL_IMAGES[dest.id];
  const copy = PANEL_COPY[dest.id];
  return (
    <div className="mm-panel__inner">
      <Link to={dest.href} className="mm-panel__feature" onClick={onPick}>
        {image ? <img src={image} alt="" className="mm-panel__img" decoding="async" /> : null}
        <span aria-hidden className="mm-panel__scrim" />
        <span className="mm-panel__copy">
          <span className="mm-panel__eyebrow">{t(dest.labelKey, dest.fallback)}</span>
          {copy ? <span className="mm-panel__title">{t(copy.titleKey, copy.title)}</span> : null}
          {copy ? <span className="mm-panel__body">{t(copy.bodyKey, copy.body)}</span> : null}
        </span>
      </Link>
      <div className="mm-panel__links" onClick={onPick}>
        <LinkList items={dest.items} pathname={pathname} />
      </div>
    </div>
  );
}

function LinkList({ items, pathname, compact = false }: { items: NavLinkItem[]; pathname: string; compact?: boolean }) {
  const { t } = useAppPreferences();
  return (
    <ul className={compact ? "mm-links mm-links--compact" : "mm-links"}>
      {items.map((item) => {
        const Icon = item.icon;
        const active = pathname === item.href;
        return (
          <li key={item.key}>
            <Link
              to={item.href}
              className={cn("mm-link", compact && "mm-link--compact")}
              data-active={active ? "true" : undefined}
              aria-current={active ? "page" : undefined}
              onPointerEnter={() => prefetchRoute(item.href)}
            >
              <span className="mm-link__icon"><Icon className="h-4 w-4" /></span>
              <span className="min-w-0">
                <span className="mm-link__title">{t(item.labelKey, item.fallback)}</span>
                {!compact && item.detailKey ? (
                  <span className="mm-link__detail">{t(item.detailKey, item.detailFallback)}</span>
                ) : null}
              </span>
            </Link>
          </li>
        );
      })}
    </ul>
  );
}

function MoreMenu({ pathname }: { pathname: string }) {
  const { t } = useAppPreferences();
  const navigate = useNavigate();
  const active = MORE_LINKS.some((l) => l.href === pathname);
  return (
    <DropdownMenu>
      <DropdownMenuTrigger asChild>
        <button type="button" className="mm-nav-link mm-nav-link--button" data-active={active ? "true" : undefined}>
          {t("footer.more", "More")}
          <ChevronDown aria-hidden className="h-3.5 w-3.5 opacity-60" />
        </button>
      </DropdownMenuTrigger>
      <DropdownMenuContent align="start" sideOffset={14} className="w-72 p-1.5">
        {MORE_LINKS.map((item) => {
          const Icon = item.icon;
          return (
            <DropdownMenuItem key={item.key} onSelect={() => navigate(item.href)} className="items-start gap-3 rounded-control px-2.5 py-2">
              <Icon className="mt-0.5 h-4 w-4 shrink-0 text-muted-foreground" />
              <span className="min-w-0">
                <span className="block text-footnote font-semibold text-foreground">{t(item.labelKey, item.fallback)}</span>
                {item.detailKey ? <span className="block text-caption text-muted-foreground">{t(item.detailKey, item.detailFallback)}</span> : null}
              </span>
            </DropdownMenuItem>
          );
        })}
        <DropdownMenuSeparator />
        <DropdownMenuItem onSelect={() => openFeedbackDialog()} className="gap-3 rounded-control px-2.5 py-2">
          <MessageSquare className="h-4 w-4 text-muted-foreground" />
          <span className="text-footnote font-semibold text-foreground">{t("shell.nav.feedback", "Send feedback")}</span>
        </DropdownMenuItem>
      </DropdownMenuContent>
    </DropdownMenu>
  );
}

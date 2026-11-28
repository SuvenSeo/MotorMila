import { PrefetchLink } from "@/components/PrefetchLink";
import { useAppPreferences } from "@/lib/appPreferences";
import { MORE_LINKS, NAV_DESTINATIONS } from "@/lib/siteNav";
import "@/styles/page-templates.css";

const LEGAL = [
  { to: "/privacy", key: "footer.privacy", fallback: "Privacy Policy" },
  { to: "/terms", key: "footer.terms", fallback: "Terms of Use" },
  { to: "/cookies", key: "footer.cookies", fallback: "Cookie notice" },
  { to: "/removal", key: "footer.removal", fallback: "Remove a listing" },
  { to: "/delete-account", key: "footer.deleteAccount", fallback: "Delete my account" },
];

/**
 * Plain link grid above the pushpin footer: every section and tool in one
 * scan, for people and for search engines. Built from the same site map as
 * the header (lib/siteNav), so the two can never disagree.
 */
export default function FooterLinkGrid() {
  const { t } = useAppPreferences();
  const groups = [
    ...NAV_DESTINATIONS.map((d) => ({
      key: d.id,
      title: t(d.labelKey, d.fallback),
      links: d.items.filter((i) => !i.requiresAuth).map((i) => ({ to: i.href, label: t(i.labelKey, i.fallback) })),
    })).filter((g) => g.links.length),
    { key: "more", title: t("footer.more", "More"), links: MORE_LINKS.filter((i) => !i.requiresAuth).map((i) => ({ to: i.href, label: t(i.labelKey, i.fallback) })) },
    { key: "legal", title: t("footer.legal", "Legal"), links: LEGAL.map((l) => ({ to: l.to, label: t(l.key, l.fallback) })) },
  ];

  return (
    <nav className="pg-footgrid" aria-label={t("footer.navAria", "Footer navigation")}>
      <div className="pg-shell pg-footgrid__grid">
        {groups.map((g) => (
          <div key={g.key}>
            <p className="pg-footgrid__title">{g.title}</p>
            <ul className="pg-footgrid__list">
              {g.links.map((l) => (
                <li key={l.to}>
                  <PrefetchLink to={l.to}>{l.label}</PrefetchLink>
                </li>
              ))}
            </ul>
          </div>
        ))}
      </div>
    </nav>
  );
}

import type { CSSProperties, ReactNode } from "react";
import { AtmosphericImage } from "@/components/AtmosphericImage";
import type { VisualAsset } from "@/lib/visualAssets";
import { cn } from "@/lib/utils";
import { StatStrip, type StatItem } from "./PageSection";
import "@/styles/page-templates.css";

type HeroCopy = {
  eyebrow?: ReactNode;
  /** Headline lead (ink). */
  title: ReactNode;
  /** Optional continuation on its own line, in the muted tone (two-tone headline). */
  accent?: ReactNode;
  body?: ReactNode;
  /** Free slot under the body: a search, a model picker, a form row. */
  children?: ReactNode;
  /** Buttons / links. */
  actions?: ReactNode;
  stats?: StatItem[];
  className?: string;
};

type PhotoHeroProps = HeroCopy & {
  variant: "photo";
  image: VisualAsset;
  imagePosition?: string;
  /** Live caption bottom right (desktop) — data about what the photo shows. */
  caption?: ReactNode;
  /** "full" for hubs and marketing; "short" for tools, accounts and documents, so the work starts sooner. */
  size?: "full" | "short";
};

type SplitHeroProps = HeroCopy & {
  variant: "split";
  /** A photo… */
  image?: VisualAsset;
  imagePosition?: string;
  caption?: ReactNode;
  /** …or any visual (a live chart card) in the right column. */
  media?: ReactNode;
};

type CompactHeroProps = HeroCopy & { variant: "compact" };

export type PageHeroProps = PhotoHeroProps | SplitHeroProps | CompactHeroProps;

function Copy({ eyebrow, title, accent, body, children, actions, stats, statsTone }: HeroCopy & { statsTone?: "photo" }) {
  return (
    <div className="pg-hero__copy">
      {eyebrow ? <p className="pg-eyebrow">{eyebrow}</p> : null}
      <h1 className="pg-hero__title">
        {title}
        {accent ? <span className="pg-hero__accent">{accent}</span> : null}
      </h1>
      {body ? <p className="pg-hero__body">{body}</p> : null}
      {children ? <div className="pg-hero__slot">{children}</div> : null}
      {actions ? <div className="pg-hero__actions">{actions}</div> : null}
      {stats?.length ? <StatStrip items={stats} tone={statsTone} /> : null}
    </div>
  );
}

/**
 * Page hero — three variants, one type system (Phase 0 templates).
 *
 * - `photo`: full-bleed house photograph under a scrim, white type, header
 *   runs transparent over it ([data-nav-stage="photo"]). Hubs and marketing.
 * - `split`: copy left, a rounded photo or live visual right, on the page
 *   surface. Price and insight pages.
 * - `compact`: a short band for tools and flows, so the inputs start high.
 *
 * Copy rises in on arrival (premium-motion), the photo drifts on scroll;
 * both stop under reduced motion. Nothing is hidden behind a timer for more
 * than the one-second intro.
 */
export function PageHero(props: PageHeroProps) {
  if (props.variant === "photo") {
    const { image, imagePosition = "65% 50%", caption, size = "full", className, ...copy } = props;
    return (
      <section
        data-nav-stage="photo"
        data-size={size}
        className={cn("pg-hero pg-hero--photo theme-photo -mt-[var(--nav-offset)]", className)}
      >
        <AtmosphericImage
          src={image.src}
          srcSm={image.srcSm}
          className="pg-hero__img"
          style={{ objectPosition: imagePosition } as CSSProperties}
          priority
          sizes="100vw"
        />
        <div aria-hidden className="pg-hero__scrim" />
        <div className="pg-shell pg-hero__inner">
          <Copy {...copy} statsTone="photo" />
          {caption ? <div className="pg-hero__caption">{caption}</div> : null}
        </div>
      </section>
    );
  }

  if (props.variant === "split") {
    const { image, imagePosition = "50% 50%", caption, media, className, ...copy } = props;
    return (
      <section className={cn("pg-hero pg-hero--split", className)}>
        <div className="pg-shell pg-hero__grid">
          <Copy {...copy} />
          <div className="pg-hero__media">
            {media ??
              (image ? (
                <figure className="pg-hero__figure">
                  <AtmosphericImage
                    src={image.src}
                    srcSm={image.srcSm}
                    style={{ objectPosition: imagePosition } as CSSProperties}
                    priority
                    sizes="(min-width: 1024px) 45vw, 100vw"
                  />
                  {caption ? <figcaption className="pg-hero__figcaption">{caption}</figcaption> : null}
                </figure>
              ) : null)}
          </div>
        </div>
      </section>
    );
  }

  const { className, ...copy } = props;
  return (
    <header className={cn("pg-hero pg-hero--compact", className)}>
      <div className="pg-shell">
        <Copy {...copy} />
      </div>
    </header>
  );
}

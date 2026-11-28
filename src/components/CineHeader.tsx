import type { ReactNode } from "react";
import { PageHero } from "@/components/page/PageHero";
import { visuals, type VisualAsset } from "@/lib/visualAssets";
// Page bodies still use cine-* helpers (cine-display, cine-panel…) until each
// page is moved fully onto the kit.
import "@/styles/cinematic-pages.css";

type CineHeaderProps = {
  eyebrow: ReactNode;
  /** Headline lead, then a muted second line (`accent`). */
  lead: ReactNode;
  accent?: ReactNode;
  body?: ReactNode;
  /** The house photograph behind the hero. */
  image?: VisualAsset;
  imagePosition?: string;
  /** Live data about what the photo shows (bottom right on desktop). */
  caption?: ReactNode;
  children?: ReactNode;
  className?: string;
  /** Task pages (tools): the short photo hero so the form starts sooner. */
  compact?: boolean;
};

/**
 * Legacy page-header API, now rendered as the full-bleed photo hero from the
 * page kit (components/page/PageHero). Every page gets a real photograph under
 * a scrim, white type and a transparent header; tools get the short variant.
 */
export function CineHeader({ eyebrow, lead, accent, body, image, imagePosition, caption, children, className, compact = false }: CineHeaderProps) {
  return (
    <PageHero
      variant="photo"
      size={compact ? "short" : "full"}
      image={image ?? visuals.pageHomeHeroNight}
      imagePosition={imagePosition}
      caption={caption}
      eyebrow={eyebrow}
      title={lead}
      accent={accent}
      body={body}
      className={className}
    >
      {children}
    </PageHero>
  );
}

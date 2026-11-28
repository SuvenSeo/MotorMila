import { Car as CarIcon } from "lucide-react";
import { Button } from "@/components/ui/button";
import { useAppPreferences } from "@/lib/appPreferences";

/** The three screens a listing shows instead of the page: loading, load failure, and not found. */
export function ListingState({
  kind,
  onRetry,
  onHome,
}: {
  kind: "loading" | "error" | "notFound";
  onRetry?: () => void;
  onHome?: () => void;
}) {
  const { t } = useAppPreferences();

  if (kind === "loading") {
    return (
      <div className="min-h-screen">
        <div className="mx-auto max-w-[1320px] animate-pulse space-y-6 px-5 py-16 sm:px-6">
          <div className="skeleton-shimmer h-4 w-28 rounded" />
          <div className="skeleton-shimmer h-10 w-2/3 rounded" />
          <div className="grid gap-6 lg:grid-cols-[1.7fr_1fr]">
            <div className="skeleton-shimmer h-[320px] rounded-[2rem]" />
            <div className="skeleton-shimmer h-[320px] rounded-[2rem]" />
          </div>
        </div>
      </div>
    );
  }

  if (kind === "error") {
    return (
      <div className="flex min-h-[70vh] items-center justify-center px-5">
        <div className="max-w-sm text-center" role="alert">
          <h1 className="font-display text-title3 font-semibold">{t("listing.loadFailed", "This listing couldn't load")}</h1>
          <p className="mt-2 text-body text-muted-foreground">
            {t("listing.retryBody", "Check your connection and try again. This does not mean the listing was removed.")}
          </p>
          <div className="mt-5 flex justify-center gap-3">
            <Button onClick={onRetry}>{t("common.retry", "Try again")}</Button>
            <Button variant="secondary" onClick={onHome}>
              {t("listing.returnInventory", "Return to inventory")}
            </Button>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="flex min-h-[70vh] items-center justify-center px-5">
      <div className="text-center">
        <CarIcon className="mx-auto mb-4 h-8 w-8 text-muted-foreground" />
        <p className="text-caption font-medium text-muted-foreground">{t("listing.unavailable", "Unavailable")}</p>
        <h1 className="mt-2 font-display text-title3 font-semibold text-foreground">{t("listing.notFound", "Listing not found")}</h1>
        <p className="mt-2 max-w-sm text-caption text-muted-foreground">
          {t("listing.notFoundBody", "The source may have removed it or the ID is no longer in the live index.")}
        </p>
        <Button type="button" className="mt-5" onClick={onHome}>
          {t("listing.returnInventory", "Return to inventory")}
        </Button>
      </div>
    </div>
  );
}

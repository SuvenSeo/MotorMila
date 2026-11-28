import { useEffect, useRef, useState } from "react";
import { Link } from "react-router-dom";
import { ArrowUpRight } from "lucide-react";
import { getMakeModelInsight } from "@/services/api";
import type { MakeModelInsight } from "@/types/car";
import { Skeleton } from "@/components/ui/skeleton";
import { useAppPreferences } from "@/lib/appPreferences";
import { DistrictRanking } from "@/components/hub/DistrictRanking";
import "@/styles/trends.css";

/**
 * Where a lane is listed: districts ranked by ads, a bar for share of the
 * lane's ads and each district's average asking price. The lowest average
 * (with enough ads to mean something) is marked.
 */
export function LaneDistricts({
  make,
  model,
  current,
  onLoaded,
}: {
  make: string;
  model: string;
  /** A district to mark as "this ad's" (listing page). Compared case-insensitively. */
  current?: string | null;
  /** The model's insight, once it has loaded (the listing page reads its averages). */
  onLoaded?: (insight: MakeModelInsight) => void;
}) {
  const { t } = useAppPreferences();
  const [data, setData] = useState<MakeModelInsight | null>(null);
  const [state, setState] = useState<"loading" | "ready" | "error">("loading");
  // Held in a ref so a parent's inline callback never re-runs the fetch.
  const loadedRef = useRef(onLoaded);
  loadedRef.current = onLoaded;

  useEffect(() => {
    if (!make || !model) return;
    let cancelled = false;
    setState("loading");
    getMakeModelInsight(make, model)
      .then((d) => {
        if (cancelled) return;
        setData(d);
        setState("ready");
        loadedRef.current?.(d);
      })
      .catch(() => {
        if (!cancelled) setState("error");
      });
    return () => {
      cancelled = true;
    };
  }, [make, model]);

  const lane = `${make} ${model}`;

  if (state === "loading") {
    return (
      <div className="tr-districts" aria-busy="true">
        {Array.from({ length: 5 }, (_, i) => (
          <Skeleton key={i} shape="row" className="h-12" />
        ))}
      </div>
    );
  }

  if (state === "error" || !(data?.top_districts ?? []).some((d) => d.district && d.count > 0)) {
    return <p className="tr-note">{t("trends.districts.empty", "No district breakdown for {lane} yet.", { lane })}</p>;
  }

  return (
    <div>
      <DistrictRanking rows={data?.top_districts ?? []} current={current} label={t("trends.districts.title", "Where it's listed")} />
      <Link to={`/cars/${encodeURIComponent(make.toLowerCase())}/${encodeURIComponent(model.toLowerCase())}`} className="tr-more">
        {t("trends.districts.hub", "Open the {lane} page", { lane })}
        <ArrowUpRight aria-hidden className="h-4 w-4" />
      </Link>
    </div>
  );
}

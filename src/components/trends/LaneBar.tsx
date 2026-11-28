import type { ReactNode } from "react";
import { Lock, RotateCcw } from "lucide-react";
import { Link } from "react-router-dom";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { useAppPreferences } from "@/lib/appPreferences";
import { SRI_LANKA_DISTRICTS } from "@/data/districts";
import "@/styles/trends.css";

type Option = { value: string; label: string };

function Field({ id, label, children }: { id: string; label: string; children: ReactNode }) {
  return (
    <div className="tr-lane__field">
      <label htmlFor={id} className="tr-lane__label">
        {label}
      </label>
      {children}
    </div>
  );
}

function LaneSelect({
  id,
  value,
  onChange,
  options,
  placeholder,
  disabled,
}: {
  id: string;
  value: string;
  onChange: (v: string) => void;
  options: Option[];
  placeholder?: string;
  disabled?: boolean;
}) {
  return (
    <Select value={value} onValueChange={onChange} disabled={disabled}>
      <SelectTrigger id={id} className="tr-lane__trigger">
        <SelectValue placeholder={placeholder} />
      </SelectTrigger>
      <SelectContent>
        {options.map((o) => (
          <SelectItem key={o.value} value={o.value}>
            {o.label}
          </SelectItem>
        ))}
      </SelectContent>
    </Select>
  );
}

/**
 * The Trends lane picker, set on glass over the hero photo: make and model
 * choose the car, condition and district narrow it (Pro). One bar on desktop,
 * a 2×2 card on phones.
 */
export function LaneBar({
  makes,
  models,
  make,
  model,
  condition,
  district,
  fullAccess,
  onChange,
  onReset,
}: {
  makes: string[];
  models: string[];
  make: string;
  model: string;
  condition: string;
  district: string;
  fullAccess: boolean;
  onChange: (patch: Partial<Record<"make" | "model" | "condition" | "district", string>>) => void;
  onReset?: () => void;
}) {
  const { t } = useAppPreferences();
  const locked = (
    <Link to="/pricing" className="tr-lane__locked">
      <Lock aria-hidden className="h-3.5 w-3.5" />
      {t("trends.lane.pro", "With Pro")}
    </Link>
  );

  return (
    <div className="tr-lane" role="group" aria-label={t("trends.section.lane", "Choose a lane")}>
      <Field id="t-make" label={t("common.make", "Make")}>
        <LaneSelect
          id="t-make"
          value={make}
          onChange={(v) => onChange({ make: v, model: "" })}
          options={makes.map((m) => ({ value: m, label: m }))}
          placeholder={t("common.selectMake", "Select make")}
        />
      </Field>
      <Field id="t-model" label={t("common.model", "Model")}>
        <LaneSelect
          id="t-model"
          value={model}
          onChange={(v) => onChange({ model: v })}
          options={models.map((m) => ({ value: m, label: m }))}
          placeholder={t("common.selectModel", "Select model")}
          disabled={!make || !models.length}
        />
      </Field>
      <Field id="t-cond" label={t("common.condition", "Condition")}>
        {fullAccess ? (
          <LaneSelect
            id="t-cond"
            value={condition}
            onChange={(v) => onChange({ condition: v })}
            options={[
              { value: "all", label: t("common.any", "Any") },
              { value: "used", label: t("condition.used", "Used") },
              { value: "reconditioned", label: t("condition.reconditioned", "Reconditioned") },
              { value: "brand_new", label: t("condition.brandNew", "Brand New") },
            ]}
          />
        ) : (
          locked
        )}
      </Field>
      <Field id="t-dist" label={t("common.district", "District")}>
        {fullAccess ? (
          <LaneSelect
            id="t-dist"
            value={district}
            onChange={(v) => onChange({ district: v })}
            options={[{ value: "all", label: t("trends.allLk", "All Sri Lanka") }, ...SRI_LANKA_DISTRICTS.map((d) => ({ value: d, label: d }))]}
          />
        ) : (
          locked
        )}
      </Field>
      {onReset ? (
        <button type="button" className="tr-lane__reset" onClick={onReset} aria-label={t("trends.resetFilters", "Reset filters")}>
          <RotateCcw aria-hidden className="h-4 w-4" />
        </button>
      ) : null}
    </div>
  );
}

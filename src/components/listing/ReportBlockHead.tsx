import type { ReactNode } from "react";

/** Title and one-line question for a listing report block (price check, specs…). */
export function ReportBlockHead({ id, title, description }: { id: string; title: ReactNode; description?: ReactNode }) {
  return (
    <header className="lp-block__head">
      <h2 id={`${id}-title`} className="lp-block__title">
        {title}
      </h2>
      {description ? <p className="lp-block__desc">{description}</p> : null}
    </header>
  );
}

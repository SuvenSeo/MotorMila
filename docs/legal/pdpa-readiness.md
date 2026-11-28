# PDPA readiness (Sri Lanka Personal Data Protection Act No. 9 of 2022, as amended)

> Working document, not legal advice. Core controller/processor duties are
> reported to apply from **1 January 2027**; confirm the date in the current
> government gazette, and have a Sri Lankan attorney review this file and
> `src/pages/PrivacyPolicy.tsx` before relying on them.

## 1. Controller and contact

| Item | Status |
|---|---|
| Controller name | **TODO**: `CONTROLLER_NAME` in `src/components/money/LegalPageShell.tsx` still has `[COMPANY NAME]` / `[REG. NO.]` placeholders. |
| Privacy / DPO contact | `hello@ardenostudio.com` (`PRIVACY_EMAIL`). Name a person as DPO and record them here. |
| Public notice | `/privacy` (Privacy Policy). Currently `noindex` in `public/_headers` pending legal review. |

## 2. Record of processing (ROPA)

| Data | Purpose | Legal basis | Where stored | Retention |
|---|---|---|---|---|
| Listing facts from public sites (make, model, year, price, mileage, district, link) | Price statistics, deal scores | Legitimate interests | Neon (US), merged SQLite on GitHub Releases + Cloudflare R2 | While live; link removed 90 days after the ad disappears |
| Seller names / phones from source sites | **Not collected**: scrapers keep vehicle facts only; buyers contact sellers on the source ad | n/a | n/a | n/a |
| Your own ads: contact name/phone, photos, text | Publish the ad | Contract | Neon; photos in R2. **Never** in public dumps (see section 4) | Until the ad/account is deleted |
| Account: email, name, password hash, plan, sign-in times | Provide the service | Contract | Neon (or dedicated auth store) | Account lifetime; deleted within 14 days of a request |
| Alerts: saved searches, phone / Telegram / email for alerts | Send alerts | Consent | Neon | Until withdrawn or account deleted |
| Leads (leasing/inspection/insurance) incl. consent text + time | Pass to the named partner | Consent | Neon | 12 months (`pdpa-retention.yml`) |
| Payments: order, plan, amount, status (no card data) | Billing, accounting | Contract, legal duty | Neon; PayHere; Google Play | 6 years |
| Legal / removal / deletion requests | Handle data-subject rights | Legal duty | Neon | 3 years (`pdpa-retention.yml`) |
| Push tokens / web-push subscriptions | Notifications | Consent | Neon; Google FCM | Until unsubscribed / account deleted |
| Security logs, error reports | Security, debugging | Legitimate interests | Hugging Face logs; Sentry | Up to 90 days |
| Chat questions | Answer the question | Legitimate interests / contract | Sent to Groq; not stored by MotorMila | Not retained by us |

## 3. Processors and cross-border transfers

All of these store or process data outside Sri Lanka. For each, file the
provider's DPA / standard contractual clauses here and keep them current.

| Processor | Role | Region | DPA on file |
|---|---|---|---|
| Neon | Primary Postgres | US | TODO |
| Hugging Face | API hosting + logs | US/EU | TODO |
| Cloudflare (Pages, R2, network) | Web hosting, storage | Global | TODO |
| PayHere | Payments | LK | TODO |
| Google (Play Billing, FCM, Firebase) | Android billing, push | Global | TODO |
| SendGrid (Twilio) | Email | US | TODO |
| Twilio | WhatsApp alerts | US | TODO |
| Telegram | Telegram alerts | Global | n/a (user-initiated) |
| Groq | Chat assistant LLM | US | TODO |
| Sentry | Error tracking | US/EU | TODO |
| GitHub | CI, release assets (public catalog only) | US | TODO |

## 4. Public data artifacts must contain no personal data

The merged catalog DB is public (R2 `snapshots/latest/merged-motormila.db.gz`,
the `merged-db` release, `neon-export-*` releases). Controls:

* `backend/scripts/ops/scrub_public_dump.py` runs in `manus-to-live.yml`
  before every export/publish: wipes all user/PII tables, NULLs
  `car_listings.contact_name/contact_phone/owner_user_id`, zeroes freed pages
  (`secure_delete`), and **fails the run** if anything personal remains.
* `export_neon_to_sqlite.py` and `merge_sqlite_dump.py` never copy those
  columns.
* **TODO (one-off):** older `neon-export-*` release assets and old R2 copies
  published before this change may still contain contact details of
  user-submitted ads. Delete those old release assets.

## 5. Data-subject rights

| Right | How |
|---|---|
| Access / portability | `GET /api/v1/auth/me/export` (signed in). TODO: add a "Download my data" button in Settings. |
| Erasure | `DELETE /api/v1/auth/me`; `/delete-account`; `/removal` form for listings |
| Correction, objection, consent withdrawal | Email the privacy contact; alert channels in Settings |
| Deadline | Reply within 21 working days; listing removals within 72 hours |
| Identity check | Before acting on an emailed or `/legal/account-deletion` request, confirm by replying to the account email |

## 6. Breach response runbook

1. Contain: rotate the exposed secret (HF Space secrets, `AUTH_TOKEN_SECRET`,
   R2 / Cloudflare tokens, `HOT_DATABASE_URL`), revoke sessions (bump
   `token_version`), take the affected artifact down.
2. Assess within 24 h: what data, how many people, how likely is harm.
3. Notify the Data Protection Authority and affected users when the risk is
   high, as the PDPA breach rules require; keep a dated log here even when
   you decide not to notify.
4. Fix the root cause and add a test / CI guard.

## 7. Open items before 1 Jan 2027

- [ ] Fill in the controller name and registration number.
- [ ] Name the DPO.
- [ ] Collect processor DPAs (section 3).
- [ ] Delete old public dumps that predate the scrub (section 4).
- [ ] Run `pdpa-retention.yml` once as a dry run, check it, then enable apply.
- [ ] Add the "Download my data" button.
- [ ] Lawyer review, then remove `noindex` from `/privacy` and `/terms`.

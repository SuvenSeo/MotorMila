import { defineConfig, type Plugin, type Rollup } from "vite";

type OutputBundle = Rollup.OutputBundle;
type OutputChunk = Rollup.OutputChunk;
import react from "@vitejs/plugin-react-swc";
import path from "path";
import { isAllowedImageHost } from "./functions/img";

/**
 * Dev-only stand-in for the `/img` Pages Function (functions/img.ts), which
 * the Vite dev server doesn't run. Without it the listing gallery's WebGL
 * morph can never load a texture locally, so it can't be tested before
 * deploy. Same host allowlist as production; not an open proxy.
 */
function devImageProxy(): Plugin {
  return {
    name: "motormila-dev-img-proxy",
    apply: "serve",
    configureServer(server) {
      server.middlewares.use("/img", async (req, res) => {
        const raw = new URL(req.url ?? "", "http://dev.local").searchParams.get("u");
        let target: URL;
        try {
          target = new URL(String(raw));
        } catch {
          res.statusCode = 400;
          res.end();
          return;
        }
        if (!/^https?:$/.test(target.protocol) || !isAllowedImageHost(target.hostname)) {
          res.statusCode = 403;
          res.end();
          return;
        }
        try {
          const upstream = await fetch(target, { headers: { "user-agent": "Mozilla/5.0 (Motormila dev image proxy)" } });
          res.statusCode = upstream.status;
          res.setHeader("Content-Type", upstream.headers.get("content-type") ?? "image/jpeg");
          res.setHeader("Access-Control-Allow-Origin", "*");
          res.setHeader("Cache-Control", "public, max-age=3600");
          res.end(Buffer.from(await upstream.arrayBuffer()));
        } catch {
          res.statusCode = 502;
          res.end();
        }
      });
    },
  };
}

/**
 * Route-aware early hints, injected into index.html at build time.
 *
 * The SPA shell is the same HTML for every URL, and the route chunk + LCP
 * photo are only discovered after the ~150 kB entry has run. A tiny inline
 * script in <head> looks at location.pathname and adds, before any JS:
 * - modulepreload for the matching route chunk and its static imports
 *   (home → Dashboard, /listing/:id → ListingDetail), and
 * - on "/", a high-priority preload of the first home-hero photo with the
 *   SAME srcset/sizes HeroSlideshow renders (so the browser picks the same
 *   file): assets/hero/hero-colombo*.webp.
 */
function routeEarlyHints(): Plugin {
  const ROUTES: Array<{ test: string; page: string }> = [
    { test: 'p==="/"', page: "src/pages/Dashboard.tsx" },
    { test: 'p.indexOf("/listing/")===0', page: "src/pages/ListingDetail.tsx" },
  ];
  // First slide of the home photo hero (src/components/home/HeroSlideshow.tsx).
  const HERO_SM = "hero-colombo-sm.webp";
  const HERO_LG = "hero-colombo.webp";

  function chunkFor(bundle: OutputBundle, page: string): OutputChunk | undefined {
    const chunks = Object.values(bundle).filter((f): f is OutputChunk => f.type === "chunk");
    const norm = (id: string) => id.replace(/\\/g, "/");
    // Rollup leaves facadeModuleId null when it merges a dynamic entry with
    // shared modules (Dashboard), so fall back to the chunk that holds the page.
    return (
      chunks.find((f) => !!f.facadeModuleId && norm(f.facadeModuleId).endsWith(page)) ??
      chunks.find((f) => f.isDynamicEntry && f.moduleIds.some((id) => norm(id).endsWith(page)))
    );
  }

  function staticClosure(bundle: OutputBundle, root: OutputChunk, skip: Set<string>): string[] {
    const out: string[] = [];
    const seen = new Set<string>();
    const walk = (c: OutputChunk) => {
      if (seen.has(c.fileName)) return;
      seen.add(c.fileName);
      if (!skip.has(c.fileName)) out.push(c.fileName);
      for (const imp of c.imports) {
        const next = bundle[imp];
        if (next && next.type === "chunk") walk(next);
      }
    };
    walk(root);
    return out;
  }

  function assetFile(bundle: OutputBundle, name: string): string | undefined {
    for (const f of Object.values(bundle)) {
      if (f.type !== "asset") continue;
      const names = (f as { names?: string[]; name?: string }).names ?? [];
      if (names.includes(name) || (f as { name?: string }).name === name) return f.fileName;
    }
    return undefined;
  }

  return {
    name: "motormila-route-early-hints",
    apply: "build",
    transformIndexHtml: {
      order: "post",
      handler(html, ctx) {
        const bundle = ctx.bundle;
        if (!bundle) return html;
        // Chunks the entry already modulepreloads (or is) don't need a hint.
        const entry = Object.values(bundle).find((f): f is OutputChunk => f.type === "chunk" && f.isEntry);
        const skip = new Set<string>(entry ? staticClosure(bundle, entry, new Set()) : []);
        const cases: string[] = [];
        for (const r of ROUTES) {
          const chunk = chunkFor(bundle, r.page);
          if (!chunk) continue;
          const files = staticClosure(bundle, chunk, skip);
          if (files.length) cases.push(`if(${r.test})m(${JSON.stringify(files)});`);
        }
        const sm = assetFile(bundle, HERO_SM);
        const lg = assetFile(bundle, HERO_LG);
        const hero =
          sm && lg
            ? `if(p==="/"){var l=d.createElement("link");l.rel="preload";l.as="image";l.type="image/webp";l.setAttribute("imagesrcset","/${sm} 960w, /${lg} 1600w");l.setAttribute("imagesizes","100vw");l.setAttribute("fetchpriority","high");d.head.appendChild(l);}`
            : "";
        if (!cases.length && !hero) return html;
        const script =
          `<script>(function(){try{var d=document,p=location.pathname;` +
          `function m(a){for(var i=0;i<a.length;i++){var l=d.createElement("link");l.rel="modulepreload";l.crossOrigin="";l.href="/"+a[i];d.head.appendChild(l);}}` +
          hero +
          cases.join("") +
          `}catch(e){}})();</script>`;
        return html.replace("</head>", `    ${script}\n  </head>`);
      },
    },
  };
}

export default defineConfig({
  server: {
    host: "::",
    port: 8080,
    proxy: {
      "/api": {
        target: "http://127.0.0.1:8000",
        changeOrigin: true,
      },
    },
  },
  plugins: [react(), routeEarlyHints(), devImageProxy()],
  resolve: {
    alias: {
      "@": path.resolve(__dirname, "./src"),
    },
  },
  build: {
    // Silhouette AVIF/WebP pairs are 2.7-3.9 kB, so the 4096-byte default
    // inlined them as base64 into vehicleSilhouette-*.js — uncacheable, and
    // decoded synchronously on the home/listing/Make first paint. Under 1 kB
    // (true icons) still inlines; everything else becomes a cacheable file.
    assetsInlineLimit: 1024,
    rollupOptions: {
      output: {
        manualChunks(id) {
          const nid = id.replace(/\\/g, "/");
          // Tiny helpers used everywhere (vite's preload helper, commonjs
          // interop, class-name utils). Without an explicit home rollup hoists
          // them into whichever vendor chunk first imports them -- which made
          // the entry statically import (and modulepreload) pdf-vendor and
          // chart-vendor on every page.
          if (
            nid.includes("vite/preload-helper") ||
            nid.includes("commonjsHelpers") ||
            nid.includes("node_modules/clsx") ||
            nid.includes("node_modules/tailwind-merge") ||
            nid.includes("node_modules/class-variance-authority")
          ) {
            return "core";
          }
          if (
            nid.includes("node_modules/react/") ||
            nid.includes("node_modules/react-dom/") ||
            nid.includes("node_modules/react-router")
          ) {
            return "react-vendor";
          }
          if (nid.includes("@tanstack/react-query")) {
            return "query-vendor";
          }
          if (nid.includes("@tanstack/react-table")) {
            return "table-vendor";
          }
          if (nid.includes("@radix-ui") || nid.includes("lucide-react")) {
            return "ui-vendor";
          }
          if (nid.includes("recharts") || nid.includes("d3-")) {
            return "chart-vendor";
          }
          if (nid.includes("leaflet") || nid.includes("react-leaflet")) {
            return "map-vendor";
          }
          if (nid.includes("node_modules/ogl/") || nid.includes("node_modules/gsap/")) {
            return "webgl-vendor";
          }
          if (nid.includes("embla-carousel")) {
            return "carousel-vendor";
          }
          if (nid.includes("yet-another-react-lightbox")) {
            return "lightbox-vendor";
          }
          if (nid.includes("node_modules/cmdk/")) {
            return "cmdk-vendor";
          }
          if (nid.includes("framer-motion") || nid.includes("node_modules/motion/")) {
            return "motion-vendor";
          }
          if (
            nid.includes("node_modules/jspdf") ||
            nid.includes("html2canvas") ||
            nid.includes("dompurify")
          ) {
            return "pdf-vendor";
          }
          if (nid.includes("node_modules/docx") || nid.includes("file-saver")) {
            return "report-vendor";
          }
          if (nid.includes("node_modules/zod") || nid.includes("@hookform")) {
            return "form-vendor";
          }
          if (
            nid.endsWith("/src/locales/en.ts") ||
            nid.endsWith("/src/locales/listing.ts") ||
            nid.endsWith("/src/locales/shell.ts") ||
            nid.endsWith("/src/locales/features.ts") ||
            nid.endsWith("/src/locales/data.ts") ||
            nid.endsWith("/src/locales/tools.ts") ||
            nid.endsWith("/src/locales/account.ts") ||
            nid.endsWith("/src/locales/strings.ts") ||
            nid.endsWith("/src/locales/content.ts")
          ) {
            return "locale-en";
          }
          if (nid.includes("/src/locales/si/") || nid.endsWith("/src/locales/si.ts")) {
            return "locale-si";
          }
          if (nid.includes("/src/locales/ta/") || nid.endsWith("/src/locales/ta.ts")) {
            return "locale-ta";
          }
        },
      },
    },
  },
});

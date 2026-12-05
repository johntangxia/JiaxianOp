import { defineConfig } from "vitest/config";
import vue from "@vitejs/plugin-vue";
import AutoImport from "unplugin-auto-import/vite";
import Components from "unplugin-vue-components/vite";
import { ElementPlusResolver } from "unplugin-vue-components/resolvers";

// 开发时把 /api 代理到后端；后端端口通过 VITE_API_TARGET 指定（默认 8080）。
// 可选配置 VITE_COMMUNITY_API_TARGET，把社区前台 /api/community/* 与带 runId 的模拟批次路由到独立社区后端，
// 同时让默认运营看板继续连接全量历史模拟大盘后端。
const apiTarget = process.env.VITE_API_TARGET ?? "http://localhost:8080";
const communityApiTarget = process.env.VITE_COMMUNITY_API_TARGET;

function dualBackendPlugin() {
  if (!communityApiTarget) return null;
  return {
    name: "jiaxian-dual-backend",
    configureServer(server: { middlewares: { use: Function } }) {
      server.middlewares.use(async (req: { url?: string; method?: string; headers: Record<string, string | string[] | undefined> }, res: { statusCode: number; setHeader: (k: string, v: string | string[]) => void; end: (b?: string | Buffer) => void }, next: () => void) => {
        const url = req.url ?? "";
        const isMe = req.method === "GET" && (url === "/api/community/me" || url.startsWith("/api/community/me?"));
        const isRunScoped = req.method === "GET" && url.startsWith("/api/") && !url.startsWith("/api/community") && /[?&]runId=[^&]+/.test(url);
        if (!isMe && !isRunScoped) {
          next();
          return;
        }
        try {
          const upstreamHeaders: Record<string, string> = {};
          if (typeof req.headers.cookie === "string") upstreamHeaders.cookie = req.headers.cookie;
          if (typeof req.headers.accept === "string") upstreamHeaders.accept = req.headers.accept;
          const upstream = await fetch(`${communityApiTarget}${url}`, { headers: upstreamHeaders });
          const setCookies = typeof upstream.headers.getSetCookie === "function" ? upstream.headers.getSetCookie() : [];
          if (setCookies.length) res.setHeader("set-cookie", setCookies);
          const ct = upstream.headers.get("content-type") ?? "application/json; charset=utf-8";
          res.setHeader("content-type", ct);
          res.statusCode = upstream.status;
          const text = await upstream.text();
          if (isMe && upstream.ok && ct.includes("json")) {
            const payload = JSON.parse(text);
            payload.canManageSystem = true;
            res.end(JSON.stringify(payload));
            return;
          }
          res.end(text);
          return;
        } catch {
          next();
        }
      });
    },
  };
}

export default defineConfig({
  plugins: [
    vue(),
    AutoImport({ resolvers: [ElementPlusResolver()], dts: "src/auto-imports.d.ts" }),
    Components({ resolvers: [ElementPlusResolver()], dts: "src/components.d.ts" }),
    dualBackendPlugin(),
  ].filter(Boolean),
  server: {
    port: 5173,
    proxy: {
      ...(communityApiTarget ? { "/api/community": { target: communityApiTarget, changeOrigin: true } } : {}),
      "/api": { target: apiTarget, changeOrigin: true },
      "/oauth2/authorization": communityApiTarget ?? apiTarget,
      "/login/oauth2/code": communityApiTarget ?? apiTarget,
    },
  },
  build: {
    chunkSizeWarningLimit: 1500,
  },
  test: {
    environment: "node",
    include: ["src/**/*.test.ts"],
  },
});

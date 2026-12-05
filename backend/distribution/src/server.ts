/**
 * Local file server for a publish bundle (Phase 3, local only – no Docker yet, see ADR-0012).
 *
 * The HTTP behaviour defined here is the contract a later server setup must keep (same URLs, same headers):
 *   GET /health                     -> 200 "ok"
 *   GET /catalog/v1/...             -> file, Cache-Control: no-cache (changes with every release)
 *   GET /files/...                  -> file, Cache-Control: public, max-age=31536000, immutable
 *   anything else                   -> 404 (no directory listing)
 * Only GET and HEAD are allowed. Paths outside the bundle are refused. Binds to 127.0.0.1 by default.
 */
import { createReadStream, realpathSync, statSync } from "node:fs";
import { createServer, type Server } from "node:http";
import { extname, resolve, sep } from "node:path";

const CONTENT_TYPES: Record<string, string> = {
  ".json": "application/json",
  ".sig": "text/plain",
  ".jar": "application/java-archive",
  ".png": "image/png",
};

const CACHE_RULES: Array<[prefix: string, cacheControl: string]> = [
  ["/catalog/", "no-cache"],
  ["/files/", "public, max-age=31536000, immutable"],
];

export interface ServeOptions {
  dir: string;
  port?: number;
  host?: string;
}

export function createBundleServer(dir: string): Server {
  const root = realpathSync(resolve(dir));
  return createServer((request, response) => {
    response.setHeader("X-Content-Type-Options", "nosniff");
    const notFound = () => {
      response.statusCode = 404;
      response.end();
    };
    if (request.method !== "GET" && request.method !== "HEAD") {
      response.statusCode = 405;
      response.setHeader("Allow", "GET, HEAD");
      response.end();
      return;
    }
    let path: string;
    try {
      path = decodeURIComponent(new URL(request.url ?? "/", "http://localhost").pathname);
    } catch {
      notFound();
      return;
    }
    if (path === "/health") {
      response.setHeader("Content-Type", "text/plain");
      response.end(request.method === "HEAD" ? undefined : "ok\n");
      return;
    }
    const rule = CACHE_RULES.find(([prefix]) => path.startsWith(prefix));
    if (!rule || path.includes("\0")) {
      notFound();
      return;
    }
    let file: string;
    try {
      file = realpathSync(resolve(root, "." + path));
    } catch {
      notFound();
      return;
    }
    if (!file.startsWith(root + sep) || !statSync(file).isFile()) {
      notFound();
      return;
    }
    response.setHeader("Cache-Control", rule[1]);
    response.setHeader("Content-Type", CONTENT_TYPES[extname(file)] ?? "application/octet-stream");
    response.setHeader("Content-Length", statSync(file).size);
    if (request.method === "HEAD") {
      response.end();
      return;
    }
    createReadStream(file)
      .on("error", () => response.destroy())
      .pipe(response);
  });
}

/** Starts the server and resolves with its base URL once it listens. */
export function serve(options: ServeOptions): Promise<{ server: Server; url: string }> {
  const server = createBundleServer(options.dir);
  const host = options.host ?? "127.0.0.1";
  return new Promise((resolvePromise, reject) => {
    server.once("error", reject);
    server.listen(options.port ?? 8080, host, () => {
      const address = server.address();
      const port = typeof address === "object" && address ? address.port : options.port;
      resolvePromise({ server, url: `http://${host}:${port}` });
    });
  });
}

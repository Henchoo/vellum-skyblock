const { readFile, stat } = require("node:fs/promises");
const { createServer } = require("node:http");
const { join } = require("node:path");

const host = "127.0.0.1";
const port = Number(process.argv[2] ?? 8765);
const glass = "vellum-liquid-glass-preview.html";
const panorama = "minecraft-panorama.png";
const pages = new Map([
    ["/", glass],
    ["/" + glass, glass],
    ["/vellum-settings-preview.html", "vellum-settings-preview.html"],
]);

function liveReload(initial) {
    const stateKey = "vellum-preview-scroll";
    const versionUrl = "/_preview-version?path=" + encodeURIComponent(location.pathname);
    const pane = document.querySelector("main");
    const sidebar = document.querySelector("nav");
    const position = history.state?.[stateKey];
    if (position) {
        pane.scrollTop = position.pane;
        sidebar.scrollTop = position.sidebar;
        const state = { ...history.state };
        delete state[stateKey];
        history.replaceState(state, "");
    }

    async function check() {
        try {
            const response = await fetch(versionUrl, { cache: "no-store" });
            if (response.ok && await response.text() !== initial) {
                history.replaceState({
                    ...history.state,
                    [stateKey]: { pane: pane.scrollTop, sidebar: sidebar.scrollTop },
                }, "");
                location.reload();
                return;
            }
        } catch {
            // Keep checking if the preview server is temporarily unavailable.
        }
        setTimeout(check, 750);
    }

    setTimeout(check, 750);
}

async function version(page) {
    const files = page === glass ? [page, panorama] : [page];
    const stats = await Promise.all(files.map(file => stat(join(__dirname, file), { bigint: true })));
    return stats.map(({ mtimeNs, size, ino }) => [mtimeNs, size, ino].join(":")).join("/");
}

const server = createServer(async (request, response) => {
    function send(status, type, body) {
        response.writeHead(status, {
            "Content-Type": type,
            "Cache-Control": "no-store",
            "X-Content-Type-Options": "nosniff",
        });
        response.end(request.method === "HEAD" ? undefined : body);
    }

    try {
        if (request.method !== "GET" && request.method !== "HEAD") {
            response.setHeader("Allow", "GET, HEAD");
            send(405, "text/plain; charset=utf-8", "Method not allowed");
            return;
        }
        const url = new URL(request.url, "http://127.0.0.1");
        const page = pages.get(url.pathname);
        if (page) {
            const revision = await version(page);
            const html = await readFile(join(__dirname, page), "utf8");
            const script = `<script>(${liveReload})(${JSON.stringify(revision)});</script>`;
            send(200, "text/html; charset=utf-8", html.replace("</html>", script + "\n</html>"));
        } else if (url.pathname === "/_preview-version" && pages.has(url.searchParams.get("path"))) {
            send(200, "text/plain; charset=utf-8", await version(pages.get(url.searchParams.get("path"))));
        } else if (url.pathname === "/" + panorama) {
            send(200, "image/png", await readFile(join(__dirname, panorama)));
        } else {
            send(404, "text/plain; charset=utf-8", "Preview file not found");
        }
    } catch (error) {
        const status = error.code === "ENOENT" ? 404 : 500;
        send(status, "text/plain; charset=utf-8", "Preview is temporarily unavailable");
    }
});

server.on("error", error => {
    if (error.code === "EADDRINUSE") {
        console.error(`Port ${port} is already in use. Pass a free port as the first argument.`);
    } else {
        console.error(error.message);
    }
    process.exitCode = 1;
});

server.listen(port, host, () => {
    console.log(`Vellum live preview is listening at http://${host}:${server.address().port}/`);
});

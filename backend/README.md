# Vellum Magical Power backend

Deploy the Cloudflare Worker from the repository root with Wrangler. Use a
registered Vellum application key for ongoing Hypixel access.

```powershell
npx wrangler login
npx wrangler deploy --config backend/wrangler.toml
npx wrangler secret put HYPIXEL_API_KEY --config backend/wrangler.toml
```

Wrangler prompts for the Hypixel key. For a friends-only deployment, set
`VELLUM_MP_ALLOWED_PLAYERS` the same way to a comma-separated list of dashed
Minecraft UUIDs. The list limits which profiles can be queried. Callers can
submit any UUID on that list.

Set `ORG_GRADLE_PROJECT_vellum_mp_endpoint` in the build shell to the Worker
HTTPS URL with `/mp` appended, then build Vellum. The JAR includes the URL.
On `!mp`, the client sends its Minecraft UUID and, when visible in the tab list,
its current SkyBlock profile name as `profile`. The Worker returns that profile's
highest recorded Magical Power. Requests without a profile name use Hypixel's
selected profile. The Durable Object shares the cache
and request budget across Worker locations while its instance is active.
A restart clears its in-memory cache and budget. Hypixel's upstream limit
still applies.

Run `node --test backend/mp-*.test.mjs` for local backend checks. To run the
standalone Node backend for local development, use
`node backend/start-mp-server.mjs` with `HYPIXEL_API_KEY` set in the environment.
It listens on `127.0.0.1:8775` by default.

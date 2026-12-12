# Vellum Magical Power backend

Run `node backend/start-mp-server.mjs` on the backend host with Node.js 22 or newer and `HYPIXEL_API_KEY` set in its secret settings. The service listens on `127.0.0.1:8775` by default. Set `PORT` or `VELLUM_MP_BIND` if your host requires another port or bind address. Put the service behind the host's HTTPS reverse proxy and route `GET /mp` to it.

For a friends-only deployment, set `VELLUM_MP_ALLOWED_PLAYERS` to a comma-separated list of the Minecraft UUIDs the service can look up.

Set `ORG_GRADLE_PROJECT_vellum_mp_endpoint` in the build shell to the public URL ending in `/mp`, then run the usual Vellum build. The JAR includes the URL. Each client sends its own Minecraft UUID and receives the selected profile's highest recorded Magical Power. The backend holds the Hypixel key. Use a development key for development and testing, and a registered Vellum application key for ongoing use.

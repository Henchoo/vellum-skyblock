import { createMpServer, normalizeUuid } from './mp-server.mjs';

const key = process.env.HYPIXEL_API_KEY?.trim();
delete process.env.HYPIXEL_API_KEY;
if (!key) throw new Error('Set the HYPIXEL_API_KEY backend secret.');

const port = Number(process.env.PORT ?? 8775);
const address = process.env.VELLUM_MP_BIND ?? '127.0.0.1';
const allowedPlayers = new Set((process.env.VELLUM_MP_ALLOWED_PLAYERS ?? '').split(',')
    .map(value => value.trim()).filter(Boolean).map(normalizeUuid));
if (allowedPlayers.has(null)) throw new Error('VELLUM_MP_ALLOWED_PLAYERS must contain comma-separated Minecraft UUIDs.');
createMpServer(key, fetch, allowedPlayers).listen(port, address, () => {
    console.log('Vellum MP backend listening on port ' + port);
});

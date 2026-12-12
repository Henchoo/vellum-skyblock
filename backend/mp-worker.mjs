import { createMpHandler, parseAllowedPlayers } from './mp-handler.mjs';

export default {
    fetch(request, env) {
        if (new URL(request.url).pathname !== '/mp') {
            return new Response(null, { status: 404 });
        }
        return env.MP_LOOKUP.getByName('hypixel-api').fetch(request);
    },
};

export class MpLookup {
    constructor(_state, env) {
        const key = env.HYPIXEL_API_KEY?.trim();
        if (key) {
            this.handle = createMpHandler(
                key, (url, options) => globalThis.fetch(url, options), parseAllowedPlayers(env.VELLUM_MP_ALLOWED_PLAYERS)
            );
        }
    }

    fetch(request) {
        return this.handle?.(request) ?? Response.json({}, {
            status: 503,
            headers: { 'Cache-Control': 'no-store' },
        });
    }
}

const uuidPattern = /^[a-f0-9]{8}(?:-[a-f0-9]{4}){3}-[a-f0-9]{12}$/i;
const profilePattern = /^[a-z]{1,32}$/i;

export function normalizeUuid(value) {
    return value.length === 36 && uuidPattern.test(value) ? value.replaceAll('-', '').toLowerCase() : null;
}

function profilePowers(payload, uuid) {
    const profiles = new Map();
    let selected;
    for (const profile of payload.profiles ?? []) {
        const value = profile.members?.[uuid]?.accessory_bag_storage?.highest_magical_power;
        if (!Number.isInteger(value) || value < 0 || value > 2147483647) continue;
        if (profile.selected === true) selected = value;
        if (typeof profile.cute_name === 'string') profiles.set(profile.cute_name.toLowerCase(), value);
    }
    return { profiles, selected };
}

export function parseAllowedPlayers(value = '') {
    const players = new Set(value.split(',').map(id => id.trim()).filter(Boolean).map(normalizeUuid));
    if (players.has(null)) throw new Error('VELLUM_MP_ALLOWED_PLAYERS must contain comma-separated Minecraft UUIDs.');
    return players;
}

export function createMpHandler(key, fetchProfile = fetch, allowedPlayers = new Set()) {
    const cache = new Map();
    const pending = new Map();
    const requests = [];

    async function fetchPower(uuid) {
        let failureCategory = 'fetch_failed';
        try {
            const response = await fetchProfile('https://api.hypixel.net/v2/skyblock/profiles?uuid=' + uuid, {
                headers: { 'API-Key': key, 'User-Agent': 'Vellum-MP/1' },
                redirect: 'manual',
                signal: AbortSignal.timeout(7000),
            });
            if (!response.ok) {
                console.warn('Hypixel profiles HTTP status', response.status);
                return { status: response.status === 429 ? 429 : 502 };
            }
            failureCategory = 'profile_payload_failed';
            const powers = profilePowers(await response.json(), uuid);
            return { status: powers.profiles.size || powers.selected !== undefined ? 200 : 404, ...powers };
        } catch {
            console.warn('Hypixel profiles error', failureCategory);
            return { status: 502 };
        }
    }

    async function lookup(uuid) {
        const now = performance.now();
        const cached = cache.get(uuid);
        if (cached && cached.expires > now) return cached.result;
        if (pending.has(uuid)) return pending.get(uuid);
        while (requests.length && now - requests[0] >= 60000) requests.shift();
        if (requests.length >= 30) return { status: 429 };
        requests.push(now);

        const request = fetchPower(uuid);
        pending.set(uuid, request);
        const result = await request;
        pending.delete(uuid);
        cache.delete(uuid);
        cache.set(uuid, { expires: performance.now() + (result.status === 200 ? 300000 : 30000), result });
        if (cache.size > 512) cache.delete(cache.keys().next().value);
        return result;
    }

    return async (request, baseUrl) => {
        let status = 400;
        let payload = {};
        try {
            const target = new URL(request.url, baseUrl);
            const identifiers = target.searchParams.getAll('uuid');
            const profiles = target.searchParams.getAll('profile');
            if (request.method !== 'GET') {
                status = 405;
            } else if (target.pathname !== '/mp') {
                status = 404;
            } else if (identifiers.length === 1 && (profiles.length === 0
                    || (profiles.length === 1 && profilePattern.test(profiles[0])))) {
                const uuid = normalizeUuid(identifiers[0]);
                if (uuid && allowedPlayers.size && !allowedPlayers.has(uuid)) {
                    status = 403;
                } else if (uuid) {
                    const result = await lookup(uuid);
                    status = result.status;
                    if (status === 200) {
                        const value = profiles.length ? result.profiles.get(profiles[0].toLowerCase()) : result.selected;
                        if (value === undefined) status = 404;
                        else payload = { highestMagicalPower: value };
                    }
                }
            }
        } catch {
            status = 400;
        }
        return Response.json(payload, { status, headers: { 'Cache-Control': 'no-store' } });
    };
}

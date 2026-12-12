import { createServer } from 'node:http';
import { createMpHandler } from './mp-handler.mjs';

export function createMpServer(key, fetchProfile = fetch, allowedPlayers = new Set()) {
    const handle = createMpHandler(key, fetchProfile, allowedPlayers);
    return createServer(async (request, response) => {
        const result = await handle(request, 'http://localhost');
        response.writeHead(result.status, Object.fromEntries(result.headers));
        response.end(await result.text());
    });
}

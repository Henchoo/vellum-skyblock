import assert from 'node:assert/strict';
import { once } from 'node:events';
import test from 'node:test';
import { createMpServer } from './mp-server.mjs';

test('serves only the selected profile best and caches it by UUID', async t => {
    const uuid = 'eedf8b8c-5249-47de-89b3-7e665921d45d';
    const member = uuid.replaceAll('-', '');
    let calls = 0;
    const server = createMpServer('dummy', async (url, options) => {
        assert.equal(url, 'https://api.hypixel.net/v2/skyblock/profiles?uuid=' + member);
        assert.equal(options.headers['API-Key'], 'dummy');
        assert.equal(options.redirect, 'manual');
        calls++;
        return Response.json({ profiles: [
            { selected: false, members: { [member]: { accessory_bag_storage: { highest_magical_power: 999 } } } },
            { selected: true, members: { [member]: { accessory_bag_storage: { highest_magical_power: 1234 } } } },
        ] });
    }, new Set([member]));
    server.listen(0, '127.0.0.1');
    await once(server, 'listening');
    t.after(() => server.close());
    const endpoint = 'http://127.0.0.1:' + server.address().port + '/mp';
    for (const id of [uuid, uuid.toUpperCase()]) {
        const response = await fetch(endpoint + '?uuid=' + id);
        assert.equal(response.status, 200);
        assert.deepEqual(await response.json(), { highestMagicalPower: 1234 });
    }
    const malformed = await fetch(endpoint + '?uuid=invalid');
    assert.equal(malformed.status, 400);
    assert.equal((await fetch(endpoint + '?uuid=' + uuid + '%0A')).status, 400);
    assert.equal((await fetch(endpoint + '?uuid=12345678-1234-1234-1234-123456789abc')).status, 403);
    assert.equal(calls, 1);
});

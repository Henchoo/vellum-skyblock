import assert from 'node:assert/strict';
import test from 'node:test';
import worker, { MpLookup } from './mp-worker.mjs';

const uuid = 'eedf8b8c-5249-47de-89b3-7e665921d45d';
const url = 'https://vellum.example/mp?uuid=' + uuid;

test('routes active and selected profiles through one cached account lookup', async t => {
    let calls = 0;
    t.mock.method(globalThis, 'fetch', async function (target, options) {
        if (this !== globalThis) throw new TypeError('Illegal invocation');
        const member = uuid.replaceAll('-', '');
        assert.equal(target, 'https://api.hypixel.net/v2/skyblock/profiles?uuid=' + member);
        assert.equal(options.headers['API-Key'], 'test-key');
        assert.equal(options.redirect, 'manual');
        calls++;
        return Response.json({ profiles: [{
            selected: true,
            cute_name: 'Kiwi',
            members: { [member]: { accessory_bag_storage: { highest_magical_power: 1234 } } },
        }, {
            selected: false,
            cute_name: 'Strawberry',
            members: { [member]: { accessory_bag_storage: { highest_magical_power: 2200 } } },
        }] });
    });
    const lookup = new MpLookup({}, { HYPIXEL_API_KEY: 'test-key', VELLUM_MP_ALLOWED_PLAYERS: uuid });
    const env = { MP_LOOKUP: { getByName(name) {
        assert.equal(name, 'hypixel-api');
        return lookup;
    } } };
    const responses = await Promise.all([url, url.replace(uuid, uuid.toUpperCase()) + '&profile=strawberry']
        .map(target => worker.fetch(new Request(target), env)));
    for (const [index, power] of [1234, 2200].entries()) {
        assert.equal(responses[index].status, 200);
        assert.deepEqual(await responses[index].json(), { highestMagicalPower: power });
    }
    assert.equal((await worker.fetch(new Request(url), env)).status, 200);
    assert.equal((await worker.fetch(new Request(url + '&profile=Banana'), env)).status, 404);
    assert.equal((await worker.fetch(new Request(url + '&profile='), env)).status, 400);
    assert.equal((await worker.fetch(new Request(url + '&profile=Kiwi&profile=Strawberry'), env)).status, 400);
    assert.equal((await worker.fetch(new Request(url + '&uuid=' + uuid), env)).status, 400);
    assert.equal((await worker.fetch(new Request(url.replace(uuid, '12345678-1234-1234-1234-123456789abc')), env)).status, 403);
    assert.equal((await worker.fetch(new Request('https://vellum.example/other'), env)).status, 404);
    assert.equal(calls, 1);
});

test('responds with an unavailable status before a key is configured', async () => {
    assert.equal((await new MpLookup({}, {}).fetch(new Request(url))).status, 503);
});

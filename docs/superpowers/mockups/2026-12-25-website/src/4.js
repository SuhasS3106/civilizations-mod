import * as THREE from '../lib/three.module.min.js';
import data from '../lib/town.js';
import units from '../lib/units.js';

const still = matchMedia('(prefers-reduced-motion: reduce)').matches;
const canvas = document.querySelector('canvas');
const renderer = new THREE.WebGLRenderer({ canvas, antialias: true, powerPreference: 'high-performance' });
renderer.shadowMap.enabled = true;
renderer.shadowMap.type = THREE.PCFSoftShadowMap;
const scene = new THREE.Scene();
scene.fog = new THREE.Fog(0xffffff, 120, 290);
const camera = new THREE.PerspectiveCamera(32, 1, 1, 600);
const sun = new THREE.DirectionalLight(0xffffff, 3);
sun.castShadow = true;
sun.shadow.mapSize.set(2048, 2048);
Object.assign(sun.shadow.camera, { left: -80, right: 80, top: 80, bottom: -80, near: 10, far: 300 });
sun.shadow.bias = -.0006;
sun.shadow.normalBias = .06;
const air = new THREE.HemisphereLight(0xffffff, 0x6f8f55, 1.6);
scene.add(sun, sun.target, air);

const random = (seed => () => (seed = (seed * 16807) % 2147483647) / 2147483647)(41);
const shape = boxes => {
  const parts = boxes.map(([w, h, d, x, y, z]) => new THREE.BoxGeometry(w, h, d).translate(x, y, z));
  const merged = new THREE.BufferGeometry();
  for (const key of ['position', 'normal']) merged.setAttribute(key, new THREE.Float32BufferAttribute(parts.flatMap(p => [...p.attributes[key].array]), 3));
  merged.setIndex(parts.flatMap((p, i) => [...p.index.array].map(v => v + i * 24)));
  return merged;
};
const stair = (x, z, flip) => shape([[1, .5, 1, 0, flip ? .25 : -.25, 0], [x ? .5 : 1, .5, z ? .5 : 1, x * .25, flip ? -.25 : .25, z * .25]]);
const shapes = [
  shape([[1, 1, 1, 0, 0, 0]]),
  stair(0, -1), stair(0, 1), stair(-1, 0), stair(1, 0),
  stair(0, -1, 1), stair(0, 1, 1), stair(-1, 0, 1), stair(1, 0, 1),
  shape([[1, .5, 1, 0, -.25, 0]]), shape([[1, .5, 1, 0, .25, 0]]),
  shape([[1, .08, 1, 0, -.46, 0]]), shape([[.36, .9, .36, 0, -.05, 0]]),
  shape([[.98, 1, .98, 0, 0, 0]]), shape([[.9, 1, .9, 0, 0, 0]])
];
const paint = new THREE.MeshLambertMaterial();
const glass = new THREE.MeshLambertMaterial({ transparent: true, opacity: .72, emissive: 0xffb14a, emissiveIntensity: 0 });
const glow = new THREE.MeshBasicMaterial({ color: 0xffe3a0 });
const opposite = [0, 2, 1, 4, 3, 6, 5, 8, 7, 9, 10, 11, 12, 13, 14];
const hidden = new THREE.Matrix4().makeScale(0, 0, 0);
const spot = new THREE.Matrix4();
const tint = new THREE.Color();

const raise = (name, label, x0, z0, turned) => {
  const { size, pal, b } = data[name];
  const blocks = [], count = {};
  for (let i = 0; i < b.length; i += 5) {
    let [x, y, z, tone, kind] = b.slice(i, i + 5);
    if (turned) { x = size[0] - 1 - x; z = size[2] - 1 - z; kind = opposite[kind]; }
    const [colour, lit] = pal[tone];
    const group = kind + (lit ? 100 : 0);
    count[group] = (count[group] || 0) + 1;
    blocks.push({ x: x0 + x + .5, y: y + .5, z: z0 + z + .5, colour, group, slot: count[group] - 1 });
  }
  const meshes = {};
  for (const group in count) {
    const kind = group % 100;
    const mesh = new THREE.InstancedMesh(shapes[kind], group >= 100 ? glow : kind === 13 ? glass : paint, count[group]);
    mesh.castShadow = kind !== 13 && kind !== 11;
    mesh.receiveShadow = true;
    mesh.frustumCulled = false;
    meshes[group] = mesh;
    scene.add(mesh);
  }
  for (const k of blocks) {
    meshes[k.group].setMatrixAt(k.slot, hidden);
    meshes[k.group].setColorAt(k.slot, tint.set(k.colour).multiplyScalar((k.group >= 100 ? 1 : .93) + random() * .13));
  }
  blocks.sort((a, c) => a.y - c.y || Math.sin(a.x * .8) + a.z * .2 - Math.sin(c.x * .8) - c.z * .2);
  return { label, blocks, meshes, placed: 0, x0, z0, w: size[0], d: size[2], h: size[1] };
};
const settle = (site, k) => { site.meshes[k.group].setMatrixAt(k.slot, spot.makeTranslation(k.x, k.y, k.z)); site.meshes[k.group].instanceMatrix.needsUpdate = true; };

const sites = {
  hall: raise('hall', 'Town hall', -10, -34),
  square: raise('square', 'Town square', -6, -9),
  houseA: raise('house', 'House', -27, -30, true),
  houseB: raise('house2', 'House', -41, -28, true),
  houseC: raise('house2', 'House', 17, -30, true),
  houseD: raise('house', 'House', 31, -28, true),
  ware: raise('ware', 'Warehouse', -37, -8),
  station: raise('station', 'Train station', 17, 4, true),
  wall: raise('wall', 'Town wall', -60, 25),
  guns: raise('guns', 'Gunsmith', -58, -30),
  radar: raise('radar', 'Radar station', 45, -32)
};
const crew = Object.values(sites);

const plain = new THREE.InstancedMesh(shapes[0], paint, 9000);
plain.receiveShadow = plain.castShadow = true;
plain.frustumCulled = false;
let used = 0;
const put = (x, y, z, colour, w = 1, h = 1, d = 1) => {
  plain.setMatrixAt(used, spot.makeScale(w, h, d).setPosition(x, y, z));
  plain.setColorAt(used++, tint.set(colour).multiplyScalar(.93 + random() * .14));
};
const field = new THREE.Mesh(new THREE.CircleGeometry(330, 48).rotateX(-Math.PI / 2), new THREE.MeshLambertMaterial({ color: 0x79ae4e }));
field.receiveShadow = true;
scene.add(field);
const inside = (x, z, pad) => crew.some(s => x > s.x0 - pad && x < s.x0 + s.w + pad && z > s.z0 - pad && z < s.z0 + s.d + pad);
const RAIL = 16.5;
for (let x = -48; x < 48; x++) for (let z = -14; z < -10; z++) if (!inside(x, z, 0)) put(x + .5, .02, z + .5, random() < .5 ? '#a9a39a' : '#8f8b85', 1, .1, 1);
for (let z = -16; z < 110; z++) for (let x = -3; x < 2; x++) if (!inside(x, z, 0) || z > 24 && z < 33) put(x + .5, .02, z + .5, random() < .5 ? '#a9a39a' : '#8f8b85', 1, .1, 1);
for (let x = -190; x < 190; x++) {
  if (x >= 17 && x < 40) continue;
  put(x + .5, .3, RAIL, '#8d8681', 1, .6, 3);
  put(x + .5, .68, RAIL, '#6b4a30', .3, .16, 2.4);
}
put(0, .84, RAIL - .7, '#c9ced3', 380, .16, .16);
put(0, .84, RAIL + .7, '#c9ced3', 380, .16, .16);
for (let i = 0; i < 260; i++) { const x = (random() - .5) * 120, z = 36 + random() * 70; if (Math.abs(x) > 4) put(x, .12, z, ['#8dbd58', '#6a9c44', '#a5c765'][i % 3], .3 + random() * .5, .4 + random() * .3, .3); }
for (let tries = 0, trees = 0; tries < 2600 && trees < 330; tries++) {
  const x = Math.round((random() - .5) * 230), z = Math.round(-95 + random() * 150);
  const middle = Math.abs(x) < 50 && z > -40 && z < 40;
  if (inside(x, z, 3) || Math.abs(z - RAIL) < 5 || Math.abs(z + 12) < 5 && Math.abs(x) < 52 || Math.abs(x) < 6 || z > 20 && Math.abs(x) < 95 || middle && random() < .8) continue;
  trees++;
  const tall = 3 + Math.floor(random() * 3), leaf = ['#4d8a3a', '#5a9a41', '#417a37', '#6fa84a'][trees % 4];
  put(x, tall / 2, z, '#6a4a2c', 1, tall, 1);
  put(x, tall + 1, z, leaf, 5, 2, 5);
  put(x, tall + 2.6, z, leaf, 3, 1.4, 3);
}
plain.count = used;
scene.add(plain);

const box = (w, h, d, colour, x, y, z) => { const m = new THREE.Mesh(shapes[0], new THREE.MeshLambertMaterial({ color: colour })); m.scale.set(w, h, d); m.position.set(x, y, z); m.castShadow = true; return m; };
const train = new THREE.Group();
train.add(box(7, 1, 2.6, 0x2c2f33, 0, 1.7, 0), box(4.4, 2, 2, 0x8f2626, 1.1, 3, 0), box(2.2, 3.2, 2.6, 0x3a2a20, -2.3, 3.7, 0), box(.8, 1.6, .8, 0x2c2f33, 2.5, 4.8, 0), box(2.8, .3, 3, 0x8f2626, -2.3, 5.4, 0));
for (let i = 1; i < 4; i++) train.add(box(8, .7, 2.6, 0x2c2f33, -i * 9 - 1, 1.6, 0), box(7.6, 2.8, 2.5, i === 3 ? 0x8a5a34 : 0x2f6b5e, -i * 9 - 1, 3.3, 0), box(8, .4, 2.9, 0xe8dcc3, -i * 9 - 1, 4.9, 0));
train.position.set(-150, 0, RAIL);
scene.add(train);

const people = Array.from({ length: 24 }, (_, i) => {
  const g = new THREE.Group();
  const robe = [0x7a4b2d, 0x4c6b8a, 0x8c3b34, 0x5d7044, 0xb08a3c][i % 5];
  const load = box(.55, .55, .55, 0xc9b28a, 0, 1.1, .62);
  g.add(box(.62, 1.15, .42, robe, 0, .62, 0), box(.52, .6, .52, 0xc48f6c, 0, 1.5, 0), box(.13, .26, .16, 0xb07a58, 0, 1.4, .32), box(.86, .26, .34, robe, 0, .98, .24), load);
  g.position.set((random() - .5) * 20, 0, 4 + random() * 5);
  g.scale.setScalar(1.25);
  scene.add(g);
  return { g, load, goal: new THREE.Vector3(), rest: 0 };
});

const kit = new THREE.MeshLambertMaterial({ vertexColors: true });
const TEAMS = { red: ['#a8262b', '#e9c34f'], blue: ['#2b5fae', '#e8ecf0'] };
const made = {};
const model = (name, team) => made[name + team] ||= units[name].map(({ n, p, b }) => {
  const parts = b.map(([w, h, d, x, y, z, token, rx, ry, rz]) => {
    const hue = token.slice(1), g = new THREE.BoxGeometry(w, h, d);
    g.applyMatrix4(spot.makeRotationFromEuler(new THREE.Euler(rx * Math.PI / 180, ry * Math.PI / 180, rz * Math.PI / 180)));
    g.translate(x - p[0], y - p[1], z - p[2]);
    tint.set(hue === '#TEAM' ? TEAMS[team][0] : hue === '#TRIM' ? TEAMS[team][1] : hue);
    return { g, c: [tint.r, tint.g, tint.b] };
  });
  const geo = new THREE.BufferGeometry();
  for (const key of ['position', 'normal']) geo.setAttribute(key, new THREE.Float32BufferAttribute(parts.flatMap(q => [...q.g.attributes[key].array]), 3));
  geo.setAttribute('color', new THREE.Float32BufferAttribute(parts.flatMap(q => Array(24).fill(q.c).flat()), 3));
  geo.setIndex(parts.flatMap((q, i) => [...q.g.index.array].map(v => v + i * 24)));
  return { n, p, geo };
});
const machine = (name, team, scale, home) => {
  const g = new THREE.Group(), moving = [];
  for (const { n, p, geo } of model(name, team)) {
    const m = new THREE.Mesh(geo, kit);
    m.position.set(...p); m.castShadow = m.receiveShadow = true;
    g.add(m);
    if (n !== 'body') moving.push({ n, m });
  }
  g.scale.setScalar(scale);
  home.add(g);
  return { g, moving };
};

const armies = [];
const OURS = 47, THEIRS = 76;
const muster = spec => {
  const home = new THREE.Group(), soldiers = [], pools = {};
  home.visible = false;
  scene.add(home);
  const line = (name, team, row, count, gap, spread = 0) => {
    const key = name + team, pool = pools[key] ||= { name, team, men: [] };
    for (let i = 0; i < count; i++) {
      const x = (i - (count - 1) / 2) * gap, side = x < 0 ? -3.5 : 3.5;
      const man = { x: x + side + (random() - .5) * spread, z: (team === 'red' ? OURS - row : THEIRS + row) + (random() - .5) * spread, team, down: 0, phase: random() * 6, turn: (random() - .5) * .16 };
      pool.men.push(man); soldiers.push(man);
    }
  };
  spec.lines.forEach(l => line(...l));
  for (const key in pools) {
    const pool = pools[key];
    pool.parts = model(pool.name, pool.team).map(({ n, p, geo }) => {
      const mesh = new THREE.InstancedMesh(geo, kit, pool.men.length);
      mesh.castShadow = true; mesh.frustumCulled = false;
      home.add(mesh);
      return { n, p, mesh };
    });
  }
  const craft = spec.craft.map(([name, team, x, z, scale = 1.15]) => ({ ...machine(name, team, scale, home), name, team, x, z, kick: 0 }));
  const flyers = spec.flyers.map(([name, team, path, scale = 1]) => ({ ...machine(name, team, scale, home), name, team, path }));
  armies.push({ ...spec, home, soldiers, pools: Object.values(pools), craft, flyers, since: 0, on: false, next: 2.5 });
};
muster({ word: 'Loose arrows', fires: 'arrow', lines: [['spear', 'red', 0, 22, 2.1], ['sword', 'red', 3, 18, 2.5], ['archer', 'red', 6.5, 20, 2.3], ['sword', 'blue', 0, 20, 2.2], ['spear', 'blue', 3, 18, 2.4], ['archer', 'blue', 6, 16, 2.6], ['horse', 'red', 1, 2, 62]], craft: [['catapult', 'red', -34, 41, 1.5], ['catapult', 'red', 34, 41, 1.5], ['catapult', 'blue', -24, 86, 1.5], ['catapult', 'blue', 24, 86, 1.5]], flyers: [] });
muster({ word: 'Fire', fires: 'musket', lines: [['musketeer', 'red', 0, 24, 1.9], ['musketeer', 'red', 2.4, 24, 1.9], ['musketeer', 'blue', 0, 22, 2], ['musketeer', 'blue', 2.4, 22, 2]], craft: [['cannon', 'red', -30, 44, 1.5], ['cannon', 'red', 0, 41, 1.5], ['cannon', 'red', 31, 44, 1.5], ['cannon', 'blue', -28, 80, 1.5], ['cannon', 'blue', 28, 80, 1.5]], flyers: [] });
muster({ word: 'Fire', fires: 'rifle', lines: [['rifleman', 'red', 0, 20, 2.5, 1], ['rifleman', 'red', 4, 14, 3.4, 1], ['rifleman', 'blue', 0, 18, 2.7, 1], ['rifleman', 'blue', 4, 14, 3.2, 1]], craft: [['fieldgun', 'red', -30, 40, 1.4], ['fieldgun', 'red', 30, 40, 1.4], ['fieldgun', 'blue', -22, 84, 1.4], ['fieldgun', 'blue', 22, 84, 1.4]], flyers: [['balloon', 'red', 'hang', 1.4]], rails: true, trench: true });
muster({ word: 'Fire', fires: 'shell', lines: [['assaulter', 'red', -4, 14, 3.6, 2], ['assaulter', 'red', 3, 14, 3.6, 2], ['assaulter', 'blue', -3, 14, 3.4, 2], ['assaulter', 'blue', 3, 12, 3.6, 2]], craft: [['tank', 'red', -26, 45], ['tank', 'red', -10, 48], ['tank', 'red', 12, 47], ['tank', 'red', 28, 44], ['tank', 'blue', -18, 78], ['tank', 'blue', 3, 81], ['tank', 'blue', 22, 78]], flyers: [['fighter', 'red', 'circle', 1.3], ['fighter', 'red', 'circle2', 1.3], ['bomber', 'red', 'pass', 1.2]] });
muster({ word: 'Fire', fires: 'missile', lines: [['trooper', 'red', -4, 12, 4, 2.4], ['missileer', 'red', 2, 8, 5.5, 2], ['trooper', 'blue', -3, 14, 3.8, 2.4]], craft: [['battletank', 'red', -24, 45], ['battletank', 'red', 9, 47], ['battletank', 'red', 28, 44], ['missiletruck', 'red', -40, 40], ['battletank', 'blue', -16, 79], ['battletank', 'blue', 16, 79]], flyers: [['helicopter', 'red', 'hover', 1.25], ['helicopter', 'red', 'hover2', 1.25], ['jet', 'red', 'dash', 1.3], ['jet', 'red', 'dash2', 1.3]] });
const guest = { ...machine('helicopter', 'red', 1.35, scene), name: 'helicopter', path: 'tour' };

const armoured = new THREE.Group();
[['loco', 0], ['guncar', -9], ['guncar', -17.4], ['guncar', -25.8]].forEach(([n, x]) => { const m = machine(n, 'red', 1.1, armoured); m.g.position.x = x; m.g.rotation.y = Math.PI / 2; m.moving.filter(q => q.n === 'turret').forEach(q => { q.m.rotation.y = -Math.PI / 2; }); });
armoured.position.set(-150, .3, RAIL);
scene.add(armoured);
const works = new THREE.InstancedMesh(shapes[0], paint, 260);
let dug = 0;
for (const z of [OURS + 2.4, THEIRS - 2.4]) for (let x = -34; x < 34; x += 1.1) if (Math.abs(x) > 3.5) { works.setMatrixAt(dug, spot.makeScale(1.05, .9 + random() * .4, 1.2).setPosition(x, .45, z + Math.sin(x * .5) * .9)); works.setColorAt(dug++, tint.set(random() < .3 ? '#cbb98d' : '#7b5a3c').multiplyScalar(.9 + random() * .2)); }
works.count = dug; works.castShadow = works.receiveShadow = true;
armies[2].home.add(works);

const LOTS = 700;
const puffs = new THREE.InstancedMesh(shapes[0], new THREE.MeshLambertMaterial(), LOTS), sparks = new THREE.InstancedMesh(shapes[0], new THREE.MeshBasicMaterial(), LOTS);
for (const m of [puffs, sparks]) { m.frustumCulled = false; m.count = 0; for (let i = 0; i < LOTS; i++) m.setColorAt(i, tint.set('#ffffff')); scene.add(m); }
const bits = [];
const bit = (x, y, z, o) => { if (bits.length < LOTS) bits.push({ x, y, z, vx: 0, vy: 0, vz: 0, fall: 0, life: 1, age: 0, size: .5, grow: 0, long: 1, colour: '#fff', lit: false, spin: Math.random() * 6, ...o }); };
const smoke = (x, y, z, n, size, colour, dz = 0) => { for (let i = 0; i < n; i++) bit(x + (Math.random() - .5) * size, y + Math.random() * size * .6, z + (Math.random() - .5) * size, { vx: (Math.random() - .5) * 1.4, vy: .6 + Math.random() * 1.1, vz: dz * Math.random() * 3, life: 1.4 + Math.random() * 1.6, size: size * (.4 + Math.random() * .5), grow: .5, colour }); };
const blast = (x, y, z, s) => {
  for (let i = 0; i < 12; i++) bit(x, y, z, { vx: (Math.random() - .5) * 9 * s, vy: Math.random() * 9 * s, vz: (Math.random() - .5) * 9 * s, fall: 6, life: .35 + Math.random() * .35, size: (.5 + Math.random() * .7) * s, colour: ['#ffd36a', '#ff9a3d', '#fff0b8'][i % 3], lit: true });
  for (let i = 0; i < 9; i++) bit(x, y, z, { vx: (Math.random() - .5) * 11 * s, vy: 5 + Math.random() * 8 * s, vz: (Math.random() - .5) * 11 * s, fall: 20, life: 1, size: .35 * s, colour: '#6b4d33' });
  smoke(x, y + .5, z, 9, 2.2 * s, '#5a524b');
};
const fell = (army, team, x, z, reach) => army.soldiers.forEach(m => { if (m.team === team && !m.down && Math.hypot(m.x - x, m.z - z) < reach) m.down = 3 + Math.random() * 2; });
const shell = (army, team, x, y, z, tx, tz, o) => { const time = o.time, vy = (0 - y + .5 * o.fall * time * time) / time; bit(x, y, z, { vx: (tx - x) / time, vy, vz: (tz - z) / time, fall: o.fall, life: time, size: o.size, long: o.long || 1, colour: o.colour, lit: o.lit, aimed: true, trail: o.trail, done: () => { if (o.boom) blast(tx, .6, tz, o.boom); fell(army, team === 'red' ? 'blue' : 'red', tx, tz, o.reach); } }); };
const later = [];
const after = (t, run) => later.push({ t, run });
const volley = (army, team) => {
  const way = team === 'red' ? 1 : -1, foe = () => [(Math.random() - .5) * 56, (team === 'red' ? THEIRS : OURS) + (Math.random() - .5) * 7];
  army.soldiers.forEach(m => {
    if (m.team !== team || m.down) return;
    if (army.fires === 'arrow') { if (Math.random() < .55) after(Math.random() * .7, () => { const [x, z] = foe(); shell(army, team, m.x, 2.6, m.now, x, z, { time: 1.5, fall: 16, size: .16, long: 9, colour: '#4a3423', reach: 1 }); }); return; }
    if (Math.random() > (army.fires === 'musket' ? .85 : .6)) return;
    after(Math.random() * (army.fires === 'musket' ? .5 : 1.4), () => {
      const z = m.now + way * 2;
      bit(m.x, 1.9, z, { life: .09, size: .7, colour: '#ffe08a', lit: true });
      smoke(m.x, 1.8, z + way * .4, army.fires === 'musket' ? 3 : 1, army.fires === 'musket' ? 1.2 : .6, '#f1ede4', way);
      if (Math.random() < .1) { const [x, q] = foe(); fell(army, team === 'red' ? 'blue' : 'red', x, q, 2.2); }
    });
  });
  army.craft.forEach(c => {
    if (c.team !== team || c.name === 'missiletruck' && Math.random() < .3) return;
    after(Math.random() * 1.1, () => {
      const [x, z] = foe(), from = c.g.position;
      c.kick = 1;
      if (c.name === 'catapult') return shell(army, team, from.x, 5, from.z, x, z, { time: 2, fall: 18, size: .9, colour: '#77736c', boom: .6, reach: 3.4 });
      if (c.name === 'missiletruck') return shell(army, team, from.x, 5, from.z, x, z, { time: 1.6, fall: 14, size: .5, long: 4, colour: '#f3f3f3', trail: '#efe9e2', boom: 1.3, reach: 4 });
      const ahead = c.name.includes('tank') ? 6 : 3;
      bit(from.x, 2.6, from.z + way * ahead, { life: .12, size: 1.8, colour: '#ffcf6b', lit: true });
      smoke(from.x, 2.2, from.z + way * ahead, 8, 2, '#ece7dd', way);
      shell(army, team, from.x, 2.6, from.z + way * ahead, x, z, { time: .7, fall: 8, size: .4, long: 2, colour: '#2b2a29', boom: c.name === 'cannon' ? .6 : 1, reach: 3 });
    });
  });
  if (team === 'red') army.flyers.filter(f => f.name === 'helicopter').forEach(f => { for (let i = 0; i < 4; i++) after(.2 + i * .22, () => { const [x, z] = foe(), p = f.g.position; shell(army, team, p.x + (i % 2 ? 2 : -2), p.y, p.z + 2, x, z, { time: .8, fall: 3, size: .35, long: 4, colour: '#f3f3f3', trail: '#efe9e2', boom: .8, reach: 3 }); }); });
  if (army.rails && team === 'red') [-9, -17.4, -25.8].forEach((dx, i) => after(.3 + i * .25, () => { const [x, z] = foe(), at = armoured.position.x + dx; bit(at, 4.6, RAIL + 5, { life: .12, size: 2, colour: '#ffcf6b', lit: true }); smoke(at, 4.4, RAIL + 5, 8, 2, '#ece7dd', 1); shell(army, team, at, 5, RAIL + 5, x, z, { time: 1.2, fall: 14, size: .5, colour: '#2b2a29', boom: 1.2, reach: 3.6 }); }));
};

const looks = [
  { site: 'hall', eye: [34, 17, 64], aim: [0, 16, -20], sky: '#a8d4f2', sun: [40, 52, 46], power: 3.2, light: '#fff3dc', night: 0 },
  { site: 'hall', eye: [25, 13, 19], aim: [0, 10, -24], sky: '#8fc8f0', sun: [30, 60, 40], power: 3.4, light: '#fffaf0', night: 0 },
  { site: 'station', eye: [-46, 15, 34], aim: [4, 4, 2], sky: '#b5dbef', sun: [-20, 60, 44], power: 3.4, light: '#fff6e4', night: 0 },
  { site: 'wall', army: 0, eye: [50, 17, 90], aim: [-3, 4, 50], sky: '#a9d6f0', sun: [40, 56, 70], power: 3.4, light: '#fff3dc', night: 0 },
  { site: 'guns', army: 1, eye: [-58, 17, 66], aim: [0, 1, 60], sky: '#c5dceb', sun: [-40, 50, 80], power: 3.2, light: '#fff0d6', night: 0 },
  { site: 'guns', army: 2, eye: [46, 19, 78], aim: [-6, 4, 44], sky: '#bfc6c9', sun: [44, 48, 70], power: 2.4, light: '#ffe6cc', night: .1 },
  { site: 'radar', army: 3, eye: [-50, 11, 84], aim: [4, 11, 46], sky: '#f0c79c', sun: [-60, 34, 80], power: 3.3, light: '#ffcf94', night: .2 },
  { site: 'radar', army: 4, eye: [47, 9, 82], aim: [-4, 13, 44], sky: '#93a0c6', sun: [62, 26, 74], power: 2.7, light: '#ff9f6b', night: .5 },
  { site: 'radar', eye: [46, 44, 92], aim: [0, 4, -4], sky: '#16233f', sun: [30, 50, 30], power: .75, light: '#9db8ff', night: 1 }
].map(l => ({ ...l, eye: new THREE.Vector3(...l.eye), aim: new THREE.Vector3(...l.aim), sun: new THREE.Vector3(...l.sun), sky: new THREE.Color(l.sky), light: new THREE.Color(l.light) }));

const $ = id => document.getElementById(id);
const sections = [...document.querySelectorAll('[data-look]')];
let builders = 6, credit = 0, stage = 0, last = performance.now(), arrival = 0, push = 0, pushed = 0;
const flying = [];
$('more').onclick = () => { builders = Math.min(24, builders + 2); $('crew').textContent = builders; };
$('less').onclick = () => { builders = Math.max(2, builders - 2); $('crew').textContent = builders; };
$('fire').onclick = () => { const army = armies.find(a => a.on); if (army) volley(army, 'red'); };
$('charge').onclick = () => { push = push > 0 ? 0 : 7; };

const measure = () => {
  const mid = innerHeight * .5;
  let s = 0;
  sections.forEach((el, i) => {
    const r = el.getBoundingClientRect(), ahead = (r.top + r.height / 2 - mid) / innerHeight;
    if (i > 0 && ahead < 1) s = Math.max(s, i - Math.max(0, ahead));
  });
  return s;
};
const fit = () => {
  const w = innerWidth, h = innerHeight, narrow = w < 800;
  renderer.setPixelRatio(Math.min(devicePixelRatio, 1.75));
  renderer.setSize(w, h, false);
  camera.aspect = w / h;
  camera.fov = narrow ? 52 : 32;
  camera.setViewOffset(w, h, narrow ? 0 : -w * .17, narrow ? -h * .1 : 0, w, h);
};
addEventListener('resize', fit);
fit();

const current = () => {
  const wanted = sites[looks[Math.round(stage)].site];
  return wanted.placed < wanted.blocks.length ? wanted : crew.find(s => s.placed < s.blocks.length);
};
const send = (p, site) => {
  const side = Math.floor(Math.random() * 3), t = Math.random();
  if (side === 0) p.goal.set(site.x0 + t * site.w, 0, site.z0 + site.d + 1.5);
  else p.goal.set(side === 1 ? site.x0 - 1.5 : site.x0 + site.w + 1.5, 0, site.z0 + t * site.d);
};
const from = new THREE.Vector3(), aimAt = new THREE.Vector3(), eye = new THREE.Vector3(), aim = new THREE.Vector3(), sky = new THREE.Color();
const finish = site => { site.blocks.forEach(k => settle(site, k)); site.placed = site.blocks.length; };
if (still) crew.forEach(finish);
stage = measure();
if (!still) while (sites.hall.placed < 760) settle(sites.hall, sites.hall.blocks[sites.hall.placed++]);

const place = new THREE.Matrix4(), limb = new THREE.Matrix4(), turnTo = new THREE.Euler(), quat = new THREE.Quaternion(), size = new THREE.Vector3();
const PATHS = {
  hang: s => [[-26, 27 + Math.sin(s * .6) * .8, 52], 0, 0, 0],
  circle: s => { const a = s * .55; return [[Math.sin(a) * 42, 24 + Math.sin(a * 2) * 3, 58 + Math.cos(a) * 26], Math.atan2(Math.cos(a) * 42, -Math.sin(a) * 26), 0, -.55]; },
  circle2: s => { const a = s * .55 - .32; return [[Math.sin(a) * 46, 27 + Math.sin(a * 2) * 3, 58 + Math.cos(a) * 30], Math.atan2(Math.cos(a) * 46, -Math.sin(a) * 30), 0, -.55]; },
  pass: s => [[-95 + (s * 13) % 190, 33, 74], Math.PI / 2, 0, 0],
  hover: s => [[-15 + Math.sin(s * .5) * 6, 17 + Math.sin(s * .9), 50 + Math.sin(s * .37) * 4], Math.sin(s * .4) * .3, .14, Math.cos(s * .5) * -.16],
  hover2: s => [[17 + Math.sin(s * .45 + 2) * 6, 21 + Math.sin(s * .8 + 1), 45 + Math.sin(s * .33) * 4], Math.sin(s * .36 + 1) * .3 - .2, .14, Math.cos(s * .45 + 2) * -.16],
  dash: s => [[120 - (s * 62) % 520, 31, 62], -Math.PI / 2, 0, -.1],
  dash2: s => [[134 - (s * 62) % 520, 34, 70], -Math.PI / 2, 0, -.1],
  tour: s => { const a = s * .3 + 1; return [[Math.sin(a) * 40, 29 + Math.sin(s * .7), -26 + Math.cos(a) * 26], Math.atan2(Math.cos(a) * 40, -Math.sin(a) * 26), .16, -.18]; }
};
const fly = (f, s, now) => {
  const [p, yaw, pitch, roll] = PATHS[f.path](s);
  f.g.position.set(...p); f.g.rotation.set(pitch, yaw, roll, 'YXZ');
  f.moving.forEach(({ n, m }) => { if (n === 'rotor') m.rotation.y = now / 38; if (n === 'prop') m.rotation.z = now / 30; if (n === 'tail') m.rotation.x = now / 34; });
};
const wage = (army, dt, now) => {
  const s = army.since += dt;
  const march = still ? 1 : 1 - (1 - Math.min(1, s / 3.2)) ** 2.4, walking = march < .985;
  pushed += ((push > 0 ? 13 : 0) - pushed) * Math.min(1, dt * 1.6);
  const rushing = Math.abs((push > 0 ? 13 : 0) - pushed) > .6;
  for (const pool of army.pools) {
    pool.men.forEach((m, i) => {
      const red = m.team === 'red';
      m.now = m.z + (red ? -16 : 34) * (1 - march) + (red ? pushed : 0);
      if (m.down) { m.down -= dt; if (m.down <= 0) { m.down = 0; m.back = 1; } }
      m.back = Math.max(0, (m.back || 0) - dt * .7);
      const fallen = m.down ? Math.min(1, (6 - m.down) * 3) : 0, stride = walking || red && rushing || m.back ? Math.sin(now / 95 + m.phase) * .65 : 0;
      turnTo.set(-fallen * 1.5, (red ? 0 : Math.PI) + m.turn, 0, 'YXZ');
      place.compose(from.set(m.x, m.down && m.down < .6 ? (m.down - .6) * 2 : Math.abs(stride) * .1, m.now + (red ? -1 : 1) * m.back * 9), quat.setFromEuler(turnTo), size.setScalar(1.3));
      for (const { n, p, mesh } of pool.parts) {
        limb.makeRotationX(n === 'legL' ? stride : n === 'legR' ? -stride : 0).setPosition(...p);
        mesh.setMatrixAt(i, limb.premultiply(place));
      }
    });
    pool.parts.forEach(q => { q.mesh.instanceMatrix.needsUpdate = true; });
  }
  for (const c of army.craft) {
    const red = c.team === 'red', armour = c.name.includes('tank');
    c.kick = Math.max(0, c.kick - dt * 1.6);
    c.g.position.set(c.x, 0, c.z + (red ? -18 : 34) * (1 - march) + (red && armour ? pushed : 0) - (red ? 1 : -1) * c.kick * .8);
    c.g.rotation.y = red ? 0 : Math.PI;
    c.moving.forEach(({ n, m }) => { if (n === 'turret') m.rotation.y = Math.sin(now / 1900 + c.x) * .3; if (n === 'arm') m.rotation.x = c.kick > 0 ? c.kick * 1.3 : 0; });
    if (armour && (walking || red && rushing) && Math.random() < dt * 9) smoke(c.x + (Math.random() - .5) * 3, .3, c.g.position.z - (red ? 3 : -3), 1, .8, '#b9a57e');
  }
  army.flyers.forEach(f => {
    fly(f, s, now);
    if (f.name === 'bomber' && Math.abs(f.g.position.x) < 34 && Math.random() < dt * 3.4) shell(army, 'red', f.g.position.x, 31, 74, f.g.position.x + 6, 79, { time: 1.7, fall: 21, size: .5, long: 2, colour: '#33362b', boom: 1.2, reach: 3.4 });
  });
  army.next -= dt;
  if (army.next < 0) { army.next = 3.4 + Math.random(); army.side = army.side === 'red' ? 'blue' : 'red'; volley(army, army.side); }
};
const drift = dt => {
  let dull = 0, bright = 0;
  for (let i = bits.length - 1; i >= 0; i--) {
    const b = bits[i];
    b.age += dt;
    if (b.age >= b.life) { bits.splice(i, 1); if (b.done) b.done(); continue; }
    b.vy -= b.fall * dt; b.x += b.vx * dt; b.y += b.vy * dt; b.z += b.vz * dt;
    if (!b.aimed && b.y < .1) { b.y = .1; b.vy = 0; }
    if (b.trail && Math.random() < .6) bit(b.x, b.y, b.z, { life: .8, size: .5, grow: .8, colour: b.trail });
  }
  for (const b of bits) {
    const close = Math.min(1, Math.max(0, (Math.hypot(b.x - eye.x, b.y - eye.y, b.z - eye.z) - 24) / 16));
    if (!close) continue;
    const t = b.age / b.life, k = b.size * (1 + b.grow * b.age) * (b.aimed ? 1 : t > .6 ? (1 - t) / .4 : 1) * close;
    if (b.aimed) { from.set(b.vx, b.vy, b.vz).normalize(); quat.setFromUnitVectors(aimAt.set(0, 0, 1), from); } else quat.setFromEuler(turnTo.set(b.spin, b.spin * 2, 0));
    place.compose(from.set(b.x, b.y, b.z), quat, size.set(k, k, k * b.long));
    const mesh = b.lit ? sparks : puffs, slot = b.lit ? bright++ : dull++;
    mesh.setMatrixAt(slot, place); mesh.setColorAt(slot, tint.set(b.colour));
  }
  puffs.count = dull; sparks.count = bright;
  for (const m of [puffs, sparks]) { m.instanceMatrix.needsUpdate = true; m.instanceColor.needsUpdate = true; }
};

let shownMode = '';
new IntersectionObserver(([e]) => document.querySelector('.orders').classList.toggle('away', e.isIntersecting), { rootMargin: '-45% 0px -45% 0px' }).observe(document.querySelector('.shots'));
const frame = now => {
  const dt = Math.min(.05, (now - last) / 1000);
  last = now;
  stage += (measure() - stage) * (still ? 1 : 1 - Math.exp(-dt * 5));
  const i = Math.min(looks.length - 2, Math.floor(stage)), raw = stage - i, t = raw * raw * (3 - 2 * raw);
  const a = looks[i], b = looks[i + 1];
  eye.lerpVectors(a.eye, b.eye, t); aim.lerpVectors(a.aim, b.aim, t);
  if (a.army !== undefined && b.army !== undefined) { eye.z += Math.sin(t * Math.PI) * 26; eye.y += Math.sin(t * Math.PI) * 9; }
  if (!still) { eye.x += Math.sin(now / 5200) * .8; eye.y += Math.sin(now / 4100) * .35; }
  camera.position.copy(eye); camera.lookAt(aim);
  sky.lerpColors(a.sky, b.sky, t);
  scene.background = sky; scene.fog.color.copy(sky);
  const front = (a.army === undefined ? 0 : 1 - t) + (b.army === undefined ? 0 : t);
  sun.target.position.set(0, 0, front * 44);
  sun.position.lerpVectors(a.sun, b.sun, t); sun.position.z += front * 24; sun.color.lerpColors(a.light, b.light, t);
  sun.intensity = a.power + (b.power - a.power) * t;
  const night = a.night + (b.night - a.night) * t;
  air.intensity = 1.7 - night * 1.15;
  air.color.copy(sky).lerp(tint.set('#ffffff'), .6 - night * .3);
  glass.emissiveIntensity = night * 1.1;

  const site = current();
  if (site) {
    if (stage > 2.6 && site === sites.wall && !still && site.placed < 1300) while (site.placed < 1300) settle(site, site.blocks[site.placed++]);
    credit += dt * builders * (stage > 2.6 ? 80 : 18);
    while (credit >= 1 && site.placed < site.blocks.length) {
      credit--;
      const k = site.blocks[site.placed++], p = people[site.placed % builders];
      if (flying.length < 90) flying.push({ site, k, t: 0, x: p.g.position.x, z: p.g.position.z }); else settle(site, k);
    }
  }
  for (let f = flying.length - 1; f >= 0; f--) {
    const q = flying[f], k = q.k;
    q.t += dt / .55;
    if (q.t >= 1) { settle(q.site, k); flying.splice(f, 1); continue; }
    const e = 1 - (1 - q.t) ** 3;
    from.set(q.x, 1.6, q.z).lerp(aimAt.set(k.x, k.y, k.z), e);
    from.y += Math.sin(q.t * Math.PI) * 3;
    q.site.meshes[k.group].setMatrixAt(k.slot, spot.makeScale(.5 + e * .5, .5 + e * .5, .5 + e * .5).setPosition(from));
    q.site.meshes[k.group].instanceMatrix.needsUpdate = true;
  }
  people.forEach((p, n) => {
    p.g.visible = n < builders;
    p.load.visible = n < builders && !!site;
    p.rest -= dt;
    const far = p.goal.distanceTo(p.g.position);
    if (p.site !== site || far < .4 && p.rest < 0) { p.site = site; p.rest = .6 + Math.random() * 2; if (site) send(p, site); else p.goal.set((Math.random() - .5) * 40, 0, -12 + Math.random() * 3); }
    if (far > .4) {
      const step = Math.min(far, dt * (far > 20 ? 14 : 5));
      from.subVectors(p.goal, p.g.position).normalize();
      p.g.position.addScaledVector(from, step);
      p.g.rotation.y = Math.atan2(from.x, from.z);
      p.g.position.y = Math.abs(Math.sin(now / 90 + n)) * .22;
    }
  });
  const live = looks[Math.round(stage)].army;
  armies.forEach((army, n) => {
    const on = n === live;
    if (on && !army.on) { army.since = 0; army.next = 3.4; army.side = 'blue'; army.soldiers.forEach(m => { m.down = m.back = 0; }); push = pushed = 0; }
    if (!on && army.on) { later.length = 0; bits.forEach(q => { q.done = null; }); }
    army.on = army.home.visible = on;
    if (on) wage(army, dt, now);
  });
  push = Math.max(0, push - dt);
  for (let k = later.length - 1; k >= 0; k--) if ((later[k].t -= dt) <= 0) later.splice(k, 1)[0].run();
  drift(dt);
  guest.g.visible = stage < 1.6 || stage > 7.6;
  if (guest.g.visible) fly(guest, now / 1000, now);

  arrival = (arrival + dt) % 26;
  const inbound = Math.min(1, arrival / 9), outbound = Math.max(0, (arrival - 15) / 11), war = live === 2;
  train.visible = live === undefined;
  train.position.x = still ? 40 : -150 + 190 * (1 - (1 - inbound) ** 3) + 170 * outbound ** 2.4;
  armoured.visible = war;
  if (war) armoured.position.x = still ? 14 : -60 + 74 * (1 - (1 - Math.min(1, armies[2].since / 5)) ** 3);

  const mode = live === undefined ? 'build' : 'war' + live;
  if (mode !== shownMode) {
    shownMode = mode;
    $('build').hidden = live !== undefined; $('war').hidden = live === undefined;
    if (live !== undefined) $('fire').textContent = armies[live].word;
  }
  const standing = live === undefined ? null : armies[live].soldiers.filter(m => m.team === 'red' && !m.down).length;
  const label = live !== undefined ? 'Your army' : site ? site.label : 'Nothing left to build';
  if ($('job').textContent !== label) $('job').textContent = label;
  const text = live !== undefined ? `${standing} soldiers standing` : site ? `${site.placed.toLocaleString('en')} / ${site.blocks.length.toLocaleString('en')} blocks` : '';
  if ($('done').textContent !== text) $('done').textContent = text;
  camera.updateProjectionMatrix();
  renderer.render(scene, camera);
  requestAnimationFrame(frame);
};
requestAnimationFrame(frame);

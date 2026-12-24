// Facts about the server used on the website. Prices, ranks, rules and news come from the shared ../../src/content.js.
import { RANKS, KEYS, SHARDS, BUNDLES, EXTRAS, COMPARE, RULES, TEAM, NEWS, IP, BEDROCK_PORT, DISCORD, DISCORD_INVITE_API, TIKTOK, YOUTUBE, STATUS_API, STATUS_API_BACKUP } from '../../src/content.js';

export { RANKS, KEYS, SHARDS, BUNDLES, EXTRAS, COMPARE, RULES, TEAM, NEWS, IP, BEDROCK_PORT, DISCORD, DISCORD_INVITE_API, TIKTOK, YOUTUBE, STATUS_API, STATUS_API_BACKUP };
export const SITE = 'https://store.chickensmp.net';
export const GOAL = 30; // euros a month, start value until /api/goal answers (owners change it on /stats)
export const PENGU = 'https://penguhost.com/?ref=CHICKEN';

export { SALE, saleOn } from './const.js';
import { SALE } from './const.js';
export const euro = (n) => `€${n.toFixed(2)}`;
export const num = (s) => Number(String(s).replace(/[^0-9.]/g, ''));
const single = (b) => (b.rank ? num(RANKS.find((r) => r.name === b.rank).price) : 0) + b.keys.reduce((n, [k, x]) => { const key = KEYS.find((y) => y.name === k); return n + (x === 5 ? num(key.perks[1].slice(6)) : x * num(key.price)); }, 0) + (b.shards ? num(SHARDS.find((x) => x[0] === b.shards)[1]) : 0);
export const saves = (b) => Math.floor((1 - num(b.price) / single(b)) * 100); // percent less than buying every part on its own
export const salePrice = (s) => euro(Math.round(num(s) * (1 - SALE.off) * 100) / 100);

export const RELICS = [
  ['winterpiercer', 'Winterpiercer', 'legendary', 'frost', 9, 'Throw the spear. It freezes the target, bursts into ice and flies back to you.', 'Wirf den Speer. Er friert dein Ziel ein, platzt in Eis und fliegt zu dir zurück.'],
  ['icebreaker', 'Icebreaker', 'epic', 'frost', 9, 'Split the ground. A line of ice spikes breaks out in front of you and bursts at its end.', 'Spalte den Boden. Vor dir bricht eine Reihe Eisstacheln heraus, die am Ende zerplatzt.'],
  ['blizzard_staff', 'Blizzard Staff', 'rare', 'frost', 6, 'Fire seven ice shards that find their target on their own.', 'Feuere sieben Eissplitter ab, die ihr Ziel selbst finden.'],
  ['frostfang_crown', "Frostfang's Crown", 'epic', 'frost', 60, 'You can never freeze. Below four hearts an ice shield protects you.', 'Du frierst nie ein. Unter vier Herzen schützt dich ein Eisschild.'],
  ['emberreaper', 'Emberreaper', 'legendary', 'molten', 9, 'Throw the scythe. It burns everyone it cuts, explodes at the farthest point and flies back to you.', 'Wirf die Sense. Sie verbrennt jeden, den sie trifft, explodiert am weitesten Punkt und fliegt zu dir zurück.'],
  ['wardenbreaker', 'Wardenbreaker', 'epic', 'molten', 11, 'Slam the ground. The shock wave throws everyone near you into the air.', 'Schlag auf den Boden. Die Schockwelle wirft alle um dich herum in die Luft.'],
  ['cinder_fang', 'Cinder Fang', 'rare', 'molten', 6, 'Dash forward in flames and burn everyone in your way. It ends with an explosion.', 'Spring in Flammen nach vorne und verbrenne jeden, der im Weg steht. Am Ende kommt eine Explosion.'],
  ['warden_horns', "Warden's Horns", 'epic', 'molten', 60, 'Fire and lava can’t hurt you. Below four hearts you get stronger.', 'Feuer und Lava machen dir nichts. Unter vier Herzen wirst du stärker.'],
  ['voidreaper', 'Voidreaper', 'legendary', 'void', 11, 'Throw the scythe. Click again while it flies to teleport to it with a shock wave.', 'Wirf die Sense. Klick nochmal, während sie fliegt, und du teleportierst dich mit einer Schockwelle zu ihr.'],
  ['riftblade', 'Riftblade', 'epic', 'void', 8, 'Blink nine blocks forward and cut everyone on the way twice.', 'Spring neun Blöcke nach vorne und triff jeden auf dem Weg zweimal.'],
  ['singularity', 'Singularity', 'rare', 'void', 16, 'Throw a black hole. It pulls enemies in and collapses after three seconds.', 'Wirf ein schwarzes Loch. Es zieht Gegner an und fällt nach drei Sekunden zusammen.'],
  ['voidstring', 'Voidstring', 'epic', 'void', 12, 'Full shots fly dead straight. Sneak while shooting to call down a rain of stars.', 'Volle Schüsse fliegen schnurgerade. Geduckt rufst du einen Sternenregen.'],
  ['trinity', 'Trinity', 'mythic', 'any', 6, 'Every swing is another element: a fire wave, an ice wave, a void wave.', 'Jeder Schlag ist ein anderes Element: Feuerwelle, Eiswelle, Leerenwelle.'],
].map(([id, name, rarity, from, cd, en, de]) => ({ id, name, rarity, from, cd, en, de }));

export const BOSSES = [
  { id: 'frost', art: 'frost', name: 'Frostfang', place: 'Frostfang Caverns', attacks: { en: ['Frost beam', 'Avalanche', 'Blizzard', 'Ice prison'], de: ['Froststrahl', 'Lawine', 'Blizzard', 'Eisgefängnis'] },
    en: 'He waits at the end of the ice, past an abyss with one narrow bridge. His crystals keep shooting at you until you break them.',
    de: 'Er wartet am Ende des Eises, hinter einem Abgrund mit einer schmalen Brücke. Seine Kristalle schießen auf dich, bis du sie zerschlägst.' },
  { id: 'molten', art: 'molten', name: 'The Molten Warden', place: 'The Hollow Depths', attacks: { en: ['Inferno beam', 'Eruption', 'Meteor rain', 'Charge'], de: ['Infernostrahl', 'Eruption', 'Meteorregen', 'Ansturm'] },
    en: 'His arena is a ring of lava. One of his beams sweeps the whole floor at knee height, so jump. When he is nearly down he gets faster.',
    de: 'Seine Arena ist ein Ring aus Lava. Einer seiner Strahlen fegt auf Kniehöhe über den ganzen Boden, also spring. Wenn er fast besiegt ist, wird er schneller.' },
  { id: 'void', art: 'void', name: 'The Void Herald', place: 'The Void Rift', attacks: { en: ['Eye beam', 'Blink strike', 'Gravity rift', 'Dragon breath'], de: ['Augenstrahl', 'Blinkschlag', 'Schwerkraftriss', 'Drachenatem'] },
    en: 'He blinks behind you, opens rifts that drag you in and is shielded by End crystals. Break them to hurt him fully.',
    de: 'Er taucht hinter dir auf, öffnet Risse, die dich ansaugen, und heilt sich mit Endkristallen. Zerstör zuerst die Kristalle.' },
];

export const EFFECTS = [
  ['supernova', 'Supernova', 'They become a star. Then it dies.', 'Sie werden ein Stern. Dann stirbt er.'],
  ['chicken_god', 'Chicken God', 'It lands, it lays, they hatch.', 'Es landet, es legt, sie schlüpfen.'],
  ['kraken', 'Kraken', 'Five arms from the deep.', 'Fünf Arme aus der Tiefe.'],
  ['train', 'Express Train', 'Do not stand on the tracks.', 'Nicht auf den Gleisen stehen.'],
  ['meteor', 'Meteor', 'A burning rock out of the sky.', 'Ein brennender Fels vom Himmel.'],
  ['ufo', 'Abducted', 'They wanted to believe.', 'Sie wollten es ja glauben.'],
  ['judgement', 'Judgement', 'Three seals break, the mace falls.', 'Drei Siegel brechen, der Streitkolben fällt.'],
  ['rubber_duck', 'Rubber Duck', 'Flattened by a very big duck.', 'Platt gemacht von einer sehr großen Ente.'],
].map(([id, name, en, de]) => ({ id, name, en, de }));

export const DAYS = [
  ['/rtp', 'Land somewhere nobody has been and build a home', 'Lande irgendwo, wo noch niemand war, und bau dir ein Zuhause'],
  ['/sell', 'Turn your harvest, ores and fish into money', 'Mach deine Ernte, Erze und Fische zu Geld'],
  ['/ah', 'Trade with everyone in the auction house', 'Handle im Auktionshaus mit allen anderen'],
  ['/orders', 'Say what you need and let others bring it', 'Sag, was du brauchst, und lass es dir bringen'],
  ['/fish', 'Catch 100 kinds of fish you won’t find in vanilla', 'Fang 100 Fischarten, die es sonst nicht gibt'],
  ['/event', 'Join spleef, parkour, murder mystery and team fights', 'Mach mit bei Spleef, Parkour, Murder Mystery und Teamkämpfen'],
  ['/team', 'Found a team with your friends', 'Gründe ein Team mit deinen Freunden'],
  ['/quests', 'Finish quests and get paid', 'Erledige Quests und lass dich bezahlen'],
  ['/daily', 'Pick up a reward every day', 'Hol dir jeden Tag eine Belohnung'],
].map(([cmd, en, de]) => ({ cmd, en, de }));

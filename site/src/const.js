// Small constants for the script that runs on every page (kept apart, so it stays tiny).
export const STATUS_API = 'https://api.mcsrvstat.us/3/chickensmp.net';
export const STATUS_API_BACKUP = 'https://api.mcstatus.io/v2/status/java/chickensmp.net';
export const DISCORD_INVITE_API = 'https://discord.com/api/v9/invites/chickensmp?with_counts=true';
// Christmas sale: on = false switches it off everywhere (no strip, no crossed-out prices). Otherwise it ends by itself after `until`.
export const SALE = { on: false, from: '2026-12-23T00:00:00+01:00', until: '2027-01-12T23:59:59+01:00', off: 0.3 };
export const saleOn = (now = Date.now()) => SALE.on && now >= Date.parse(SALE.from) && now <= Date.parse(SALE.until);

// The shop is not open yet: the store page shows 'coming soon' instead of prices and buy buttons. false = normal store.
export const STORE_SOON = true;

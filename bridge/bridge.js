import 'dotenv/config';
import { WebSocketServer } from 'ws';
import { Client, GatewayIntentBits, Events } from 'discord.js';
import makeWASocket, { useMultiFileAuthState, DisconnectReason, fetchLatestBaileysVersion } from '@whiskeysockets/baileys';
import qrcode from 'qrcode-terminal';
import pino from 'pino';

// Local only. Browsers send an Origin header, the mod does not: this keeps web pages out.
const wss = new WebSocketServer({ host: '127.0.0.1', port: 8765, verifyClient: ({ origin }) => !origin });
const chats = new Map();
const send = (data) => wss.clients.forEach((c) => c.send(JSON.stringify(data)));
const sendChats = () => send({ type: 'chats', chats: [...chats.values()] });
const addChat = (id, source, name) => {
  if (chats.get(id)?.name === name) return;
  chats.set(id, { id, source, name });
  sendChats();
};

const discord = new Client({
  intents: [GatewayIntentBits.Guilds, GatewayIntentBits.GuildMessages, GatewayIntentBits.MessageContent],
});
discord.once(Events.ClientReady, () => {
  discord.channels.cache
    .filter((c) => c.guild && c.isTextBased() && !c.isThread())
    .forEach((c) => addChat(`dc:${c.id}`, 'discord', `${c.guild.name} #${c.name}`));
  console.log('Discord ready');
});
discord.on(Events.MessageCreate, (m) => {
  if (!m.guild || m.author.id === discord.user.id) return;
  const name = `${m.guild.name} #${m.channel.name}`;
  addChat(`dc:${m.channelId}`, 'discord', name);
  send({ type: 'msg', source: 'discord', chatId: `dc:${m.channelId}`, messageId: m.id, chat: `#${m.channel.name}`,
    sender: m.member?.displayName ?? m.author.username, text: m.cleanContent || '[attachment]' });
});

let wa;
const recent = new Map(); // message id -> message, so replies can quote it
async function startWhatsApp() {
  const { state, saveCreds } = await useMultiFileAuthState('wa-session');
  const { version } = await fetchLatestBaileysVersion();
  wa = makeWASocket({ auth: state, version, logger: pino({ level: 'silent' }), markOnlineOnConnect: false });
  wa.ev.on('creds.update', saveCreds);
  wa.ev.on('connection.update', async ({ connection, qr, lastDisconnect }) => {
    if (qr) qrcode.generate(qr, { small: true });
    if (connection === 'open') {
      console.log('WhatsApp ready');
      const groups = await wa.groupFetchAllParticipating();
      Object.values(groups).forEach((g) => addChat(g.id, 'whatsapp', g.subject));
    }
    if (connection === 'close') {
      if (lastDisconnect?.error?.output?.statusCode === DisconnectReason.loggedOut)
        console.log('Logged out. Delete the wa-session folder and restart.');
      else setTimeout(startWhatsApp, 3000);
    }
  });
  wa.ev.on('messages.upsert', ({ messages, type }) => {
    if (type !== 'notify') return;
    for (const m of messages) {
      const id = m.key.remoteJid;
      if (!m.message || m.key.fromMe || !id || id === 'status@broadcast') continue;
      const group = id.endsWith('@g.us');
      const name = group ? chats.get(id)?.name ?? 'Group' : m.pushName || id.split('@')[0];
      addChat(id, 'whatsapp', name);
      recent.set(m.key.id, m);
      if (recent.size > 200) recent.delete(recent.keys().next().value);
      send({ type: 'msg', source: 'whatsapp', chatId: id, messageId: m.key.id, chat: name,
        sender: m.pushName || 'someone',
        text: m.message.conversation || m.message.extendedTextMessage?.text || '[media]' });
    }
  });
}

wss.on('connection', (ws) => {
  ws.send(JSON.stringify({ type: 'chats', chats: [...chats.values()] }));
  ws.on('message', async (raw) => {
    try {
      const { type, chatId, messageId, text } = JSON.parse(raw);
      if (type !== 'reply' || !chats.has(chatId) || !text) return;
      if (chatId.startsWith('dc:')) {
        const channel = await discord.channels.fetch(chatId.slice(3));
        await channel.send({ content: text, allowedMentions: { parse: [] },
          reply: { messageReference: messageId, failIfNotExists: false } });
      } else {
        await wa.sendMessage(chatId, { text }, { quoted: recent.get(messageId) });
      }
      send({ type: 'status', text: 'reply sent' });
    } catch (e) {
      console.error(e);
      send({ type: 'status', text: 'reply failed, check the bridge window' });
    }
  });
});

if (process.env.DISCORD_TOKEN) discord.login(process.env.DISCORD_TOKEN).catch((e) => console.error('Discord:', e.message));
if (process.env.WHATSAPP !== 'off') startWhatsApp().catch((e) => console.error('WhatsApp:', e.message));
console.log('Bridge on ws://127.0.0.1:8765');

# Chat Cards (Fabric 1.21.11)

Keys: Right Shift = settings, G = reply mode (click REPLY, type, Enter).

## Build the jar with GitHub
1. Make a new GitHub repository and upload everything in this folder, including `.github`.
2. Open the Actions tab, wait for "build", download `chatcards-jar`.
3. Put the jar (not the -sources one) and Fabric API in `.minecraft/mods`.

## Run the bridge (keep it open while you play)
1. Install Node.js 20 or newer.
2. Discord: in the Developer Portal create an app and bot, turn on Message Content Intent,
   invite it with View Channels, Send Messages and Read Message History.
3. In `bridge/`, copy `.env.example` to `.env` and paste the bot token.
4. `npm install`, then `npm start`. Scan the QR with WhatsApp > Linked devices.
5. In game, press Right Shift and tick the chats you want. Nothing shows until you do.

Never upload `.env` or `wa-session/`: they give access to your accounts.
WhatsApp uses an unofficial library, which can get a number banned.

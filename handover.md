# HANDOFF — read this first

You are picking up **WDF Live**. The backend and web app are **built,
deployed and serving real meetings**. Your job now is the **Android app**, and
you are running **on the user's Mac** so you can drive an emulator and read
live logcat (§8 explains why).

You do not need the servers to start — the Android app talks to the live API
over HTTPS (§5). You only SSH to a server for backend changes (e.g. adding FCM
dispatch), and §4 has the details when you do.

This document exists so you do not re-derive context or re-litigate decisions
already settled. **Read §2 and §8 before writing anything.**

**The user is Blessing Murauro.** Direct, moves fast, dislikes ceremony. Tells
you plainly when something is wrong — believe him the first time. He has caught
this project's assistant reporting success without checking; do not do that.
Verify, then claim.

---

## 1. What this is

**WDF** is an organisation in Southern Africa that supports churches — pastor
stipends, sound systems, practical help. They have a WhatsApp group of **1000+
church members and representatives** across several countries and hold **live
meetings with them most days**.

**WDF Live** is the platform those meetings run on. Live audio, one room,
everyone.

- **Members** listen, raise a hand, react.
- **Speakers** talk (the "stage", capped at 12).
- **Admins** schedule meetings, open/close them, and moderate live.

**Phase 2 (later, not now):** partner churches run their own meetings. The
database is already multi-tenant for this — do not "simplify" it away.

---

## 2. Settled decisions — do not re-open without a reason

These were each argued through with the user. Reversing one silently will
break something real.

| Decision | Why |
|---|---|
| **Audio only for the audience** | Video to 1000 listeners is ~500–700 Mbps of fan-out per stream. Bandwidth, not CPU, is the wall. |
| **One room, one server, permanently** | LiveKit docs: *"a room must fit on a single node."* Adding servers scales the number of rooms, never the size of one. There is no horizontal escape hatch. |
| **Listeners are `hidden: true`** | They hear everything but appear in nobody's participant list. Each client tracks ~12 people instead of 1000. The **browser** is what falls over at that scale, not the server. |
| **No SMS/OTP auth** | Costs real money per message with no budget. Auth is phone + password + a rotatable group code. |
| **Passwords use Node's `scrypt`** | argon2/bcrypt need native compilation, which can fail on a rebuild. There is no fallback server. |
| **No webfonts anywhere** | Members pay per megabyte of mobile data. The landing page promises to be light on it. |
| **Ending a meeting is always a person's decision** | The clock never ejects anyone. `ends_at` is a display hint. A janitor closes only meetings that are past their end time **and empty**. |
| **`SPEAKER_SECRET` is dead** | Roles live in Postgres. Tokens are minted from *who you are*, not *what secret you typed*. |
| **Opus at 24 kbps speech + DTX** | Roughly halves what a member downloads over a two-hour meeting. |

---

## 3. Where everything lives

**Two boxes.** Both hold `/opt/livekit-stack` as a git repo.

| | Production | Dev |
|---|---|---|
| Host | **176.9.111.53** (AX42) | 178.104.190.132 (VPS) |
| Hardware | Ryzen 7 PRO 8700GE, 16 threads, 61 GB, bare metal | 4 vCPU, 16 GB |
| Serves | the app: `join` / `livekit` / `turn`.wdf.church | code-server only |
| Flags in `.env` | `SERVE_APP=on CODE_SERVER=off` | `SERVE_APP=off CODE_SERVER=on` |

Production is where members are. The dev box keeps the IDE, holds a cold copy
of the data, and has **different** JWT and LiveKit secrets — nothing minted
there is valid against production.

**Never let both boxes claim the same hostname.** Caddy renews certificates for
whatever it claims, and a box claiming a name that resolves elsewhere fails the
challenge and eventually earns a Let's Encrypt rate limit. That is what the two
flags exist to prevent.

```
/opt/livekit-stack/
├── .env                  ALL SECRETS. chmod 600, gitignored. Never commit, never print.
├── docker-compose.yml    5 services
├── api/                  Fastify + TypeScript + Postgres
│   ├── src/routes/       auth · meetings · admin · devices
│   ├── src/scheduler.ts  opens meetings, sends reminders, janitor
│   └── migrations/       001 init · 002 raised hands · 003 reminders
├── web/                  React + Vite SPA (built to web/dist, served by Caddy)
├── scripts/              gen-secrets · render-config · tune-system · firewall · backup · restore
├── config/*.template     rendered to config/*.yaml by render-config.sh
├── DEPLOY.md             infrastructure runbook — READ THIS TOO
├── PRODUCT-PLAN.md       product architecture and phasing
└── HANDOFF.md            this file
```

### Services

| Service | Role |
|---|---|
| `caddy` | TLS, demuxes :443 by SNI (layer4). Serves the SPA and proxies /api |
| `livekit` | The SFU. **Host networking — mandatory** |
| `redis` | LiveKit coordination |
| `postgres` | App database, loopback only |
| `api` | Fastify on 127.0.0.1:3001 |

### Hostnames

| | |
|---|---|
| `join.wdf.church` | the app + `/api` (same origin, so no CORS) |
| `livekit.wdf.church` | wss signalling |
| `turn.wdf.church` | TURN over TLS on 443 |
| `178-104-190-132.sslip.io` | code-server (the user's browser IDE) |

DNS is Cloudflare. **All records must be grey-cloud / DNS-only.** Proxying kills
TURN outright and breaks ACME. There is also a `*` wildcard pointing at
Hostinger for the user's main site — explicit records override it for those
names only.

---

## 4. Reaching the servers (only when you need them)

Android development needs none of this — skip to §5. You come here only to
change the backend (adding FCM dispatch is the one certain case). From the
Mac:

```bash
ssh -i ~/.ssh/hetzner_ax42 root@176.9.111.53    # production
ssh root@178.104.190.132                        # dev box / IDE
cd /opt/livekit-stack
docker compose ps            # 5 services should be up
curl -s https://join.wdf.church/api/health
```

The deploy key is `/root/.ssh/hetzner_ax42` on the dev box — that is how you
reach production. Its public half is already installed on the AX42, and the
AX42's host keys were verified against the fingerprints in Hetzner's
provisioning email before first connect.

**Rules of engagement:**

- **Never print `.env`, the backup key, or any secret** into the transcript.
- **Never restart services during a live meeting.** Check first:
  `docker exec livekit-postgres psql -U wdflive -d wdflive -tAc "select title from meetings where status='live';"`
- The user's IDE (code-server) runs on the **dev** box on port 8080 behind
  Caddy. Breaking port 443 there cuts his access — it has happened twice.
  Verify a Caddy config renders AND validates before applying it.
- Production and dev now serve different route groups. Check `SERVE_APP` and
  `CODE_SERVER` in `.env` before editing the Caddy template, and re-render both
  boxes after any template change.

---

## 5. The API — this is what Android consumes

Base URL: **`https://join.wdf.church/api`**

There is **no Android-specific backend work**. Everything below already exists
and is in use by the web app.

### Auth

```
POST /auth/register   {name, phone, password, churchCode}
POST /auth/login      {phone, password}
                      -> {access, refresh, user:{id,name,phone,role}}
POST /auth/refresh    {refresh} -> rotates BOTH tokens
POST /auth/logout     {refresh}
GET  /me              -> {id,name,phone,email,role,canCreateMeetings}
```

- Access token is a **15-minute** JWT. Refresh lasts **30 days** and **rotates
  on every use** — store the new one or the member gets logged out.
- Phone numbers are normalised server-side to E.164 (`0771234567` →
  `+263771234567`). Send whatever the user typed.
- Group codes are case- and separator-insensitive.

### Meetings

```
GET  /meetings                    -> {timezone, meetings:[...]}
POST /meetings/:id/join           -> 200 {livekitUrl, token, roomName, role,
                                          canPublish, audienceVisible, meeting}
                                  -> 403 {error:"not_open", startsAt}
POST /meetings/:id/leave
GET  /meetings/:id/attendees?limit&offset  -> {total, attendees:[{name,role,hand_raised}]}
POST /meetings/:id/hand           {raised:boolean}
```

A meeting object:

```json
{ "id": "...", "title": "...", "description": null,
  "startsAt": "2026-07-21T17:00:00.000Z", "durationMins": 120,
  "status": "scheduled|live|ended|cancelled",
  "canJoin": false, "secondsUntilStart": 8040, "participantCount": 847 }
```

**`POST /meetings/:id/join` is the security boundary.** It verifies the session,
reads the role from Postgres, checks the meeting is actually live, records
attendance, and only then mints a LiveKit token. A disabled button in any client
is courtesy; this is the enforcement. Do not try to work around a 403.

### Push (Android uses the same endpoint)

```
GET    /push/key      -> {enabled, publicKey}     (web only, VAPID)
POST   /devices       {kind:"android", token:"<FCM token>"}
DELETE /devices       {token}
```

The scheduler already dispatches reminders at **T-1h** and **T-5min** (or when
an admin opens early), in **batches of 50 a second apart** — a thousand
notifications at once produce a thousand simultaneous joins.

**For Android you must add FCM sending** in `api/src/lib/push.ts` — it currently
only speaks Web Push. The `devices` table already carries `kind='android'`.

### Admin (probably not needed in v1 of the app)

`/admin/users`, `/admin/meetings`, `/admin/meetings/:id/{start,end}`,
`/admin/meetings/:id/participants/:identity/{promote,demote,mute,remove}`,
`/admin/org/rotate-code`.

---

## 6. Joining a meeting from Android

1. `POST /meetings/:id/join`
2. Take `livekitUrl` and `token` from the response
3. Hand them to the **LiveKit Android SDK** (`io.livekit:livekit-android`)
4. Connect. **Arrive muted** — never broadcast someone the instant they land.

Things the web client learned the hard way:

- **Publish defaults:** speech preset (24 kbps mono), DTX on, RED on.
- **Listeners get `canPublish: false` in a signed grant** — the server refuses
  media from them regardless of what the client does.
- **Raise-hand goes through the API, not the data channel.** Hidden listeners
  cannot reliably signal the room, and the admin panel is not inside it.
- **Reactions do go over the data channel** (topic `reaction`, payload
  `{"emoji":"❤️"}`) — listeners keep `canPublishData` even though they cannot
  publish media.
- **The headcount comes from `/meetings/:id/attendees`**, not from the room. A
  client cannot count hidden participants.
- **Foreground service is mandatory** — audio must survive screen lock for a
  two-hour meeting. This is the single biggest Android-specific risk.

---

## 7. Design system

The web app is the reference. Match it.

```
Brand red      #cb1019     rationed: primary action, live dot, the mark
Pressed        #a50d14
Wash           #fdf0f0     live plate background
Ink            #222222     never pure black
Body           #3f3f3f
Muted          #6a6a6a
Canvas         #ffffff
Surface soft   #f7f7f7
Hairline       #dddddd
Error          #c13515     deliberately NOT the brand red
```

- **Derived from the Airbnb system**, with the type ladder scaled ~1.6×. Airbnb
  keeps display sizes modest because photography carries its pages; we have no
  photography, so type and the accent carry it. It also suits a congregation
  spanning generations reading on phones in daylight.
- **Corners:** 16dp buttons, 24dp cards, pills for badges. Nothing sharp.
- **Touch targets:** buttons 62dp tall, inputs 68dp.
- **One elevation tier or flat.** No progressive shadows.
- **Emoji only as reactions** (✋ ❤️ 👍 😂). Everything structural is a drawn
  icon in Solar Duotone's construction.
- **The mark** is a ring with seven points on its circumference — a ring is the
  room, the points are members arriving. Ring in brand red, points in ink.

**Meeting cards carry exactly one big number:** headcount when live, countdown
when not. Never both — two large numbers race each other and neither wins. The
badge names the state in words as well as colour, because roughly one man in
twelve cannot separate the red plate from the grey one.

---

## 8. The Android app — the current phase

**This is what you are here to build.** All the decisions below were made with
the user and should not be re-opened without a reason.

### Scope: a MEMBER app, not a full clone

The web app already does admin, scheduling and live moderation well on a
laptop, and the user keeps using it for that. The Android app is for the ~1000
people who **listen, raise a hand, react, and get promoted to speak**. That is
the whole job. **Do not build admin into the app** unless asked — it doubles
the work and blurs the product.

### Stack (agreed)

| Layer | Choice |
|---|---|
| UI | Kotlin + Jetpack Compose (maps onto the design tokens in §7) |
| Media | LiveKit Android SDK (`io.livekit:livekit-android`) |
| Networking | Retrofit, consuming the API in §5 verbatim |
| Token storage | EncryptedSharedPreferences (refresh token encrypted at rest) |
| Push | Firebase Cloud Messaging |
| Background audio | **Foreground service** — see the risk below |

- **Package name:** `church.wdf.live` (permanent once on the Play Store —
  confirm with the user before the first store upload).
- **Design:** match the web exactly. Brand red `#cb1019`, ink `#222222`, the
  scaled-up type, 16dp/24dp corners, the WDF globe. Assets are in
  `web/public/` (`wdf-logo.png`, `wdf-mark-512.png`, `favicon.png`) — reuse
  them, do not redraw.

### Build order

1. **Scaffold + auth** — login, register, token storage, silent refresh. First
   runnable screen.
2. **Meetings list** — countdown, Join lighting up when live. Poll the API +
   FCM; there is no SSE on mobile (SSE is a web-only nicety).
3. **The room** — join via LiveKit, hear the stage, raise hand, react, get
   promoted live. The heart of it.
4. **Foreground service** — audio survives screen-lock for two hours.
5. **FCM** — reminders. App side AND the server dispatch (see below).

### The three real risks, named up front

1. **Background audio is the hard part.** A two-hour meeting must keep playing
   when the screen locks or the user switches apps. Android fights this; it is
   the single most likely thing to eat time. That is why it is its own phase.
2. **FCM needs a Firebase project** the user creates (their Google account,
   ~5 min) → `google-services.json`. Until it exists, stub push and build
   everything else. Server side, `api/src/lib/push.ts` currently speaks only
   Web Push (VAPID); **FCM sending must be added there** — the `devices` table
   already carries `kind='android'`, and the scheduler already dispatches
   reminders, so this is one new transport, not new plumbing.
3. **Battery/thermals** — two hours of audio + a foreground service on a cheap
   handset. Opus at 24 kbps already helps; keep the service lean.

### How this session works (emulator + live logs)

The user wants an emulator with live logcat, which needs hardware
virtualisation. **You are now running on the Mac for exactly this reason** —
neither server can host the emulator (the dev VPS has no nested virt;
production must not run dev workloads).

- Emulator + Android Studio live on this Mac. Drive it directly: `adb install`,
  `adb logcat`, screenshots, the full loop.
- **Real audio, mic, and background behaviour can only be trusted on a real
  phone** — the emulator fakes audio. Sideload a debug APK to a physical
  handset for those.
- **Build remote logging in from the start** regardless: have the app POST its
  own logs to a `/api/...` endpoint (add one) so logs are readable
  server-side. It survives past launch, across handsets nobody can reach —
  which logcat cannot.

### Getting this repo onto the Mac

There is no git host configured — the repo lives on the two servers. To read
the backend/web code or this doc from the Mac, pull it over SSH from the dev
box (add the deploy key first if needed):

```bash
# on the Mac
mkdir -p ~/wdf && cd ~/wdf
rsync -avz -e ssh root@178.104.190.132:/opt/livekit-stack/ ./livekit-stack/ \
  --exclude node_modules --exclude postgres_data --exclude caddy_data \
  --exclude .env --exclude '*/dist'
cat livekit-stack/HANDOFF.md
```

You mostly will not need it — the Android app talks to the live API, not the
server filesystem. Reach for it to add FCM dispatch to `api/src/lib/push.ts`,
or to copy the brand assets from `web/public/`.

### Where the Android code should live

New project, its own repo on the Mac (or an `android/` folder). It depends on
nothing from the server filesystem — only the API over HTTPS.

---

## 8a. Backend housekeeping still owed by the user

Raised repeatedly, still not done — nag gently, do not nag endlessly:

1. **Copy `/root/.wdflive-backup-key` (on the DEV box) off the machine.**
   Without it every backup is unopenable. Note: after the AX42 migration,
   production has its OWN box — backups and this key need setting up on
   **production** (176.9.111.53) too; the nightly timer currently runs on the
   dev box against dev data.
2. **Configure an offsite backup target** (`BACKUP_RCLONE_REMOTE` in `.env`).
3. **Rotate the group code** before sharing the join link widely — the current
   one has appeared in chat transcripts.

## 9. Gotchas that already cost time

| Trap | What happens |
|---|---|
| Docker NAT for WebRTC media | Collapses at high packet rates, exhausts conntrack. **Host networking is mandatory.** |
| Cloudflare orange cloud | Kills TURN completely and breaks ACME. Must be grey. |
| Caddy `http` app without a `:80` server | **Every certificate request fails** with connection refused. |
| Caddy automatic HTTPS on the internal server | Answers already-decrypted layer4 traffic with *"Client sent an HTTP request to an HTTPS server"*. |
| `chmod 600` root-owned `redis.conf` | Redis drops to uid 999 and crash-loops. |
| `canPublishSources` given strings | **Every speaker token 500s.** Needs `TrackSource` enums. |
| Docker bridge IPs in ICE candidates | 1000 clients each dial unroutable `172.x` first. Pin `rtc.interfaces`. |
| TURN relay range unfirewalled | TURN negotiates, then silently carries no media. |
| Testing reachability with `cat < /dev/tcp/...` | False negatives — `cat` blocks on data. Use connect-only. |
| Host → own public IP | Routes via loopback and **bypasses ufw**. Proves nothing about external reachability. |

---

## 10. State — check it live, don't trust this snapshot

The web app and backend are in production on the AX42 (§3). Rather than trust a
date-stamped list, confirm current state yourself:

```bash
curl -s https://join.wdf.church/api/health          # is the API up
curl -s -o /dev/null -w '%{http_code}\n' https://join.wdf.church/   # is the app up
```

What was true at handoff:

- Load tested: **810 participants, zero join failures**, ~45% of the OLD 4-vCPU
  box. Production is now 16-thread bare metal with far more headroom.
- Confirmed by the user on real devices: signup, the join gate, and
  **raise hand → admin gives mic → microphone appears without rejoining**.
- Screen share and speaker camera work; the room uses a focus view (active
  speaker fills the screen, others in a filmstrip).
- Reminders are Web Push only. **FCM is the Android gap** (§8).
- Backups run on the DEV box only — production needs its own (§8a).

Before the first real 1000-person meeting: rehearse at 50, then 200, then 500
with actual people. Synthetic load cannot reproduce real-world networks.

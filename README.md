# SMS AI Relay

An Android app that acts as an SMS-based AI gateway. Users without internet can send a query via SMS using a special prefix, and the relay phone (which has internet) automatically fetches a response from Google Gemini and sends it back — all over SMS.

```
User (no internet)                Owner's Phone (relay)           Google Gemini
      |                                   |                              |
      |  SMS: "#ask what is gravity?"     |                              |
      |---------------------------------->|                              |
      |                                   |--- API call ---------------->|
      |                                   |<-- AI response -------------|
      |  SMS: "Gravity is a force..."     |                              |
      |<----------------------------------|                              |
```

---

## How It Works

1. A user sends an SMS to the owner's phone number with the prefix `#ask` followed by their query
2. The relay app running on the owner's phone intercepts the SMS
3. It strips the prefix and sends the query to the Gemini AI API
4. The AI response is sent back to the user as an SMS
5. The owner's app shows a live activity feed of all queries and responses

---

## Requirements

- Android 10+ (API 29) on the relay phone
- Active SIM card with SMS capability on the relay phone
- Google Gemini API key (free tier works for light usage)
- **RCS must be disabled** on the relay phone (Settings → Google Messages → RCS chats → Off). If RCS is on, messages from internet-connected senders arrive as RCS and bypass SMS interception.

---

## Setup

1. Clone the repository and open in Android Studio
2. In `app/src/main/java/com/datashare/smsrelay_2/network/AiRepository.kt`, replace the API key:
   ```kotlin
   private const val API_KEY = "YOUR_GEMINI_API_KEY_HERE"
   ```
3. Build and install the app on the relay phone
4. Open the app once to grant SMS permissions
5. Keep the app installed — it works entirely in the background

---

## Usage

From any phone, send an SMS to the relay phone number:

```
#ask your question here
```

Examples:
```
#ask what is photosynthesis?
#ask translate "hello" to French
#ask write a haiku about rain
```

Any SMS not starting with `#ask` is completely ignored by the app.

---

## Project Structure

```
app/src/main/java/com/datashare/smsrelay_2/
├── MainActivity.kt          # Status screen + live activity feed
├── ActivityLog.kt           # In-memory event log (StateFlow singleton)
├── network/
│   ├── AiRepository.kt      # Gemini API calls with retry logic
│   └── AiService.kt         # Retrofit service + request/response models
├── receiver/
│   └── SmsReceiver.kt       # Intercepts incoming SMS, filters by #ask prefix
├── worker/
│   └── SmsRelayWorker.kt    # Background WorkManager job — calls AI, sends reply
└── ui/theme/                # Compose theme files
```

---

## Key Design Decisions

| Decision | Reason |
|---|---|
| WorkManager instead of coroutine in receiver | BroadcastReceiver has a 10s limit; WorkManager has no time limit and handles retries |
| `#ask` prefix filter | Prevents the app processing every SMS on the relay phone |
| Network constraint on WorkRequest | Job waits for internet instead of failing immediately |
| Exponential backoff on 429 | Gemini free tier has rate limits; retries at 5s, 10s, 20s |
| Multipart SMS for responses | AI responses often exceed 160 chars; `sendMultipartTextMessage` handles splitting |
| RCS disabled requirement | RCS bypasses SMS radio entirely; no broadcast is fired for RCS messages |

---

## Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose + Material 3
- **Background work:** WorkManager (CoroutineWorker)
- **Networking:** Retrofit 2 + OkHttp + Gson
- **AI:** Google Gemini API (`gemini-2.5-flash`)

---

## Limitations

- The live activity feed resets when the app is closed (in-memory only)
- Anyone who knows the `#ask` prefix can use your API key — consider adding a phone number allowlist for production use
- SMS length limits apply to queries; very long questions may be truncated by the sender's SMS app
- Gemini free tier: 15 requests/minute. Heavy usage will hit rate limits

---

## License

MIT License — do whatever you want with it.

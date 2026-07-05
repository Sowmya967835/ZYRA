# 🛡️ ZYRA Secure

**A passive, multi-modal, offline-first personal safety application for Android.**

ZYRA Secure protects users without requiring them to unlock their phone or have an internet connection. A persistent background service watches for three independent distress signals at once — a manual SOS button, spoken keywords, and phone-shake gestures — and instantly sends an emergency SMS with live GPS location to saved contacts, using native cellular SMS rather than mobile data.

> Final Year Project — B.E. / B.Tech

---

## ✨ Features

- **Manual SOS** — a single, unmistakable button for deliberate emergency triggering
- **Voice Keyword Detection** — continuously listens for "help", "emergency", "save me", "danger", and Hindi "bachao" using Android's `SpeechRecognizer`
- **Shake Gesture Detection** — accelerometer-based trigger on 3 qualifying shakes within 1 second
- **Offline SMS Alerts** — sends live GPS location + Maps link + timestamp to all saved contacts via native `SmsManager`, no internet required
- **Live Safety Maps** — real-time location display using OpenStreetMap (osmdroid)
- **Emergency Contact Management** — full CRUD, pre-seeded with Indian emergency numbers (Police 100, Ambulance 108, Women Helpline 1091, 112)
- **Event History Logging** — every trigger and alert is timestamped and logged
- **Dual-Role Architecture** — separate User and Admin experiences sharing the same backend
- **Admin Monitoring Dashboard** — view and resolve alerts, browse registered users, audit history
- **Boot Auto-Restart** — `BootReceiver` relaunches the protection service after every device reboot
- **SHA-256 Secured Credentials** — no plaintext passwords, ever

---

## 🏗️ Architecture

ZYRA Secure follows a four-layer architecture:

| Layer | Responsibility |
|---|---|
| **Presentation** | Activities & XML layouts — 15+ screens including Home, SOS, Voice, Shake, Maps, Settings, and Admin views |
| **Business Logic** | `ProtectionService` orchestrates detection & alerting; `DatabaseHelper` handles data access; `SessionManager` manages login state |
| **Data** | Local SQLite database (`zyra.db`) — `users`, `contacts`, `history`, `alerts` tables |
| **Platform Integration** | `LocationManager`, `SensorManager`, `SpeechRecognizer`, `SmsManager`, `osmdroid` |

**Core flow:** Distress detected → GPS retrieved → SMS composed → Alert dispatched to contacts → Event logged & visible to admin.

---

## 🛠️ Tech Stack

| Category | Technology |
|---|---|
| Language | Java |
| IDE | Android Studio |
| Min / Target SDK | API 24 – API 34 (Android 7.0 – 14) |
| Database | SQLite |
| Maps | osmdroid 6.1.20 |
| Location | Google Play Services Location 21.0.1 |
| UI | AndroidX AppCompat, Material Design Components, ConstraintLayout |

---

## 📱 Screens

| User Side | Admin Side |
|---|---|
| Splash → Role Select → Login/Sign Up | Admin Login |
| Home Dashboard | Admin Dashboard |
| SOS Activity | Alerts Monitoring |
| Voice Activation | User Management |
| Shake Detection | History Audit |
| Safety Maps | |
| Emergency Contacts | |
| History | |
| Settings | |

<img width="2844" height="1163" alt="image" src="https://github.com/user-attachments/assets/07e67137-928a-4ed1-bb9c-7cb58941c37b" />


---

## 🚀 Getting Started

### Prerequisites
- Android Studio (Hedgehog / Iguana or newer)
- JDK 11
- An Android device or emulator running API 24+

### Setup
```bash
git clone https://github.com/Sowmya967835/ZYRA.git
```
1. Open the project in Android Studio
2. Let Gradle sync complete
3. Run on an emulator or physical device (physical device recommended — GPS, microphone, and accelerometer features work best on real hardware)

### Permissions required
On first launch, grant: **Location**, **Microphone**, **SMS**, and **Physical Activity/Sensors** for full functionality.

---

## ✅ Testing

- 30/30 functional test cases passed
- 7 performance tests passed
- Compatibility verified across 5 devices
- User Acceptance Testing: **4.67 / 5.0** (10 users)
- Voice detection accuracy: 87% indoor, 73% outdoor

---

## 🔭 Future Enhancements

- On-device AI/ML (TensorFlow Lite) for vocal distress pattern detection beyond fixed keywords
- SMS-based OTP two-factor authentication
- Internet-based backup alert channel (push notifications / WhatsApp)
- iOS support and cloud-synced contacts/history
- Replace hardcoded admin credentials with a full account system

---

## ⚠️ Known Limitations

- Admin credentials are currently hardcoded (prototype stage)
- No SMS delivery retry/backup channel if the primary send fails
- Single-device, single-session model — no multi-device sync yet
- Voice detection relies on fixed keywords rather than an ML distress model

---

## 📄 License

This project was developed as part of a final year academic submission.

---

## 🙋 Author

**Sowmya**
Final Year Project — [BCA], [SRN ADARSH COLLEGE]

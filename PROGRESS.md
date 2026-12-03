# SOS — Student on Study: Progress & Rubric Tracker

> Handoff file for humans and AI assistants. Read this first before changing the project.
> Last updated: 2026-12-03

## What the app is

SOS is a peer-help marketplace for students: a student posts a **help request** (details, attachment, estimated time, deadline, budget, tags), helpers reply or chat, and the student pays from an in-app **balance**. Every screen in the Figma export is now built; the only open items are listed under "Still open".

## Design source (Figma) — revision 2

- **Current Figma file:** [SOS - Student on Study (Copy) (Copy)](https://www.figma.com/design/YHDN2lzF9cMehvRMlIm5YU/SOS---Student-on-Study--Copy---Copy-?node-id=0-1), file key `YHDN2lzF9cMehvRMlIm5YU` (readable through the Figma MCP server).
- New screens built from it (branch `feature/figma-v2-linkedin`):

| Figma frame | Code |
|---|---|
| Splash, onboarding | `ui/onboarding/*` (onboarding shows once, flag in `AppSettings`) |
| Sign Up / Login, Sign Up | `ui/auth/*` (Sign Up has no name field; the name is set in Complete Profile. Google/LinkedIn sign-in buttons show "not available yet": no OAuth configured) |
| Student/Teacher/Mentor, Connect LinkedIn, LinkedIn Verification, Complete Profile, Set Expertise, Select Interest, Notification Permission | `ui/setup/*`, shown once after Sign Up |
| Home page (Fahri) | `ui/dashboard/*` (Need Help Fast, Top Helpers, Top Request, all from Room) |
| History | `ui/recent/*` (the Recent tab: My Requests / My Answers) |
| Post Request/Create Request (Fahri) | `ui/request/RequestFormScreen.kt` (Subject, Title, Description, Response stepper → `requests.maxResponses`) |
| Profile page (Clift), Language, Display, Balance | `ui/profile/*` (theme Light/Dark/System + font size; transaction history in Room table `transactions`) |

- **LinkedIn:** users connect LinkedIn by pasting their public profile link (setup step "Connect LinkedIn", or Profile → LinkedIn row / "in" badge). The Figma's LinkedIn email + password form is deliberately not built: the app must never ask for another service's password, and a pasted link cannot be verified, so the UI says "Linked", not "Verified".
- Room is now version 7 (`MIGRATION_6_7`): users.role/experience/expertise/interests/photoPath, requests.maxResponses, table `transactions`. These are stored in Room only, not synced to Supabase.
- Language screen lists only English and Bahasa Indonesia (the Figma's other six languages are not translated).

## Design source (Figma) — revision 1

- **Figma file:** [SOS - Student on Study (Copy)](https://www.figma.com/design/l7TOames4VGmoCETYpcXab/SOS---Student-on-Study--Copy-?node-id=0-1&t=C9oYYLE8wrLuZpFf-1)
- File key: `l7TOames4VGmoCETYpcXab`, root node: `0:1`
- The Figma MCP server has **no access** to this file ("you don't have edit access"), so the design is taken from the exported PNG frames (`SOS - Student on Study (Copy).zip`, 9 frames, each named with its author: cathleen, Clift, Fahri). Frame → screen:

| Figma frame | Screen | Code |
|---|---|---|
| Chat helper landing request (cathleen) | Add Request Details (no title/tags when sent to a helper) | `ui/request/RequestFormScreen.kt` |
| Chat helper (cathleen) | Chat detail | `ui/chat/ChatDetailScreen.kt` |
| Chat page (cathleen) | Chat list | `ui/chat/ChatListScreen.kt` |
| Explore page (cathleen) | Explore → Request tab | `ui/explore/ExploreScreen.kt` |
| Explore page - helper (cathleen) | Explore → Helper tab | `ui/explore/ExploreScreen.kt`, `ui/helper/HelperComponents.kt` |
| Explore page - helper info (cathleen) | Helper profile | `ui/helper/HelperProfileScreen.kt` |
| Explore page - request info (cathleen) | Request detail (someone else's) | `ui/request/RequestDetailScreen.kt` |
| Request (Fahri) | Request detail (own, teal header) | `ui/request/RequestDetailScreen.kt` |
| Profile page (Clift) | Profile | `ui/profile/ProfileScreen.kt` |

- Bottom nav in Figma: Home, Explore, Chat, Profile, **4 tabs** (icons black, selected purple). The app has a fifth tab, **Recent**, which is not in Figma; it is our own addition (activity timeline). There is no Figma frame for Home; Home is the rubric dashboard.
- The Profile frame has a **History** row that the app does not have yet (it needs a transaction-history table).
- Design tokens are in [`ui/SosTheme.kt`](app/src/main/java/com/sos/studentonstudy/ui/SosTheme.kt): purple `#4F46E5`, background `#F4F4F4`, card `#F7F7F7` + shadow, teal chips `#D4E7E8`, field gray `#EEEDEB`, urgent red. The app uses **Inter** like the Figma (Regular/Medium/SemiBold/Bold in `res/font`, wired in `SosTheme.kt`; SIL OFL license in `third_party/inter/`). Text built on `BasicTextField` must set `fontFamily = Inter` itself.
- Deliberate deviations from the PNGs: the search bar at the top of the helper profile and request detail is left out (it would be a dead control), and the request detail shows the deadline ("Due …") because the form collects one.

## Grading rubric (UTS — "D. Minimal Project Apps", 45% of total)

Score per criterion is 1–4; criterion value = weight × score ÷ 4. Syllabus reference (Pertemuan 8): Jetpack Compose UI with at least 4 screens, MVVM, Room Database, multi-screen navigation. The other 20% ("Subtotal UI: Full Design") is judged against the Figma.

| Code | Criterion | Weight | "Sangat Baik (4)" requirement | Status | Where |
|---|---|---|---|---|---|
| D1 | Login | 8 | Validation (empty, format), clear error messages, session saved, logout works | ✅ Done | `ui/auth/*`, `data/SessionManager.kt` |
| D2 | Dashboard | 8 | Real summary data from Room, auto-updates via Flow/StateFlow | ✅ Done (Home tab) | `ui/dashboard/*` |
| D3 | Menu & navigation | 7 | Bottom bar to every screen; correct back stack; state survives rotation | ✅ Done | `ui/navigation/SosNavHost.kt` |
| D4 | Profile | 7 | Shows logged-in user data; editable and saved; logout button | ✅ Done | `ui/profile/*` |
| D5 | CRUD module with Room | 10 | Full create/read/update/delete; form validation; persists; delete confirmation | ✅ Done (Requests) | `ui/request/*`, `ui/explore/*`, `data/local/*` |
| D6 | Architecture & code quality | 5 | Consistent MVVM + Repository; UI never touches DAO; tidy Git commits | ✅ Done | whole project |

### How each criterion is met

- **D1 Login** — `LoginViewModel` errors: "Email is required", "Enter a valid email address", "Password is required", "at least 6 characters", plus "No account found…" / "Incorrect password" checked against Room (SHA-256 hash). `SessionManager` (SharedPreferences) keeps the user logged in across restarts. Register screen creates accounts. Logout (Profile → Logout → confirm) clears the session and back stack. Demo account: **demo@sos.com / password123** (Patrick Jane).
- **D2 Dashboard (Home)** — `DashboardViewModel` combines `currentUser` + `myRequests` Flows: balance, Requests / Urgent / This week counts, 3 most recent requests. Updates live after any create/edit/delete.
- **D3 Navigation** — Navigation Compose. Tabs: `home`, `explore`, `chat`, `recent`, `profile`; screens: `login`, `register`, `request_form?requestId=&helperId=`, `request_detail/{id}`, `helper_profile/{id}`, `chat/{helperId}`. Bottom bar uses `popUpTo(HOME){saveState}` + `restoreState`; Back from a tab → Home → exit. Auth screens are popped after login; logout pops everything. ViewModels + `rememberSaveable` keep state on rotation.
- **D4 Profile** — Figma layout; name, LinkedIn badge (opens the saved link), email, major + university, balance from Room. "Edit Profile" saves name, major, university and a validated LinkedIn link via `AuthRepository.updateProfile`. Withdraw / Buy Credits open an amount dialog that updates the balance in Room (simulated, no payment backend; withdrawing more than the balance is rejected in the DAO query too).
- **D5 CRUD (Requests)** — Create: "Post a Request" (Home) or + FAB (Explore) → Add Request Details form. Read: Explore feed (everyone's public requests) with search, tag filter, sort, reply counts; Home recent list; request detail. Update: own request → detail → pencil → same form in edit mode. Delete: trash icon on the edit screen → confirm dialog. Validation: title ≥5 chars, details ≥10 chars, deadline required, ≥1 tag, budget ≤ balance. Attachment picks a real file; images are copied to app storage and previewed.
- **D6 Architecture** — `data/local` (Room) → `data/repository` → `ui/<feature>/<Feature>ViewModel` (StateFlow) → Composables. Manual DI via `SosApplication`/`AppContainer`; all ViewModels built in `ui/SosViewModelFactory.kt`.

## Design decisions worth knowing

- **Explore is a community feed.** It lists every public request (seeded students plus yours), so tapping a card opens the **detail**, not the edit form. Own requests get the teal "Request" header and a pencil that opens the edit form.
- **"Chat Helper" sends a private request.** Helper profile → Chat Helper → Add Request Details (no title/tags, as in Figma) → Send stores a request with `helperId` set (kept out of the Explore feed, shown in Recent and Home) and posts it as the first chat bubble ("Request has been sent."). The title is the first ~60 characters of the details. Private requests have no edit action.
- **Replies** are written as the logged-in user; helper replies are seeded. The paperclip on the reply bar and chat bar stores the picked file's name only.
- **Seed data** (`data/SeedData.kt`, runs only on an empty database): demo user, 9 helpers (Chris, Faith, John, Mary, User 2, Abby, William, Coco, Billy), 7 community requests with replies, 5 chat conversations, recent helps. Seeded students have unusable passwords.

## Project structure

```
app/src/main/java/com/sos/studentonstudy/
├── SosApplication.kt          # Application + AppContainer (DB, session, repositories)
├── MainActivity.kt
├── data/
│   ├── SessionManager.kt, SeedData.kt
│   ├── local/                 # Entities.kt (users, requests, helpers, help_history, replies, chat_messages), Daos.kt, SosDatabase.kt (v4)
│   └── repository/            # Auth, Request, Helper, Reply, Chat repositories
└── ui/
    ├── SosTheme.kt (colours + Inter typography), Format.kt, UiComponents.kt, Attachments.kt, SosViewModelFactory.kt
    ├── navigation/SosNavHost.kt
    ├── auth/                  # Login, Register
    ├── dashboard/             # Home tab
    ├── explore/               # Explore tab (Request + Helper tabs)
    ├── helper/                # Helper card, helper profile
    ├── request/               # Form (create/edit/delete/send-to-helper), detail, RequestCard, RequestImage
    ├── chat/                  # Chat list + detail
    ├── recent/                # Recent tab
    └── profile/               # Profile (view + edit + balance dialogs)
```

## Tech stack

- Kotlin 2.2.10, AGP 8.13.2, Gradle 8.13, JDK toolchain 21, compileSdk/targetSdk 34, minSdk 24
- Compose BOM 2024.04.01 (Material 3), Navigation Compose 2.8.5, Lifecycle 2.8.7
- Room 2.7.2 via KSP 2.2.10-2.0.2 (Room 2.6.x fails under KSP2 with "unexpected jvm signature V" — don't downgrade)
- Room schema is exported to `app/schemas/` (baseline v4). Versions 1-3 (dev builds) still fall back to a wipe; from v4 on, every schema change needs a `Migration` in `data/local/Migrations.kt`.

## Build & run

```
gradlew.bat :app:assembleDebug        # APK: app/build/outputs/apk/debug/app-debug.apk
```
Android SDK path is in `local.properties`. Emulator AVD `Pixel_8` exists; if it hangs "offline" after loading a snapshot, cold boot with `emulator -avd Pixel_8 -no-snapshot`. If the emulator refuses to start with "Insufficient RAM", add `-memory 1536`.

On this machine Gradle fails with `Unable to establish loopback connection` when started from a sandboxed/agent shell; run it from a normal terminal (or Android Studio).

## Status log

- 2026-10-07 — Started as static Login/Main Menu/Dashboard UI. Added Room, MVVM, Navigation Compose, Profile, and a generic Tasks CRUD.
- 2026-10-07 — Switched to the Figma design (user's screenshots). Tasks → **Requests**; Home/Explore/Profile restyled; Add Request Details form built from Figma. Scope limited to the rubric on purpose ("build sampai tahap rubrik dulu").
- 2026-10-07 — Verified on emulator: login validation + wrong password, Home stats, Explore list, form validation, create (Tomorrow → Urgent badge), edit (deadline change), delete with confirm, profile edit + save, logout with confirm, Back after logout stays on Login, session kept after reinstall.
- 2026-10-07 — Committed in 7 commits and pushed to https://github.com/dero-10/SOS (main).
- 2026-10-22 — Built the rest of the Figma export in 8 commits: data layer + seed, 5-tab bar, Helper tab + profile, request detail + replies, chat list/detail + Chat Helper flow, Recent, Profile polish (LinkedIn, balance dialogs), request images. Checked on the emulator: all tabs, helper profile, Chat Helper → Send → chat bubble, own/other request detail, posting a reply, Buy Credits. Not yet exercised on the emulator: image attachment picking, Withdraw, edit/delete after the detail-screen change, LinkedIn edit field, rotation on the new screens. Not pushed.
- 2026-10-22 — Added the Inter font (v4.1 static TTFs from the official rsms/inter release) and applied it in the theme; confirmed on the emulator.
- 2026-11-26 — Online steps 3–4 tested against the live Supabase project (Singapore, free tier): login, request CRUD, image upload to Storage, and a request posted from a phone showing up on the emulator. Login first failed with `permission denied for table profiles`, because new Supabase projects no longer grant table privileges to `authenticated`; fixed with a GRANT block in `schema.sql` (only the privileges each table needs, never `grant all`).

## Week 12 additions

- **Dark mode** — Profile → Display. Surface colours in `SosTheme.kt` are now theme-aware (`SosBackground`, `SosText`, ... read a `CompositionLocal`); preference saved in `data/AppSettings.kt`.
- **Bahasa Indonesia** — Profile → Language. `ui/Strings.kt` holds the English→Indonesian dictionary; screens import its `Text` wrapper instead of Material's, so fixed UI strings translate automatically (user content and untranslated strings stay English).
- **Image cleanup** — `data/RequestImageFiles.kt` deletes a request's picture when the request is deleted or its picture replaced, and sweeps orphaned files at app start.
- **Migrations** — see Tech stack above.

## Online migration (Supabase)

Goal: online-only app. Approach: **remote first, Room as cache** — each repository talks to Supabase and writes the result into Room, so ViewModels and screens keep reading the same Room Flows. Without keys in `local.properties` the app stays offline (see README).

| Step | Status | Where |
|---|---|---|
| 1. SDK + config: supabase-kt 3.1.4 (Auth, Postgrest), Ktor OkHttp, INTERNET permission, keys → BuildConfig | ✅ | `app/build.gradle.kts`, `data/remote/Supabase.kt` |
| 2. Server schema: profiles (helpers are profiles with `is_helper`), requests, replies, messages, reviews, `helper_stats` view, `adjust_balance` RPC, RLS on every table, storage bucket `request-images`, realtime on messages, table GRANTs for `authenticated` | ✅ run on the live project | `supabase/schema.sql` |
| 3. Auth + Profile online: sign-in/sign-up via Supabase, profile cached in Room (`users.remoteId`, Room v5 + `MIGRATION_4_5`), profile edit and balance via server, session dropped when the Supabase session is gone | ✅ tested live 2026-11-26 | `data/repository/AuthRepository.kt` |
| 4. Requests CRUD online: create/edit/delete go to Supabase first, feed (newest 100) + own requests mirrored into Room (`requests.remoteId`) on login, app start and when Home/Explore open; authors cached as `users` rows; pictures uploaded to the `request-images` bucket and shown from their public URL (Coil); save/delete errors shown on the form | ✅ tested live 2026-11-26 | `RequestRepository`, `data/remote/RequestDtos.kt` |
| 5. Helpers from `profiles` + `helper_stats` instead of seed | ⬜ | `HelperRepository` |
| 6. Replies online | ⬜ | `ReplyRepository` |
| 7. Chat online + Realtime (`messages`, sender/receiver) | ⬜ | `ChatRepository` |
| 8. Push notifications (FCM), reviews UI, request status flow | ⬜ | |
| 9. Real payments (Midtrans/Xendit) instead of simulated balance | ⬜ | |

Notes:
- Supabase 3.2+ pulls Lifecycle 2.9 (needs compileSdk 35); 3.1.4 matches the current Lifecycle 2.8.7 / compileSdk 34.
- Supabase returns one "invalid credentials" error for unknown email and wrong password, so online login shows "Incorrect email or password".
- Room local ids (Long) stay; `remoteId` maps to the Supabase id (uuid for users, bigint for requests). Steps 5–7 add the same column to the other tables. Both columns are in `MIGRATION_4_5`.
- Online mode seeds only the helpers; seeded users/requests/chats are hidden from the feed (`remoteId IS NULL`).
- Still local while online: requests sent privately to a helper ("Chat Helper") and replies, because helpers and chat are not on the server yet (steps 5–7).
- No pull-to-refresh or realtime for requests yet; the feed refreshes when Home or Explore opens.

## Roles: Student / Mentor / Teacher

- "Who are you?" (setup) and Profile -> Role both call `AuthRepository.updateRole`. Mentor and Teacher are helper roles (`isHelperRole`): online this sets `profiles.is_helper = true`, so the account appears in Explore -> Helper on other devices and can be sent requests; Student sets it back to false. "Set your expertise" is also sent as `profiles.skills`.
- On login the server decides: `is_helper` true -> local role Mentor (unless it is already Teacher), false -> Student. Mentor vs Teacher is kept in Room only.
- A Mentor/Teacher receives chats from students. Those students are cached in `helpers` with `listed = false` (Room v8, `MIGRATION_7_8`) so the chat can show them without listing them as helpers. Helpers who switch back to Student are unlisted, not deleted, so their chats stay.
- Offline mode has only the seeded helpers, so switching role there changes nothing visible.

## Answer flow (Figma "request Helper" + "Answer flow" diagram)

Accept Help -> To Do -> Submit Answer -> Verify (pay) / Revise -> Rate. `requests.helper_id` means "the helper working on it" (set by a private "Chat Helper" request or by Accept Help); `requests.status` is open / in_progress / submitted / done.

| Step | Who | Where | Server |
|---|---|---|---|
| Accept Help, Chat with Helper | author | reply cards on own request (`ui/request/AnswerFlowSection.kt`) | `accept_help()` |
| To Do, Submit Answer | helper (Mentor/Teacher) | History -> To Do tab, request detail | `submit_answer()` |
| Verify & pay / Revise | author | request detail status card | `review_answer()` moves the budget author -> helper and writes `wallet_events` |
| Rate helper | author | request detail after Done | insert into `reviews` (feeds rating + Recent Helps) |
| Reputation | anyone | Profile (Questions Answered, Rating, Total Earnings, Success Rate) + Expertise chips | `my_reputation()` |

- Payment happens on Verify, not on Accept (no escrow). Verify fails with "balance too low" if the author spent the money in between.
- The server blocks shortcuts: request status/helper/answer columns are not client-writable, open requests are the only ones that can be edited or deleted, and reviews need status `done`.
- Online the Balance history comes from `wallet_events` (Room `transactions.remoteId`); offline it stays local.
- Offline demo: seeded helpers cannot act, so after Accept Help (and after Revise) the seeded helper's answer is filled in automatically; Verify takes the budget from the local balance and Rate updates the helper's local rating and Recent Helps.
- Room v9 (`MIGRATION_8_9`): requests.status/answer/answerLink/revisionNote/assignedToMe/rated, transactions.remoteId.
- **Run `supabase/schema.sql` again** in the SQL editor before using this build online: the app now reads `requests.status` and friends, and the request feed fails to load until those columns exist.
- Not tested yet against a live Supabase project with two accounts, nor on the emulator.

## Still open

- [ ] Emulator testing of: image picking, Withdraw, edit/delete request, LinkedIn field, rotation on new screens, and a visual pass over dark mode.
- [ ] Some dynamic strings (e.g. dates, helper-specific text) are not translated to Indonesian.
- [ ] UAS required: dependency injection with **Hilt** (today it is manual through `AppContainer` + `ui/SosViewModelFactory.kt`).
- [ ] UAS required: release on **Play Store Internal Testing** (Play Console account, keystore + release signing, `bundleRelease`, lecturer added as tester).
- [ ] Merge the `pertemuan-13` work into `main` (PR #1), since `main` is what the lecturer opens first.
- [ ] Explore/Home feed does not show network errors yet.
- [ ] Profile → History row from Figma.
- [ ] Known limits while online: helpers, replies, chat, reviews and request status are still local; chat is one-way (`fromMe` is always true); no "choose helper" flow, so `requests.helper_id` stays empty and reviews cannot be made; `adjust_balance` accepts a positive delta from the client (free top-up); no UI to become a helper; non-image attachments keep only the file name.

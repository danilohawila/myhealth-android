# Graph Report - android  (2026-12-13)

## Corpus Check
- 25 files · ~11,792 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 13 file(s) not represented in the graph (top: .xml 9, (none) 2, .pro 1)

## Summary
- 405 nodes · 712 edges · 31 communities (7 shown, 24 thin omitted)
- Extraction: 97% EXTRACTED · 3% INFERRED · 0% AMBIGUOUS · INFERRED: 24 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `9253a3b0`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- SettingsRepository.kt
- HealthConnectManager.kt
- with
- OpenCodeGoClient.kt
- ChatMessageEntity
- HealthContextPayload
- OpenCodeGoClientTest.kt
- Theme.kt
- WorkoutPhotoOcr.kt
- DashboardScreen
- MyHealthViewModel.kt
- MyHealthViewModel
- MyHealth Android

## God Nodes (most connected - your core abstractions)
1. `MyHealthViewModel` - 29 edges
2. `DashboardScreen()` - 16 edges
3. `ChatMessageEntity` - 15 edges
4. `HealthContextPayload` - 14 edges
5. `SettingsRepository` - 13 edges
6. `WorkoutNoteEntity` - 13 edges
7. `with` - 11 edges
8. `DailyHealthSnapshot` - 10 edges
9. `HealthConnectManager` - 9 edges
10. `AppDatabase` - 9 edges

## Surprising Connections (you probably didn't know these)
- `MyHealthViewModel` --calls--> `HealthConnectManager`  [INFERRED]
  app/src/main/java/com/myhealth/app/ui/MyHealthViewModel.kt → app/src/main/java/com/myhealth/app/data/health/HealthConnectManager.kt
- `MyHealthViewModel` --calls--> `OpenCodeGoClient`  [INFERRED]
  app/src/main/java/com/myhealth/app/ui/MyHealthViewModel.kt → app/src/main/java/com/myhealth/app/data/ai/OpenCodeGoClient.kt
- `DashboardScreen()` --references--> `ChatMessageEntity`  [EXTRACTED]
  app/src/main/java/com/myhealth/app/ui/DashboardScreen.kt → app/src/main/java/com/myhealth/app/data/local/ChatMessageEntity.kt
- `DashboardScreen()` --references--> `WorkoutNoteEntity`  [EXTRACTED]
  app/src/main/java/com/myhealth/app/ui/DashboardScreen.kt → app/src/main/java/com/myhealth/app/data/local/WorkoutNoteEntity.kt
- `SevenDayCapsuleChart()` --references--> `DailyHealthSnapshot`  [EXTRACTED]
  app/src/main/java/com/myhealth/app/ui/DashboardScreen.kt → app/src/main/java/com/myhealth/app/data/health/HealthSummaryModels.kt

## Import Cycles
- None detected.

## Communities (31 total, 24 thin omitted)

### Community 3 - "with"
Cohesion: 0.10
Nodes (21): steps, ANDROID_KEYSTORE_BASE64, KEY_ALIAS, KEY_PASSWORD, KEYSTORE_PASSWORD, env, if, name (+13 more)

### Community 5 - "OpenCodeGoClient.kt"
Cohesion: 0.12
Nodes (9): ChatCompletionRequest, ChatCompletionResponse, ChatMessage, Choice, ModelItem, ModelsResponse, OpenCodeGoClient, GitHubAssetDto (+1 more)

### Community 6 - "ChatMessageEntity"
Cohesion: 0.09
Nodes (7): AppDatabase, ChatDao, ChatMessageEntity, WorkoutNoteDao, WorkoutNoteEntity, ChatScreen(), cleanChatMarkdown()

### Community 7 - "HealthContextPayload"
Cohesion: 0.37
Nodes (9): BodySummary, BodyTrend, DailyHealthSnapshot, HealthContextPayload, SleepSummary, UserProfile, VitalsSummary, WorkoutSummary (+1 more)

### Community 17 - "DashboardScreen"
Cohesion: 0.13
Nodes (16): UserSettings, FloatingPillBottomBar(), PillNavItem(), BannerCard(), BodyMetricRow(), cleanMarkdown(), DashboardScreen(), formatMinutes() (+8 more)

### Community 21 - "MyHealthViewModel.kt"
Cohesion: 0.11
Nodes (8): GitHubUpdateClient, InstallResult, Launched, PermissionRequired, ReleaseInfo, UpdateAvailable, UpdateCheckResult, UpToDate

### Community 24 - "MyHealth Android"
Cohesion: 0.11
Nodes (16): runs-on, jobs, build, name, on, push, workflow_dispatch, permissions (+8 more)

## Knowledge Gaps
- **2 isolated node(s):** `Launched`, `PermissionRequired`
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 177 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **24 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `MyHealthViewModel` connect `MyHealthViewModel` to `SettingsRepository.kt`, `HealthConnectManager.kt`, `MainActivity.kt`, `OpenCodeGoClient.kt`, `ChatMessageEntity`, `WorkoutPhotoOcr.kt`, `DashboardScreen`, `MyHealthViewModel.kt`?**
  _High betweenness centrality (0.154) - this node is a cross-community bridge._
- **Are the 2 inferred relationships involving `MyHealthViewModel` (e.g. with `OpenCodeGoClient` and `HealthConnectManager`) actually correct?**
  _`MyHealthViewModel` has 2 INFERRED edges - model-reasoned connections that need verification._
- **What connects `Launched`, `PermissionRequired` to the rest of the system?**
  _2 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `ChatScreen.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.08695652173913043 - nodes in this community are weakly interconnected._
- **Why does `ChatMessageEntity` connect `ChatMessageEntity` to `ChatScreen.kt`, `DashboardScreen.kt`, `DashboardScreen`, `MyHealthViewModel.kt`, `MyHealthViewModel`?**
  _High betweenness centrality (0.097) - this node is a cross-community bridge._
- **Are the 2 inferred relationships involving `HealthContextPayload` (e.g. with `.`toPromptJson omits null fields and serializes core metrics`()` and `.`toPromptJson serializes sleep times, workout metrics, and bodyTrend`()`) actually correct?**
  _`HealthContextPayload` has 2 INFERRED edges - model-reasoned connections that need verification._
- **Should `SettingsRepository.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.11695906432748537 - nodes in this community are weakly interconnected._
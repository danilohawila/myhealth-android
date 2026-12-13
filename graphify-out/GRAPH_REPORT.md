# Graph Report - android  (2026-12-13)

## Corpus Check
- 25 files · ~11,826 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 14 file(s) not represented in the graph (top: .xml 10, (none) 2, .pro 1)

## Summary
- 411 nodes · 730 edges · 30 communities (7 shown, 23 thin omitted)
- Extraction: 97% EXTRACTED · 3% INFERRED · 0% AMBIGUOUS · INFERRED: 20 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `be08b347`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- ChatScreen.kt
- SettingsRepository.kt
- HealthConnectManager.kt
- with
- OpenCodeGoClient.kt
- ChatMessageEntity
- HealthContextPayload
- OpenCodeGoClientTest.kt
- Theme.kt
- WorkoutPhotoOcr.kt
- .onCreate
- MyHealthViewModel
- UserSettings

## God Nodes (most connected - your core abstractions)
1. `MyHealthViewModel` - 29 edges
2. `DashboardScreen()` - 17 edges
3. `ChatMessageEntity` - 15 edges
4. `HealthContextPayload` - 14 edges
5. `WorkoutNoteEntity` - 13 edges
6. `SettingsRepository` - 12 edges
7. `OpenCodeGoClient` - 11 edges
8. `with` - 11 edges
9. `HealthConnectManager` - 10 edges
10. `DailyHealthSnapshot` - 10 edges

## Surprising Connections (you probably didn't know these)
- `MyHealthViewModel` --calls--> `SettingsRepository`  [INFERRED]
  app/src/main/java/com/myhealth/app/ui/MyHealthViewModel.kt → app/src/main/java/com/myhealth/app/data/local/SettingsRepository.kt
- `MyHealthViewModel` --calls--> `GitHubUpdateClient`  [INFERRED]
  app/src/main/java/com/myhealth/app/ui/MyHealthViewModel.kt → app/src/main/java/com/myhealth/app/data/update/GitHubUpdateClient.kt
- `MainActivity` --references--> `MyHealthViewModel`  [EXTRACTED]
  app/src/main/java/com/myhealth/app/MainActivity.kt → app/src/main/java/com/myhealth/app/ui/MyHealthViewModel.kt
- `MyHealthViewModel` --calls--> `OpenCodeGoClient`  [EXTRACTED]
  app/src/main/java/com/myhealth/app/ui/MyHealthViewModel.kt → app/src/main/java/com/myhealth/app/data/ai/OpenCodeGoClient.kt
- `MyHealthViewModel` --calls--> `HealthConnectManager`  [EXTRACTED]
  app/src/main/java/com/myhealth/app/ui/MyHealthViewModel.kt → app/src/main/java/com/myhealth/app/data/health/HealthConnectManager.kt

## Import Cycles
- None detected.

## Communities (30 total, 23 thin omitted)

### Community 3 - "with"
Cohesion: 0.05
Nodes (37): runs-on, steps, ANDROID_KEYSTORE_BASE64, KEY_ALIAS, KEY_PASSWORD, KEYSTORE_PASSWORD, jobs, build (+29 more)

### Community 5 - "OpenCodeGoClient.kt"
Cohesion: 0.08
Nodes (16): ChatCompletionRequest, ChatCompletionResponse, ChatMessage, Choice, ModelItem, ModelsResponse, GitHubAssetDto, GitHubReleaseDto (+8 more)

### Community 6 - "ChatMessageEntity"
Cohesion: 0.07
Nodes (15): AppDatabase, ChatDao, ChatMessageEntity, WorkoutNoteDao, WorkoutNoteEntity, BannerCard(), BodyMetricRow(), cleanMarkdown() (+7 more)

### Community 7 - "HealthContextPayload"
Cohesion: 0.40
Nodes (9): BodySummary, BodyTrend, DailyHealthSnapshot, HealthContextPayload, SleepSummary, UserProfile, VitalsSummary, WorkoutSummary (+1 more)

### Community 8 - "OpenCodeGoClientTest.kt"
Cohesion: 0.15
Nodes (3): OpenCodeGoClient, OpenCodeGoClientTest, GitHubUpdateClientTest

### Community 17 - ".onCreate"
Cohesion: 0.20
Nodes (4): FloatingPillBottomBar(), MainActivity, PillNavItem(), MyHealthTheme()

### Community 23 - "UserSettings"
Cohesion: 0.40
Nodes (3): UserSettings, DashboardUiState, SettingsScreen()

## Knowledge Gaps
- **2 isolated node(s):** `Launched`, `PermissionRequired`
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 177 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **23 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `MyHealthViewModel` connect `MyHealthViewModel` to `SettingsRepository.kt`, `HealthConnectManager.kt`, `MainActivity.kt`, `OpenCodeGoClient.kt`, `ChatMessageEntity`, `OpenCodeGoClientTest.kt`, `.onCreate`, `MyHealthViewModel.kt`, `UserSettings`?**
  _High betweenness centrality (0.162) - this node is a cross-community bridge._
- **Are the 2 inferred relationships involving `MyHealthViewModel` (e.g. with `SettingsRepository` and `GitHubUpdateClient`) actually correct?**
  _`MyHealthViewModel` has 2 INFERRED edges - model-reasoned connections that need verification._
- **What connects `Launched`, `PermissionRequired` to the rest of the system?**
  _2 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `ChatScreen.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.08666666666666667 - nodes in this community are weakly interconnected._
- **Why does `ChatMessageEntity` connect `ChatMessageEntity` to `ChatScreen.kt`, `DashboardScreen.kt`, `MyHealthViewModel.kt`, `MyHealthViewModel`?**
  _High betweenness centrality (0.091) - this node is a cross-community bridge._
- **Are the 2 inferred relationships involving `HealthContextPayload` (e.g. with `.`toPromptJson omits null fields and serializes core metrics`()` and `.`toPromptJson serializes sleep times, workout metrics, and bodyTrend`()`) actually correct?**
  _`HealthContextPayload` has 2 INFERRED edges - model-reasoned connections that need verification._
- **Should `HealthConnectManager.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.05365853658536585 - nodes in this community are weakly interconnected._
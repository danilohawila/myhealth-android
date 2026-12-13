# Graph Report - android  (2026-12-13)

## Corpus Check
- 25 files · ~12,480 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 14 file(s) not represented in the graph (top: .xml 10, (none) 2, .pro 1)

## Summary
- 416 nodes · 774 edges · 28 communities (7 shown, 21 thin omitted)
- Extraction: 97% EXTRACTED · 3% INFERRED · 0% AMBIGUOUS · INFERRED: 21 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `06c791f5`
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
- .onCreate
- DashboardScreen
- MyHealthViewModel
- MyHealthViewModel.kt

## God Nodes (most connected - your core abstractions)
1. `MyHealthViewModel` - 29 edges
2. `ChatMessageEntity` - 17 edges
3. `DashboardScreen()` - 16 edges
4. `WorkoutNoteEntity` - 15 edges
5. `HealthContextPayload` - 14 edges
6. `SettingsRepository` - 12 edges
7. `UserSettings` - 11 edges
8. `OpenCodeGoClient` - 11 edges
9. `with` - 11 edges
10. `ChatScreen()` - 10 edges

## Surprising Connections (you probably didn't know these)
- `MyHealthViewModel` --calls--> `SettingsRepository`  [INFERRED]
  app/src/main/java/com/myhealth/app/ui/MyHealthViewModel.kt → app/src/main/java/com/myhealth/app/data/local/SettingsRepository.kt
- `MyHealthViewModel` --calls--> `GitHubUpdateClient`  [INFERRED]
  app/src/main/java/com/myhealth/app/ui/MyHealthViewModel.kt → app/src/main/java/com/myhealth/app/data/update/GitHubUpdateClient.kt
- `DashboardScreen()` --references--> `UserSettings`  [EXTRACTED]
  app/src/main/java/com/myhealth/app/ui/DashboardScreen.kt → app/src/main/java/com/myhealth/app/data/local/SettingsRepository.kt
- `MainActivity` --references--> `MyHealthViewModel`  [EXTRACTED]
  app/src/main/java/com/myhealth/app/MainActivity.kt → app/src/main/java/com/myhealth/app/ui/MyHealthViewModel.kt
- `DashboardScreen()` --references--> `DashboardUiState`  [EXTRACTED]
  app/src/main/java/com/myhealth/app/ui/DashboardScreen.kt → app/src/main/java/com/myhealth/app/ui/MyHealthViewModel.kt

## Import Cycles
- None detected.

## Communities (28 total, 21 thin omitted)

### Community 3 - "with"
Cohesion: 0.05
Nodes (37): runs-on, steps, ANDROID_KEYSTORE_BASE64, KEY_ALIAS, KEY_PASSWORD, KEYSTORE_PASSWORD, jobs, build (+29 more)

### Community 5 - "OpenCodeGoClient.kt"
Cohesion: 0.08
Nodes (17): ChatCompletionRequest, ChatCompletionResponse, ChatMessage, Choice, ModelItem, ModelsResponse, OpenCodeGoClient, GitHubAssetDto (+9 more)

### Community 6 - "ChatMessageEntity"
Cohesion: 0.11
Nodes (3): AppDatabase, ChatDao, WorkoutNoteDao

### Community 7 - "HealthContextPayload"
Cohesion: 0.37
Nodes (9): BodySummary, BodyTrend, DailyHealthSnapshot, HealthContextPayload, SleepSummary, UserProfile, VitalsSummary, WorkoutSummary (+1 more)

### Community 14 - ".onCreate"
Cohesion: 0.16
Nodes (5): FloatingPillBottomBar(), MainActivity, PillNavItem(), HealthColors, MyHealthTheme()

### Community 16 - "DashboardScreen"
Cohesion: 0.27
Nodes (10): BannerCard(), BodyMetricRow(), cleanMarkdown(), DashboardScreen(), formatMinutes(), formatNumber(), HealthCard(), SevenDayCapsuleChart() (+2 more)

### Community 17 - "MyHealthViewModel"
Cohesion: 0.10
Nodes (10): ChatMessageEntity, UserSettings, WorkoutNoteEntity, ChatScreen(), cleanChatMarkdown(), CoachBriefingTab(), CoachChatTab(), DashboardUiState (+2 more)

## Knowledge Gaps
- **2 isolated node(s):** `Launched`, `PermissionRequired`
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 170 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **21 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `MyHealthViewModel` connect `MyHealthViewModel` to `SettingsRepository.kt`, `HealthConnectManager.kt`, `MainActivity.kt`, `OpenCodeGoClient.kt`, `ChatMessageEntity`, `.onCreate`, `MyHealthViewModel.kt`?**
  _High betweenness centrality (0.153) - this node is a cross-community bridge._
- **Are the 2 inferred relationships involving `MyHealthViewModel` (e.g. with `SettingsRepository` and `GitHubUpdateClient`) actually correct?**
  _`MyHealthViewModel` has 2 INFERRED edges - model-reasoned connections that need verification._
- **What connects `Launched`, `PermissionRequired` to the rest of the system?**
  _2 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `ChatScreen.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.09090909090909091 - nodes in this community are weakly interconnected._
- **Why does `ChatMessageEntity` connect `MyHealthViewModel` to `ChatScreen.kt`, `ChatMessageEntity`, `DashboardScreen.kt`, `DashboardScreen`, `MyHealthViewModel.kt`?**
  _High betweenness centrality (0.077) - this node is a cross-community bridge._
- **Are the 2 inferred relationships involving `HealthContextPayload` (e.g. with `.`toPromptJson omits null fields and serializes core metrics`()` and `.`toPromptJson serializes sleep times, workout metrics, and bodyTrend`()`) actually correct?**
  _`HealthContextPayload` has 2 INFERRED edges - model-reasoned connections that need verification._
- **Should `SettingsRepository.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.12418300653594772 - nodes in this community are weakly interconnected._
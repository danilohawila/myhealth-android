# Graph Report - android  (2026-12-12)

## Corpus Check
- 19 files · ~9,212 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 11 file(s) not represented in the graph (top: .xml 8, (none) 1, .pro 1)

## Summary
- 330 nodes · 562 edges · 27 communities (7 shown, 20 thin omitted)
- Extraction: 96% EXTRACTED · 4% INFERRED · 0% AMBIGUOUS · INFERRED: 20 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `b12f98cd`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- MyHealthViewModel.kt
- HealthConnectManager.kt
- with
- OpenCodeGoClient.kt
- ChatMessageEntity
- HealthContextPayload
- OpenCodeGoClientTest.kt
- .onCreate
- DashboardScreen

## God Nodes (most connected - your core abstractions)
1. `MyHealthViewModel` - 21 edges
2. `ChatMessageEntity` - 15 edges
3. `DashboardScreen()` - 15 edges
4. `HealthContextPayload` - 14 edges
5. `SettingsRepository` - 11 edges
6. `with` - 11 edges
7. `HealthConnectManager` - 10 edges
8. `DailyHealthSnapshot` - 10 edges
9. `ChatMessage` - 9 edges
10. `OpenCodeGoClient` - 9 edges

## Surprising Connections (you probably didn't know these)
- `MainActivity` --references--> `MyHealthViewModel`  [EXTRACTED]
  app/src/main/java/com/myhealth/app/MainActivity.kt → app/src/main/java/com/myhealth/app/ui/MyHealthViewModel.kt
- `DashboardScreen()` --references--> `UserSettings`  [EXTRACTED]
  app/src/main/java/com/myhealth/app/ui/DashboardScreen.kt → app/src/main/java/com/myhealth/app/data/local/SettingsRepository.kt
- `DashboardScreen()` --references--> `DashboardUiState`  [EXTRACTED]
  app/src/main/java/com/myhealth/app/ui/DashboardScreen.kt → app/src/main/java/com/myhealth/app/ui/MyHealthViewModel.kt
- `DashboardUiState` --references--> `HealthContextPayload`  [EXTRACTED]
  app/src/main/java/com/myhealth/app/ui/MyHealthViewModel.kt → app/src/main/java/com/myhealth/app/data/health/HealthSummaryModels.kt
- `MyHealthViewModel` --calls--> `OpenCodeGoClient`  [EXTRACTED]
  app/src/main/java/com/myhealth/app/ui/MyHealthViewModel.kt → app/src/main/java/com/myhealth/app/data/ai/OpenCodeGoClient.kt

## Import Cycles
- None detected.

## Communities (27 total, 20 thin omitted)

### Community 1 - "MyHealthViewModel.kt"
Cohesion: 0.07
Nodes (5): SettingsRepository, UserSettings, DashboardUiState, MyHealthViewModel, SettingsScreen()

### Community 3 - "with"
Cohesion: 0.07
Nodes (27): runs-on, steps, jobs, build, name, on, push, workflow_dispatch (+19 more)

### Community 5 - "OpenCodeGoClient.kt"
Cohesion: 0.12
Nodes (7): ChatCompletionRequest, ChatCompletionResponse, ChatMessage, Choice, ModelItem, ModelsResponse, OpenCodeGoClient

### Community 6 - "ChatMessageEntity"
Cohesion: 0.15
Nodes (3): AppDatabase, ChatDao, ChatMessageEntity

### Community 7 - "HealthContextPayload"
Cohesion: 0.44
Nodes (8): BodySummary, BodyTrend, DailyHealthSnapshot, HealthContextPayload, SleepSummary, UserProfile, VitalsSummary, WorkoutSummary

### Community 14 - ".onCreate"
Cohesion: 0.15
Nodes (5): MainActivity, ChatScreen(), cleanChatMarkdown(), HealthColors, MyHealthTheme()

### Community 17 - "DashboardScreen"
Cohesion: 0.25
Nodes (12): FloatingPillBottomBar(), PillNavItem(), BannerCard(), BodyMetricRow(), cleanMarkdown(), DashboardScreen(), formatMinutes(), formatNumber() (+4 more)

## Knowledge Gaps
- **20 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `MyHealthViewModel` connect `MyHealthViewModel.kt` to `HealthConnectManager.kt`, `MainActivity.kt`, `OpenCodeGoClient.kt`, `ChatMessageEntity`, `.onCreate`?**
  _High betweenness centrality (0.201) - this node is a cross-community bridge._
- **Are the 2 inferred relationships involving `HealthContextPayload` (e.g. with `.`toPromptJson omits null fields and serializes core metrics`()` and `.`toPromptJson serializes sleep times, workout metrics, and bodyTrend`()`) actually correct?**
  _`HealthContextPayload` has 2 INFERRED edges - model-reasoned connections that need verification._
- **Should `ChatScreen.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.08695652173913043 - nodes in this community are weakly interconnected._
- **Why does `HealthConnectManager` connect `HealthConnectManager.kt` to `MyHealthViewModel.kt`, `HealthContextPayload`?**
  _High betweenness centrality (0.182) - this node is a cross-community bridge._
- **Should `MyHealthViewModel.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.06538461538461539 - nodes in this community are weakly interconnected._
- **Why does `ChatMessageEntity` connect `ChatMessageEntity` to `ChatScreen.kt`, `MyHealthViewModel.kt`, `OpenCodeGoClient.kt`, `DashboardScreen.kt`, `.onCreate`, `DashboardScreen`?**
  _High betweenness centrality (0.137) - this node is a cross-community bridge._
- **Should `HealthConnectManager.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.05226480836236934 - nodes in this community are weakly interconnected._
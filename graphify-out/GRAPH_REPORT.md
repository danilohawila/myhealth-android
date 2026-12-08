# Graph Report - android  (2026-12-08)

## Corpus Check
- 19 files · ~5,005 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 11 file(s) not represented in the graph (top: .xml 8, (none) 1, .pro 1)

## Summary
- 264 nodes · 421 edges · 17 communities (6 shown, 11 thin omitted)
- Extraction: 97% EXTRACTED · 3% INFERRED · 0% AMBIGUOUS · INFERRED: 11 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `42350c39`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- ChatScreen.kt
- MyHealthViewModel.kt
- with
- MainActivity.kt
- OpenCodeGoClient.kt
- ChatMessageEntity
- HealthContextPayload
- OpenCodeGoClientTest.kt
- Theme.kt

## God Nodes (most connected - your core abstractions)
1. `MyHealthViewModel` - 19 edges
2. `ChatMessageEntity` - 15 edges
3. `HealthContextPayload` - 12 edges
4. `with` - 11 edges
5. `DashboardScreen()` - 10 edges
6. `ChatMessage` - 9 edges
7. `OpenCodeGoClient` - 9 edges
8. `SettingsRepository` - 9 edges
9. `HealthConnectManager` - 9 edges
10. `UserSettings` - 8 edges

## Surprising Connections (you probably didn't know these)
- `MyHealthViewModel` --calls--> `HealthConnectManager`  [INFERRED]
  app/src/main/java/com/myhealth/app/ui/MyHealthViewModel.kt → app/src/main/java/com/myhealth/app/data/health/HealthConnectManager.kt
- `MyHealthViewModel` --calls--> `OpenCodeGoClient`  [EXTRACTED]
  app/src/main/java/com/myhealth/app/ui/MyHealthViewModel.kt → app/src/main/java/com/myhealth/app/data/ai/OpenCodeGoClient.kt
- `OpenCodeGoClientTest` --references--> `OpenCodeGoClient`  [EXTRACTED]
  app/src/test/java/com/myhealth/app/data/ai/OpenCodeGoClientTest.kt → app/src/main/java/com/myhealth/app/data/ai/OpenCodeGoClient.kt
- `DashboardScreen()` --references--> `DashboardUiState`  [EXTRACTED]
  app/src/main/java/com/myhealth/app/ui/DashboardScreen.kt → app/src/main/java/com/myhealth/app/ui/MyHealthViewModel.kt
- `SettingsScreen()` --references--> `DashboardUiState`  [EXTRACTED]
  app/src/main/java/com/myhealth/app/ui/SettingsScreen.kt → app/src/main/java/com/myhealth/app/ui/MyHealthViewModel.kt

## Import Cycles
- None detected.

## Communities (17 total, 11 thin omitted)

### Community 0 - "ChatScreen.kt"
Cohesion: 0.07
Nodes (4): BannerCard(), DashboardScreen(), formatMinutes(), MetricCard()

### Community 1 - "MyHealthViewModel.kt"
Cohesion: 0.07
Nodes (4): SettingsRepository, UserSettings, MyHealthViewModel, SettingsScreen()

### Community 3 - "with"
Cohesion: 0.07
Nodes (27): runs-on, steps, jobs, build, name, on, push, workflow_dispatch (+19 more)

### Community 5 - "OpenCodeGoClient.kt"
Cohesion: 0.14
Nodes (7): ChatCompletionRequest, ChatCompletionResponse, ChatMessage, Choice, ModelItem, ModelsResponse, OpenCodeGoClient

### Community 6 - "ChatMessageEntity"
Cohesion: 0.15
Nodes (3): AppDatabase, ChatDao, ChatMessageEntity

### Community 7 - "HealthContextPayload"
Cohesion: 0.14
Nodes (9): HealthConnectManager, BodySummary, DailyHealthSnapshot, HealthContextPayload, SleepSummary, VitalsSummary, WorkoutSummary, DashboardUiState (+1 more)

## Knowledge Gaps
- **11 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `MyHealthViewModel` connect `MyHealthViewModel.kt` to `MainActivity.kt`, `OpenCodeGoClient.kt`, `ChatMessageEntity`, `HealthContextPayload`?**
  _High betweenness centrality (0.198) - this node is a cross-community bridge._
- **Are the 2 inferred relationships involving `MyHealthViewModel` (e.g. with `HealthConnectManager` and `SettingsRepository`) actually correct?**
  _`MyHealthViewModel` has 2 INFERRED edges - model-reasoned connections that need verification._
- **Should `ChatScreen.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.07312925170068027 - nodes in this community are weakly interconnected._
- **Why does `ChatMessageEntity` connect `ChatMessageEntity` to `ChatScreen.kt`, `MyHealthViewModel.kt`, `MainActivity.kt`, `OpenCodeGoClient.kt`?**
  _High betweenness centrality (0.187) - this node is a cross-community bridge._
- **Should `MyHealthViewModel.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.07226890756302522 - nodes in this community are weakly interconnected._
- **Why does `OpenCodeGoClient` connect `OpenCodeGoClient.kt` to `OpenCodeGoClientTest.kt`, `MyHealthViewModel.kt`, `HealthContextPayload`?**
  _High betweenness centrality (0.136) - this node is a cross-community bridge._
- **Should `HealthConnectManager.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.09523809523809523 - nodes in this community are weakly interconnected._
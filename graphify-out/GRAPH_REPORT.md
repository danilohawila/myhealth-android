# Graph Report - android  (2026-12-08)

## Corpus Check
- 19 files · ~4,656 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 6 file(s) not represented in the graph (top: .xml 3, (none) 1, .pro 1)

## Summary
- 254 nodes · 411 edges · 13 communities (6 shown, 7 thin omitted)
- Extraction: 98% EXTRACTED · 2% INFERRED · 0% AMBIGUOUS · INFERRED: 9 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `f30aab63`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- ChatScreen.kt
- MyHealthViewModel.kt
- HealthConnectManager.kt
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
4. `with` - 10 edges
5. `SettingsRepository` - 10 edges
6. `DashboardScreen()` - 10 edges
7. `ChatMessage` - 9 edges
8. `OpenCodeGoClient` - 9 edges
9. `HealthConnectManager` - 9 edges
10. `AppDatabase` - 8 edges

## Surprising Connections (you probably didn't know these)
- `MainActivity` --references--> `MyHealthViewModel`  [EXTRACTED]
  app/src/main/java/com/myhealth/app/MainActivity.kt → app/src/main/java/com/myhealth/app/ui/MyHealthViewModel.kt
- `MyHealthViewModel` --calls--> `OpenCodeGoClient`  [EXTRACTED]
  app/src/main/java/com/myhealth/app/ui/MyHealthViewModel.kt → app/src/main/java/com/myhealth/app/data/ai/OpenCodeGoClient.kt
- `OpenCodeGoClientTest` --references--> `OpenCodeGoClient`  [EXTRACTED]
  app/src/test/java/com/myhealth/app/data/ai/OpenCodeGoClientTest.kt → app/src/main/java/com/myhealth/app/data/ai/OpenCodeGoClient.kt
- `MyHealthViewModel` --calls--> `HealthConnectManager`  [EXTRACTED]
  app/src/main/java/com/myhealth/app/ui/MyHealthViewModel.kt → app/src/main/java/com/myhealth/app/data/health/HealthConnectManager.kt
- `DashboardUiState` --references--> `HealthContextPayload`  [EXTRACTED]
  app/src/main/java/com/myhealth/app/ui/MyHealthViewModel.kt → app/src/main/java/com/myhealth/app/data/health/HealthSummaryModels.kt

## Import Cycles
- None detected.

## Communities (13 total, 7 thin omitted)

### Community 0 - "ChatScreen.kt"
Cohesion: 0.07
Nodes (4): BannerCard(), DashboardScreen(), formatMinutes(), MetricCard()

### Community 1 - "MyHealthViewModel.kt"
Cohesion: 0.07
Nodes (5): SettingsRepository, UserSettings, DashboardUiState, MyHealthViewModel, SettingsScreen()

### Community 3 - "with"
Cohesion: 0.08
Nodes (25): runs-on, steps, jobs, build, name, on, push, workflow_dispatch (+17 more)

### Community 5 - "OpenCodeGoClient.kt"
Cohesion: 0.13
Nodes (7): ChatCompletionRequest, ChatCompletionResponse, ChatMessage, Choice, ModelItem, ModelsResponse, OpenCodeGoClient

### Community 6 - "ChatMessageEntity"
Cohesion: 0.15
Nodes (3): AppDatabase, ChatDao, ChatMessageEntity

### Community 7 - "HealthContextPayload"
Cohesion: 0.28
Nodes (7): BodySummary, DailyHealthSnapshot, HealthContextPayload, SleepSummary, VitalsSummary, WorkoutSummary, HealthSummaryModelsTest

## Knowledge Gaps
- **7 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `MyHealthViewModel` connect `MyHealthViewModel.kt` to `HealthConnectManager.kt`, `MainActivity.kt`, `OpenCodeGoClient.kt`, `ChatMessageEntity`?**
  _High betweenness centrality (0.227) - this node is a cross-community bridge._
- **Should `ChatScreen.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.07183673469387755 - nodes in this community are weakly interconnected._
- **Why does `ChatMessageEntity` connect `ChatMessageEntity` to `ChatScreen.kt`, `MyHealthViewModel.kt`, `MainActivity.kt`, `OpenCodeGoClient.kt`?**
  _High betweenness centrality (0.184) - this node is a cross-community bridge._
- **Should `MyHealthViewModel.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.07301587301587302 - nodes in this community are weakly interconnected._
- **Why does `HealthConnectManager` connect `HealthConnectManager.kt` to `MyHealthViewModel.kt`, `HealthContextPayload`?**
  _High betweenness centrality (0.164) - this node is a cross-community bridge._
- **Should `HealthConnectManager.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.08615384615384615 - nodes in this community are weakly interconnected._
- **Should `with` be split into smaller, more focused modules?**
  _Cohesion score 0.07692307692307693 - nodes in this community are weakly interconnected._
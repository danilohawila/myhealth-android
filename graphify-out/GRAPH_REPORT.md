# Graph Report - android  (2026-12-08)

## Corpus Check
- 19 files · ~6,366 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 11 file(s) not represented in the graph (top: .xml 8, (none) 1, .pro 1)

## Summary
- 298 nodes · 494 edges · 17 communities (7 shown, 10 thin omitted)
- Extraction: 97% EXTRACTED · 3% INFERRED · 0% AMBIGUOUS · INFERRED: 13 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `da0b2f87`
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
- DashboardScreen.kt

## God Nodes (most connected - your core abstractions)
1. `MyHealthViewModel` - 19 edges
2. `DashboardScreen()` - 16 edges
3. `ChatMessageEntity` - 15 edges
4. `HealthContextPayload` - 12 edges
5. `with` - 11 edges
6. `SettingsRepository` - 9 edges
7. `ChatMessage` - 9 edges
8. `OpenCodeGoClient` - 9 edges
9. `HealthConnectManager` - 9 edges
10. `DailyHealthSnapshot` - 9 edges

## Surprising Connections (you probably didn't know these)
- `MyHealthViewModel` --calls--> `HealthConnectManager`  [INFERRED]
  app/src/main/java/com/myhealth/app/ui/MyHealthViewModel.kt → app/src/main/java/com/myhealth/app/data/health/HealthConnectManager.kt
- `MainActivity` --references--> `MyHealthViewModel`  [EXTRACTED]
  app/src/main/java/com/myhealth/app/MainActivity.kt → app/src/main/java/com/myhealth/app/ui/MyHealthViewModel.kt
- `DashboardScreen()` --references--> `ChatMessageEntity`  [EXTRACTED]
  app/src/main/java/com/myhealth/app/ui/DashboardScreen.kt → app/src/main/java/com/myhealth/app/data/local/ChatMessageEntity.kt
- `DashboardScreen()` --references--> `UserSettings`  [EXTRACTED]
  app/src/main/java/com/myhealth/app/ui/DashboardScreen.kt → app/src/main/java/com/myhealth/app/data/local/SettingsRepository.kt
- `DashboardScreen()` --references--> `DashboardUiState`  [EXTRACTED]
  app/src/main/java/com/myhealth/app/ui/DashboardScreen.kt → app/src/main/java/com/myhealth/app/ui/MyHealthViewModel.kt

## Import Cycles
- None detected.

## Communities (17 total, 10 thin omitted)

### Community 1 - "MyHealthViewModel.kt"
Cohesion: 0.07
Nodes (5): SettingsRepository, UserSettings, DashboardUiState, MyHealthViewModel, SettingsScreen()

### Community 3 - "with"
Cohesion: 0.07
Nodes (27): runs-on, steps, jobs, build, name, on, push, workflow_dispatch (+19 more)

### Community 4 - "MainActivity.kt"
Cohesion: 0.07
Nodes (5): FloatingPillBottomBar(), MainActivity, PillNavItem(), HealthColors, MyHealthTheme()

### Community 5 - "OpenCodeGoClient.kt"
Cohesion: 0.12
Nodes (7): ChatCompletionRequest, ChatCompletionResponse, ChatMessage, Choice, ModelItem, ModelsResponse, OpenCodeGoClient

### Community 6 - "ChatMessageEntity"
Cohesion: 0.15
Nodes (3): AppDatabase, ChatDao, ChatMessageEntity

### Community 7 - "HealthContextPayload"
Cohesion: 0.51
Nodes (6): BodySummary, DailyHealthSnapshot, HealthContextPayload, SleepSummary, VitalsSummary, WorkoutSummary

### Community 9 - "DashboardScreen.kt"
Cohesion: 0.09
Nodes (10): BannerCard(), BodyMetricRow(), cleanMarkdown(), DashboardScreen(), formatMinutes(), formatNumber(), HealthCard(), SevenDayCapsuleChart() (+2 more)

## Knowledge Gaps
- **10 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `MyHealthViewModel` connect `MyHealthViewModel.kt` to `HealthConnectManager.kt`, `MainActivity.kt`, `OpenCodeGoClient.kt`, `ChatMessageEntity`?**
  _High betweenness centrality (0.174) - this node is a cross-community bridge._
- **Are the 2 inferred relationships involving `MyHealthViewModel` (e.g. with `HealthConnectManager` and `SettingsRepository`) actually correct?**
  _`MyHealthViewModel` has 2 INFERRED edges - model-reasoned connections that need verification._
- **Should `ChatScreen.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.0595959595959596 - nodes in this community are weakly interconnected._
- **Why does `ChatMessageEntity` connect `ChatMessageEntity` to `ChatScreen.kt`, `DashboardScreen.kt`, `OpenCodeGoClient.kt`, `MyHealthViewModel.kt`?**
  _High betweenness centrality (0.165) - this node is a cross-community bridge._
- **Should `MyHealthViewModel.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.07301587301587302 - nodes in this community are weakly interconnected._
- **Why does `OpenCodeGoClient` connect `OpenCodeGoClient.kt` to `OpenCodeGoClientTest.kt`, `MyHealthViewModel.kt`?**
  _High betweenness centrality (0.114) - this node is a cross-community bridge._
- **Should `HealthConnectManager.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.07586206896551724 - nodes in this community are weakly interconnected._
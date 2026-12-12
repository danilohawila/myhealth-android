# Graph Report - android  (2026-12-12)

## Corpus Check
- 19 files · ~9,212 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 11 file(s) not represented in the graph (top: .xml 8, (none) 1, .pro 1)

## Summary
- 330 nodes · 562 edges · 24 communities (7 shown, 17 thin omitted)
- Extraction: 97% EXTRACTED · 3% INFERRED · 0% AMBIGUOUS · INFERRED: 17 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `5b8e65df`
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
2. `DashboardScreen()` - 16 edges
3. `ChatMessageEntity` - 15 edges
4. `HealthContextPayload` - 14 edges
5. `SettingsRepository` - 11 edges
6. `with` - 11 edges
7. `HealthConnectManager` - 10 edges
8. `DailyHealthSnapshot` - 10 edges
9. `ChatMessage` - 9 edges
10. `OpenCodeGoClient` - 9 edges

## Surprising Connections (you probably didn't know these)
- `DashboardScreen()` --references--> `ChatMessageEntity`  [EXTRACTED]
  app/src/main/java/com/myhealth/app/ui/DashboardScreen.kt → app/src/main/java/com/myhealth/app/data/local/ChatMessageEntity.kt
- `DashboardScreen()` --references--> `UserSettings`  [EXTRACTED]
  app/src/main/java/com/myhealth/app/ui/DashboardScreen.kt → app/src/main/java/com/myhealth/app/data/local/SettingsRepository.kt
- `DashboardScreen()` --references--> `DashboardUiState`  [EXTRACTED]
  app/src/main/java/com/myhealth/app/ui/DashboardScreen.kt → app/src/main/java/com/myhealth/app/ui/MyHealthViewModel.kt
- `SevenDayCapsuleChart()` --references--> `DailyHealthSnapshot`  [EXTRACTED]
  app/src/main/java/com/myhealth/app/ui/DashboardScreen.kt → app/src/main/java/com/myhealth/app/data/health/HealthSummaryModels.kt
- `DashboardUiState` --references--> `HealthContextPayload`  [EXTRACTED]
  app/src/main/java/com/myhealth/app/ui/MyHealthViewModel.kt → app/src/main/java/com/myhealth/app/data/health/HealthSummaryModels.kt

## Import Cycles
- None detected.

## Communities (24 total, 17 thin omitted)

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
Cohesion: 0.37
Nodes (9): BodySummary, BodyTrend, DailyHealthSnapshot, HealthContextPayload, SleepSummary, UserProfile, VitalsSummary, WorkoutSummary (+1 more)

### Community 14 - ".onCreate"
Cohesion: 0.12
Nodes (7): FloatingPillBottomBar(), MainActivity, PillNavItem(), ChatScreen(), cleanChatMarkdown(), HealthColors, MyHealthTheme()

### Community 17 - "DashboardScreen"
Cohesion: 0.27
Nodes (10): BannerCard(), BodyMetricRow(), cleanMarkdown(), DashboardScreen(), formatMinutes(), formatNumber(), HealthCard(), SevenDayCapsuleChart() (+2 more)

## Knowledge Gaps
- **17 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `MyHealthViewModel` connect `MyHealthViewModel.kt` to `HealthConnectManager.kt`, `MainActivity.kt`, `OpenCodeGoClient.kt`, `ChatMessageEntity`, `.onCreate`?**
  _High betweenness centrality (0.198) - this node is a cross-community bridge._
- **Are the 2 inferred relationships involving `HealthContextPayload` (e.g. with `.`toPromptJson omits null fields and serializes core metrics`()` and `.`toPromptJson serializes sleep times, workout metrics, and bodyTrend`()`) actually correct?**
  _`HealthContextPayload` has 2 INFERRED edges - model-reasoned connections that need verification._
- **Should `ChatScreen.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.09090909090909091 - nodes in this community are weakly interconnected._
- **Why does `HealthConnectManager` connect `HealthConnectManager.kt` to `MyHealthViewModel.kt`, `HealthContextPayload`?**
  _High betweenness centrality (0.184) - this node is a cross-community bridge._
- **Should `MyHealthViewModel.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.06538461538461539 - nodes in this community are weakly interconnected._
- **Why does `ChatMessageEntity` connect `ChatMessageEntity` to `ChatScreen.kt`, `MyHealthViewModel.kt`, `OpenCodeGoClient.kt`, `DashboardScreen.kt`, `.onCreate`, `DashboardScreen`?**
  _High betweenness centrality (0.148) - this node is a cross-community bridge._
- **Should `HealthConnectManager.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.05226480836236934 - nodes in this community are weakly interconnected._
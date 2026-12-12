# Graph Report - android  (2026-12-12)

## Corpus Check
- 19 files · ~9,305 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 11 file(s) not represented in the graph (top: .xml 8, (none) 1, .pro 1)

## Summary
- 330 nodes · 562 edges · 23 communities (7 shown, 16 thin omitted)
- Extraction: 97% EXTRACTED · 3% INFERRED · 0% AMBIGUOUS · INFERRED: 17 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `74e7b546`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- MyHealthViewModel.kt
- HealthConnectManager.kt
- with
- MainActivity.kt
- OpenCodeGoClient.kt
- ChatMessageEntity
- HealthContextPayload
- OpenCodeGoClientTest.kt
- Theme.kt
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
- `MainActivity` --references--> `MyHealthViewModel`  [EXTRACTED]
  app/src/main/java/com/myhealth/app/MainActivity.kt → app/src/main/java/com/myhealth/app/ui/MyHealthViewModel.kt
- `MyHealthViewModel` --calls--> `OpenCodeGoClient`  [EXTRACTED]
  app/src/main/java/com/myhealth/app/ui/MyHealthViewModel.kt → app/src/main/java/com/myhealth/app/data/ai/OpenCodeGoClient.kt
- `OpenCodeGoClientTest` --references--> `OpenCodeGoClient`  [EXTRACTED]
  app/src/test/java/com/myhealth/app/data/ai/OpenCodeGoClientTest.kt → app/src/main/java/com/myhealth/app/data/ai/OpenCodeGoClient.kt
- `MyHealthViewModel` --calls--> `HealthConnectManager`  [EXTRACTED]
  app/src/main/java/com/myhealth/app/ui/MyHealthViewModel.kt → app/src/main/java/com/myhealth/app/data/health/HealthConnectManager.kt
- `SevenDayCapsuleChart()` --references--> `DailyHealthSnapshot`  [EXTRACTED]
  app/src/main/java/com/myhealth/app/ui/DashboardScreen.kt → app/src/main/java/com/myhealth/app/data/health/HealthSummaryModels.kt

## Import Cycles
- None detected.

## Communities (23 total, 16 thin omitted)

### Community 1 - "MyHealthViewModel.kt"
Cohesion: 0.07
Nodes (5): SettingsRepository, UserSettings, DashboardUiState, MyHealthViewModel, SettingsScreen()

### Community 3 - "with"
Cohesion: 0.07
Nodes (27): runs-on, steps, jobs, build, name, on, push, workflow_dispatch (+19 more)

### Community 4 - "MainActivity.kt"
Cohesion: 0.06
Nodes (5): FloatingPillBottomBar(), MainActivity, PillNavItem(), ChatScreen(), cleanChatMarkdown()

### Community 5 - "OpenCodeGoClient.kt"
Cohesion: 0.12
Nodes (8): ChatCompletionRequest, ChatCompletionResponse, ChatMessage, Choice, ModelItem, ModelsResponse, OpenCodeGoClient, UserProfile

### Community 6 - "ChatMessageEntity"
Cohesion: 0.15
Nodes (3): AppDatabase, ChatDao, ChatMessageEntity

### Community 7 - "HealthContextPayload"
Cohesion: 0.43
Nodes (7): BodySummary, BodyTrend, DailyHealthSnapshot, HealthContextPayload, SleepSummary, VitalsSummary, WorkoutSummary

### Community 17 - "DashboardScreen"
Cohesion: 0.27
Nodes (10): BannerCard(), BodyMetricRow(), cleanMarkdown(), DashboardScreen(), formatMinutes(), formatNumber(), HealthCard(), SevenDayCapsuleChart() (+2 more)

## Knowledge Gaps
- **16 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `MyHealthViewModel` connect `MyHealthViewModel.kt` to `HealthConnectManager.kt`, `MainActivity.kt`, `OpenCodeGoClient.kt`, `ChatMessageEntity`?**
  _High betweenness centrality (0.199) - this node is a cross-community bridge._
- **Are the 2 inferred relationships involving `HealthContextPayload` (e.g. with `.`toPromptJson omits null fields and serializes core metrics`()` and `.`toPromptJson serializes sleep times, workout metrics, and bodyTrend`()`) actually correct?**
  _`HealthContextPayload` has 2 INFERRED edges - model-reasoned connections that need verification._
- **Should `ChatScreen.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.09090909090909091 - nodes in this community are weakly interconnected._
- **Why does `HealthConnectManager` connect `HealthConnectManager.kt` to `MyHealthViewModel.kt`, `HealthContextPayload`?**
  _High betweenness centrality (0.185) - this node is a cross-community bridge._
- **Should `MyHealthViewModel.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.06538461538461539 - nodes in this community are weakly interconnected._
- **Why does `ChatMessageEntity` connect `ChatMessageEntity` to `ChatScreen.kt`, `MyHealthViewModel.kt`, `MainActivity.kt`, `OpenCodeGoClient.kt`, `DashboardScreen.kt`, `DashboardScreen`?**
  _High betweenness centrality (0.149) - this node is a cross-community bridge._
- **Should `HealthConnectManager.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.05226480836236934 - nodes in this community are weakly interconnected._
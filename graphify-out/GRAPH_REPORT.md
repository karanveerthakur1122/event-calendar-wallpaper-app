# Graph Report - app  (2026-06-17)

## Corpus Check
- Corpus is ~10,448 words - fits in a single context window. You may not need a graph.

## Summary
- 295 nodes · 666 edges · 18 communities detected
- Extraction: 65% EXTRACTED · 35% INFERRED · 0% AMBIGUOUS · INFERRED: 230 edges (avg confidence: 0.8)
- Token cost: 0 input · 0 output

## Community Hubs (Navigation)
- [[_COMMUNITY_Preferences & Customize|Preferences & Customize]]
- [[_COMMUNITY_Preview & Interaction|Preview & Interaction]]
- [[_COMMUNITY_Event Config Model|Event Config Model]]
- [[_COMMUNITY_Progress & Date Logic|Progress & Date Logic]]
- [[_COMMUNITY_Theme Config & Colors|Theme Config & Colors]]
- [[_COMMUNITY_Dashboard & Color Dialog|Dashboard & Color Dialog]]
- [[_COMMUNITY_Event Store & Profiles|Event Store & Profiles]]
- [[_COMMUNITY_Render Config & Export|Render Config & Export]]
- [[_COMMUNITY_HSV Color Picker|HSV Color Picker]]
- [[_COMMUNITY_Wallpaper Service|Wallpaper Service]]
- [[_COMMUNITY_Dot Grid Renderer|Dot Grid Renderer]]
- [[_COMMUNITY_Onboarding Flow|Onboarding Flow]]
- [[_COMMUNITY_Notification Scheduler|Notification Scheduler]]
- [[_COMMUNITY_SeekBar Listener|SeekBar Listener]]
- [[_COMMUNITY_Progress Result|Progress Result]]
- [[_COMMUNITY_Calendar Unit Enum|Calendar Unit Enum]]
- [[_COMMUNITY_Event Type Enum|Event Type Enum]]
- [[_COMMUNITY_Shape Type Enum|Shape Type Enum]]

## God Nodes (most connected - your core abstractions)
1. `PreferencesManager` - 72 edges
2. `CustomizeActivity` - 21 edges
3. `EventConfig` - 19 edges
4. `ColorPickerView` - 14 edges
5. `DotCalendarPreviewView` - 14 edges
6. `DotCalendarRenderer` - 13 edges
7. `DashboardActivity` - 11 edges
8. `EventStore` - 11 edges
9. `CalendarEngine` - 11 edges
10. `ProgressCalculator` - 10 edges

## Surprising Connections (you probably didn't know these)
- None detected - all connections are within the same source files.

## Communities

### Community 0 - "Preferences & Customize"
Cohesion: 0.07
Nodes (2): CustomizeActivity, PreferencesManager

### Community 1 - "Preview & Interaction"
Cohesion: 0.1
Nodes (5): DotCalendarPreviewView, OnOffsetChangeListener, PanListener, ScaleListener, PreviewActivity

### Community 2 - "Event Config Model"
Cohesion: 0.14
Nodes (1): EventConfig

### Community 3 - "Progress & Date Logic"
Cohesion: 0.19
Nodes (3): DailyReminderReceiver, DateUtils, ProgressCalculator

### Community 4 - "Theme Config & Colors"
Cohesion: 0.16
Nodes (1): ThemeConfig

### Community 5 - "Dashboard & Color Dialog"
Cohesion: 0.17
Nodes (3): ColorPickerDialog, OnColorSelected, DashboardActivity

### Community 6 - "Event Store & Profiles"
Cohesion: 0.27
Nodes (1): EventStore

### Community 7 - "Render Config & Export"
Cohesion: 0.16
Nodes (2): RenderConfig, ShareUtils

### Community 8 - "HSV Color Picker"
Cohesion: 0.26
Nodes (2): ColorPickerView, OnColorChangedListener

### Community 9 - "Wallpaper Service"
Cohesion: 0.21
Nodes (2): CalendarEngine, EventWallpaperService

### Community 10 - "Dot Grid Renderer"
Cohesion: 0.25
Nodes (1): DotCalendarRenderer

### Community 11 - "Onboarding Flow"
Cohesion: 0.27
Nodes (2): DatePicked, OnboardingActivity

### Community 12 - "Notification Scheduler"
Cohesion: 0.43
Nodes (1): NotificationHelper

### Community 13 - "SeekBar Listener"
Cohesion: 0.33
Nodes (1): SimpleSeek

### Community 14 - "Progress Result"
Cohesion: 0.67
Nodes (1): ProgressResult

### Community 15 - "Calendar Unit Enum"
Cohesion: 1.0
Nodes (0): 

### Community 16 - "Event Type Enum"
Cohesion: 1.0
Nodes (0): 

### Community 17 - "Shape Type Enum"
Cohesion: 1.0
Nodes (0): 

## Knowledge Gaps
- **Thin community `Calendar Unit Enum`** (1 nodes): `CalendarUnit.java`
  Too small to be a meaningful cluster - may be noise or needs more connections extracted.
- **Thin community `Event Type Enum`** (1 nodes): `EventType.java`
  Too small to be a meaningful cluster - may be noise or needs more connections extracted.
- **Thin community `Shape Type Enum`** (1 nodes): `ShapeType.java`
  Too small to be a meaningful cluster - may be noise or needs more connections extracted.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `PreferencesManager` connect `Preferences & Customize` to `Event Config Model`, `Theme Config & Colors`, `Dashboard & Color Dialog`, `Event Store & Profiles`, `Render Config & Export`, `Wallpaper Service`, `Onboarding Flow`?**
  _High betweenness centrality (0.239) - this node is a cross-community bridge._
- **Why does `DotCalendarPreviewView` connect `Preview & Interaction` to `Render Config & Export`?**
  _High betweenness centrality (0.104) - this node is a cross-community bridge._
- **Why does `CustomizeActivity` connect `Preferences & Customize` to `Preview & Interaction`, `Theme Config & Colors`, `SeekBar Listener`?**
  _High betweenness centrality (0.055) - this node is a cross-community bridge._
- **Should `Preferences & Customize` be split into smaller, more focused modules?**
  _Cohesion score 0.07 - nodes in this community are weakly interconnected._
- **Should `Preview & Interaction` be split into smaller, more focused modules?**
  _Cohesion score 0.1 - nodes in this community are weakly interconnected._
- **Should `Event Config Model` be split into smaller, more focused modules?**
  _Cohesion score 0.14 - nodes in this community are weakly interconnected._
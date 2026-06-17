---
type: community
cohesion: 0.27
members: 18
---

# Event Store & Profiles

**Cohesion:** 0.27 - loosely connected
**Members:** 18 nodes

## Members
- [[.EventStore()]] - code - app\src\main\java\com\eventcalendar\wallpaper\storage\EventStore.java
- [[.buildEventChips()]] - code - app\src\main\java\com\eventcalendar\wallpaper\app\DashboardActivity.java
- [[.delete()]] - code - app\src\main\java\com\eventcalendar\wallpaper\storage\EventStore.java
- [[.getActive()]] - code - app\src\main\java\com\eventcalendar\wallpaper\storage\EventStore.java
- [[.getActiveEventId()]] - code - app\src\main\java\com\eventcalendar\wallpaper\storage\PreferencesManager.java
- [[.getAll()]] - code - app\src\main\java\com\eventcalendar\wallpaper\storage\EventStore.java
- [[.getById()]] - code - app\src\main\java\com\eventcalendar\wallpaper\storage\EventStore.java
- [[.getEventListJson()]] - code - app\src\main\java\com\eventcalendar\wallpaper\storage\PreferencesManager.java
- [[.getId()]] - code - app\src\main\java\com\eventcalendar\wallpaper\model\EventConfig.java
- [[.getInstance()]] - code - app\src\main\java\com\eventcalendar\wallpaper\storage\EventStore.java
- [[.newId()]] - code - app\src\main\java\com\eventcalendar\wallpaper\storage\EventStore.java
- [[.persist()]] - code - app\src\main\java\com\eventcalendar\wallpaper\storage\EventStore.java
- [[.save()]] - code - app\src\main\java\com\eventcalendar\wallpaper\storage\EventStore.java
- [[.setActive()]] - code - app\src\main\java\com\eventcalendar\wallpaper\storage\EventStore.java
- [[.setActiveEventId()]] - code - app\src\main\java\com\eventcalendar\wallpaper\storage\PreferencesManager.java
- [[.setId()]] - code - app\src\main\java\com\eventcalendar\wallpaper\model\EventConfig.java
- [[EventStore]] - code - app\src\main\java\com\eventcalendar\wallpaper\storage\EventStore.java
- [[EventStore.java]] - code - app\src\main\java\com\eventcalendar\wallpaper\storage\EventStore.java

## Live Query (requires Dataview plugin)

```dataview
TABLE source_file, type FROM #community/Event_Store_&_Profiles
SORT file.name ASC
```

## Connections to other communities
- 9 edges to [[_COMMUNITY_Event Config Model]]
- 7 edges to [[_COMMUNITY_Dashboard & Color Dialog]]
- 5 edges to [[_COMMUNITY_Preferences & Customize]]
- 4 edges to [[_COMMUNITY_Onboarding Flow]]
- 1 edge to [[_COMMUNITY_HSV Color Picker]]
- 1 edge to [[_COMMUNITY_Preview & Interaction]]
- 1 edge to [[_COMMUNITY_Dot Grid Renderer]]
- 1 edge to [[_COMMUNITY_Render Config & Export]]
- 1 edge to [[_COMMUNITY_Wallpaper Service]]

## Top bridge nodes
- [[.buildEventChips()]] - degree 11, connects to 4 communities
- [[.getActive()]] - degree 10, connects to 4 communities
- [[.save()]] - degree 10, connects to 3 communities
- [[.getId()]] - degree 8, connects to 2 communities
- [[.persist()]] - degree 6, connects to 2 communities
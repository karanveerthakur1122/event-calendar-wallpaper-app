# Keep the WallpaperService and its Engine so the framework can bind to it.
-keep class com.eventcalendar.wallpaper.wallpaper.** { *; }

# Keep enum valueOf/values used via name() persistence in SharedPreferences.
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep AppWidget/RemoteViews entry points reachable from the framework.
-keep class * extends android.appwidget.AppWidgetProvider { *; }
-keep class * extends android.widget.RemoteViews { *; }
-dontwarn android.widget.RemoteViews

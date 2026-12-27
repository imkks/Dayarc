# Dayarc keep rules: classes reached by reflection / manifest / Room codegen.
-keep class com.dayarc.journal.data.DayarcDb_Impl { <init>(...); }
-keep class com.dayarc.journal.data.EntryDao_Impl { <init>(...); }
-keep class com.dayarc.journal.data.FavouriteDao_Impl { <init>(...); }
-keep class com.dayarc.journal.DayarcApp { <init>(); }
-keep class com.dayarc.journal.MainActivity { <init>(); }
-keep class com.dayarc.journal.widgets.** { <init>(); }

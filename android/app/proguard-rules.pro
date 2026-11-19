# Room creates databases by reflection (Class.forName("<Db>_Impl").newInstance()).
# The WorkManager 2.7 / Room 2.2 that AdMob pulls in only keep the class, and R8 full
# mode then drops its constructor: the release build crashed at launch with
# "Failed to create an instance of androidx.work.impl.WorkDatabase".
-keep class * extends androidx.room.RoomDatabase { <init>(); }

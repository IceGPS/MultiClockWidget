# Timer state is stored with Enum.name and restored with valueOf.
-keepclassmembers enum com.icegps.multiclock.timer.TimerMode { *; }
-keepclassmembers enum com.icegps.multiclock.timer.PomodoroPhase { *; }
-keepclassmembers enum com.icegps.multiclock.timer.AlertKind { *; }

# TE Launcher — aturan R8.
# Compose, DataStore, dan Coroutines sudah membawa consumer rules sendiri.
# Enum yang disimpan sebagai nama di DataStore harus tetap utuh.
-keepclassmembers enum com.telauncher.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

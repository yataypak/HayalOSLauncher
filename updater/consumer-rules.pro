# WorkManager reconstructs this worker from persisted work after process death.
-keep class dev.veneranative.updater.UpdateDownloadWorker { public <init>(android.content.Context, androidx.work.WorkerParameters); }

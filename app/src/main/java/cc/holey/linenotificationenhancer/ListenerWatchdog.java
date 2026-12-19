package cc.holey.linenotificationenhancer;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;

/**
 * A periodic background check that reconnects the notification listener when the phone stopped the
 * app and did not restart its listener, so enhancement resumes without the app being opened.
 */
public final class ListenerWatchdog extends JobService {
    static final int JOB_ID = 0x4c4e4557;
    /** The shortest period Android allows for a periodic job. */
    static final long PERIOD_MS = 15 * 60_000L;

    /** Schedules the check unless it is already scheduled. Not persisted: the listener reschedules it after a restart. */
    static void schedule(Context context) {
        JobScheduler jobs = context.getSystemService(JobScheduler.class);
        if (jobs == null) return;
        try {
            if (jobs.getPendingJob(JOB_ID) != null) return;
            jobs.schedule(new JobInfo.Builder(JOB_ID, new ComponentName(context, ListenerWatchdog.class))
                .setPeriodic(PERIOD_MS).build());
        } catch (RuntimeException ignored) { }
    }

    static void cancel(Context context) {
        JobScheduler jobs = context.getSystemService(JobScheduler.class);
        if (jobs != null) jobs.cancel(JOB_ID);
    }

    @Override public boolean onStartJob(JobParameters parameters) {
        // Without notification access there is nothing to reconnect; opening the app schedules it again.
        // A connected listener means access was just granted and Android has not saved the setting yet.
        if (!PermissionChecks.notificationAccess(this)) { if (!LineNotificationService.connected()) cancel(this); }
        else if (!ScreenshotDemo.active()) LineNotificationService.reconnectIfNeeded(this);
        return false;
    }

    @Override public boolean onStopJob(JobParameters parameters) { return false; }
}

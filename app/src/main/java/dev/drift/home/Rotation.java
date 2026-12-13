package dev.drift.home;
import android.app.job.*;
public final class Rotation extends JobService {
    public boolean onStartJob(JobParameters params){
        Library.io.execute(()->{
            try { new Library(this).tick(); }
            finally { jobFinished(params,false); }
        });
        return true;
    }
    public boolean onStopJob(JobParameters params){ return false; }
}

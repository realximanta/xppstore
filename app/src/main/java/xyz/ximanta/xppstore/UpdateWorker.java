package xyz.ximanta.xppstore;
import android.content.*;
import android.content.pm.PackageInfo;
import androidx.annotation.NonNull;
import androidx.work.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
public class UpdateWorker extends Worker {
    public UpdateWorker(@NonNull Context context,@NonNull WorkerParameters params){super(context,params);}
    public static void schedule(Context c,boolean enabled){
        WorkManager wm=WorkManager.getInstance(c);
        if(!enabled){wm.cancelUniqueWork("github-updates");return;}
        PeriodicWorkRequest request=new PeriodicWorkRequest.Builder(UpdateWorker.class,1,TimeUnit.HOURS)
            .setConstraints(new Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build();
        wm.enqueueUniquePeriodicWork("github-updates",ExistingPeriodicWorkPolicy.KEEP,request);
    }
    @NonNull @Override public Result doWork(){
        Context c=getApplicationContext();Store s=new Store(c);Set<String> checked=new HashSet<>();
        SharedPreferences prefs=c.getSharedPreferences("settings",0);
        if(!prefs.getBoolean("updates",true))return Result.success();
        try{
            for(Store.App a:s.catalog()){
                if(isStopped()||!prefs.getBoolean("updates",true))return Result.success();
                PackageInfo p=s.installed(a);if(p==null)continue;
                List<Store.Release> releases=checked.add(a.repo())?s.refresh(a):s.cached(a);
                Store.Release latest=Store.latest(releases);
                if(Store.newer(latest,p)){
                    String key="notified:"+a.packageId(), value=latest.tag()+":"+p.getLongVersionCode();
                    if(!value.equals(prefs.getString(key,""))&&(android.os.Build.VERSION.SDK_INT<33||c.checkSelfPermission("android.permission.POST_NOTIFICATIONS")==android.content.pm.PackageManager.PERMISSION_GRANTED)){
                        Notifications.send(c,"updates",a.packageId().hashCode(),a.name()+" update available",latest.tag()+" • Open XppStore to update",Notifications.home(c));
                        prefs.edit().putString(key,value).apply();
                    }
                }else prefs.edit().remove("notified:"+a.packageId()).apply();
            }
            return Result.success();
        }catch(Exception e){return Result.retry();}
    }
}

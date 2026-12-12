package xyz.ximanta.xppstore;
import android.app.PendingIntent;
import android.content.*;
import android.content.pm.PackageInstaller;
public class InstallReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c,Intent intent){
        if(!"xyz.ximanta.xppstore.INSTALL_RESULT".equals(intent.getAction()))return;
        int status=intent.getIntExtra(PackageInstaller.EXTRA_STATUS,PackageInstaller.STATUS_FAILURE);
        int id=intent.getIntExtra(PackageInstaller.EXTRA_SESSION_ID,0);
        String name=intent.getStringExtra("appName");
        if(status==PackageInstaller.STATUS_PENDING_USER_ACTION){
            Intent confirm=intent.getParcelableExtra(Intent.EXTRA_INTENT);
            if(confirm==null)return;
            if(MainActivity.deliverConfirmation(confirm))return;
            PendingIntent action=PendingIntent.getActivity(c,id,confirm,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
            Notifications.send(c,"installs",id,"Confirm "+name,"Android requires approval to complete the installation.",action);
            return;
        }
        String message=status==PackageInstaller.STATUS_SUCCESS?"Installed successfully": "Install failed or cancelled: "+intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);
        MainActivity.deliverResult(message);
        Notifications.send(c,"installs",id,name,message,Notifications.home(c));
    }
}

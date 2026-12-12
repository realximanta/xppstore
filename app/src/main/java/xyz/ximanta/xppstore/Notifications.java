package xyz.ximanta.xppstore;
import android.app.*;
import android.content.*;
import android.os.Build;
public final class Notifications {
    static void send(Context c,String channel,int id,String title,String body,PendingIntent action){
        NotificationManager nm=c.getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(channel,channel.equals("updates")?"App updates":"Install status",NotificationManager.IMPORTANCE_DEFAULT));
        if(Build.VERSION.SDK_INT>=33&&c.checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=android.content.pm.PackageManager.PERMISSION_GRANTED)return;
        nm.notify(id,new Notification.Builder(c,channel).setSmallIcon(android.R.drawable.stat_sys_download_done).setContentTitle(title).setContentText(body).setStyle(new Notification.BigTextStyle().bigText(body)).setContentIntent(action).setAutoCancel(true).build());
    }
    static PendingIntent home(Context c){return PendingIntent.getActivity(c,0,new Intent(c,MainActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);}
}

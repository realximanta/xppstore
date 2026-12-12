package xyz.ximanta.xppstore;
import android.app.PendingIntent;
import android.content.*;
import android.content.pm.*;
import android.os.Build;
import java.io.*;
import java.net.*;
import java.security.*;
import java.util.*;
import java.util.function.Consumer;

public final class Installer {
    private Installer(){}
    public static void install(Context c,Store.App app,Store.Asset asset,Consumer<Integer> progress) throws Exception {
        PackageManager pm=c.getPackageManager();
        if(!pm.canRequestPackageInstalls())throw new SecurityException("Allow installs from XppStore in Android settings.");
        File file=File.createTempFile("download-",".apk",c.getCacheDir());
        try{
            download(asset,file,progress);
            PackageInfo incoming=pm.getPackageArchiveInfo(file.getAbsolutePath(),PackageManager.GET_SIGNING_CERTIFICATES);
            if(incoming==null||!app.packageId().equals(incoming.packageName)||incoming.signingInfo==null||
                incoming.signingInfo.getApkContentsSigners().length==0)throw new SecurityException("APK is unsigned, invalid, or has the wrong package ID.");
            if(incoming.applicationInfo.minSdkVersion>Build.VERSION.SDK_INT)throw new IOException("APK requires a newer Android version.");
            PackageInfo current=new Store(c).installed(app);
            if(current!=null){
                if(incoming.getLongVersionCode()<current.getLongVersionCode())throw new IOException("Android blocks downgrades. Back up data and uninstall manually before installing an older version.");
                if(current.signingInfo==null||!sameSigners(current.signingInfo,incoming.signingInfo))throw new SecurityException("Signing certificate changed. Update rejected.");
            }
            PackageInstaller pi=pm.getPackageInstaller();
            PackageInstaller.SessionParams params=new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
            params.setAppPackageName(app.packageId());params.setSize(file.length());
            if(Build.VERSION.SDK_INT>=33)params.setPackageSource(PackageInstaller.PACKAGE_SOURCE_STORE);
            if(Build.VERSION.SDK_INT>=31)params.setRequireUserAction(current!=null?PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED:PackageInstaller.SessionParams.USER_ACTION_REQUIRED);
            int id=pi.createSession(params);boolean committed=false;
            try(PackageInstaller.Session session=pi.openSession(id)){
                try(InputStream in=new FileInputStream(file);OutputStream out=session.openWrite("base.apk",0,file.length())){
                    byte[] b=new byte[65536];int n;while((n=in.read(b))!=-1)out.write(b,0,n);session.fsync(out);
                }
                Intent status=new Intent(c,InstallReceiver.class).setAction("xyz.ximanta.xppstore.INSTALL_RESULT").putExtra("appName",app.name());
                PendingIntent callback=PendingIntent.getBroadcast(c,id,status,PendingIntent.FLAG_UPDATE_CURRENT|(Build.VERSION.SDK_INT>=31?PendingIntent.FLAG_MUTABLE:0));
                session.commit(callback.getIntentSender());committed=true;
            }finally{if(!committed)pi.abandonSession(id);}
        }finally{file.delete();}
    }
    private static boolean sameSigners(SigningInfo a,SigningInfo b){
        return new HashSet<>(Arrays.asList(a.getApkContentsSigners())).equals(new HashSet<>(Arrays.asList(b.getApkContentsSigners())));
    }
    private static void download(Store.Asset a,File f,Consumer<Integer> progress)throws Exception{
        URL u=new URL(a.url());HttpURLConnection h=null;
        try{
            for(int redirects=0;redirects<=5;redirects++){
                String host=u.getHost().toLowerCase(Locale.ROOT);
                if(!u.getProtocol().equals("https")||u.getUserInfo()!=null||(u.getPort()!=-1&&u.getPort()!=443)||
                    !(host.equals("github.com")||host.equals("release-assets.githubusercontent.com")||host.equals("objects.githubusercontent.com")||host.equals("github-releases.githubusercontent.com")))
                    throw new SecurityException("Untrusted download host");
                h=(HttpURLConnection)u.openConnection();h.setInstanceFollowRedirects(false);h.setConnectTimeout(20000);h.setReadTimeout(30000);h.setRequestProperty("User-Agent","XppStore");
                int code=h.getResponseCode();
                if(code==200)break;
                if(code==301||code==302||code==303||code==307||code==308){
                    String location=h.getHeaderField("Location");h.disconnect();h=null;if(location==null)throw new IOException("Missing redirect");
                    u=new URL(u,location);continue;
                }
                throw new IOException("Download HTTP "+code);
            }
            if(h==null||h.getResponseCode()!=200)throw new IOException("Too many redirects");
            MessageDigest sha=MessageDigest.getInstance("SHA-256");long total=0;
            try(InputStream in=h.getInputStream();OutputStream out=new FileOutputStream(f)){
                byte[] b=new byte[65536];int n,last=-1;
                while((n=in.read(b))!=-1){total+=n;if(total>a.size()||total>Store.MAX_APK)throw new IOException("APK exceeds expected size");
                    sha.update(b,0,n);out.write(b,0,n);int pct=(int)(total*100/a.size());if(pct!=last){progress.accept(pct);last=pct;}}
            }
            StringBuilder hex=new StringBuilder();for(byte b:sha.digest())hex.append(String.format(Locale.ROOT,"%02x",b&255));
            if(total!=a.size()||!a.digest().equalsIgnoreCase("sha256:"+hex))throw new SecurityException("APK checksum or size does not match GitHub.");
        }finally{if(h!=null)h.disconnect();}
    }
}

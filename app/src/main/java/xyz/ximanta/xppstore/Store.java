package xyz.ximanta.xppstore;
import android.content.*;
import android.content.pm.*;
import android.os.Build;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public final class Store {
    public record App(String name,String repo,String packageId,String filter,String url) {}
    public record Asset(String name,String url,String digest,long size) {}
    public record Release(String tag,String notes,boolean preview,List<Asset> assets) {}
    static final long MAX_APK=512L*1024*1024;
    final Context ctx;
    final SharedPreferences cache;
    public Store(Context c){ctx=c.getApplicationContext();cache=ctx.getSharedPreferences("release-cache",0);}
    public List<App> catalog() throws Exception {
        JSONArray data;
        try(InputStream in=ctx.getAssets().open("catalog.json")){data=new JSONArray(read(in,1024*1024));}
        List<App> list=new ArrayList<>();
        for(int i=0;i<data.length();i++){
            JSONObject a=data.getJSONObject(i);
            list.add(new App(a.getString("name"),a.getString("repository"),a.getString("packageId"),a.getString("assetContains"),a.getString("releasesUrl")));
        }
        return list;
    }
    public PackageInfo installed(App a){
        try{return ctx.getPackageManager().getPackageInfo(a.packageId(),PackageManager.GET_SIGNING_CERTIFICATES);}
        catch(PackageManager.NameNotFoundException e){return null;}
    }
    public List<Release> cached(App a) throws Exception {return parse(a,new JSONArray(cache.getString("data:"+a.repo(),"[]")));}
    public List<Release> refresh(App a) throws Exception {
        String key=a.repo(); JSONArray all=new JSONArray();
        String etag=cache.getString("etag:"+key,"");String firstEtag="";
        for(int page=1;page<=10;page++){
            URL url=new URL("https://api.github.com/repos/"+key+"/releases?per_page=100&page="+page);
            HttpURLConnection c=(HttpURLConnection)url.openConnection();
            c.setInstanceFollowRedirects(false);c.setConnectTimeout(15000);c.setReadTimeout(20000);
            c.setRequestProperty("Accept","application/vnd.github+json");c.setRequestProperty("User-Agent","XppStore");
            c.setRequestProperty("X-GitHub-Api-Version","2022-11-28");
            if(page==1&&!etag.isEmpty())c.setRequestProperty("If-None-Match",etag);
            try{
                int status=c.getResponseCode();
                if(status==304&&page==1)return cached(a);
                if(status==403||status==429)throw new IOException("GitHub rate limit reached. Retry later.");
                if(status!=200)throw new IOException("GitHub HTTP "+status);
                if(page==1)firstEtag=c.getHeaderField("ETag");
                JSONArray chunk;
                try(InputStream in=c.getInputStream()){chunk=new JSONArray(read(in,12*1024*1024));}
                for(int i=0;i<chunk.length();i++)all.put(chunk.getJSONObject(i));
                String link=c.getHeaderField("Link");
                if(link==null||!link.contains("rel=\"next\""))break;
                // Do not reuse a first-page ETag for a multi-page result.
                firstEtag="";
                if(page==10)throw new IOException("Release history exceeds supported 1000 releases");
            } finally {c.disconnect();}
        }
        List<Release> result=parse(a,all);
        cache.edit().putString("data:"+key,all.toString()).putString("etag:"+key,firstEtag==null?"":firstEtag).apply();
        return result;
    }
    private List<Release> parse(App a,JSONArray all) throws Exception {
        List<Release> result=new ArrayList<>();
        for(int i=0;i<all.length();i++){
            JSONObject r=all.getJSONObject(i);
            if(r.optBoolean("draft"))continue;
            List<Asset> assets=new ArrayList<>();JSONArray aa=r.optJSONArray("assets");
            if(aa!=null)for(int j=0;j<aa.length();j++){
                JSONObject f=aa.getJSONObject(j);String name=f.getString("name"),url=f.getString("browser_download_url");
                long size=f.optLong("size",-1);String digest=f.optString("digest","");
                if(Version.allowedAsset(name,a.filter())&&f.optString("state").equals("uploaded")&&
                    url.startsWith("https://github.com/"+a.repo()+"/releases/download/")&&size>0&&size<=MAX_APK&&
                    digest.matches("sha256:[0-9a-fA-F]{64}"))assets.add(new Asset(name,url,digest,size));
            }
            if(!assets.isEmpty())result.add(new Release(r.getString("tag_name"),r.optString("body",""),r.optBoolean("prerelease"),assets));
        }
        return result;
    }
    public static Release latest(List<Release> releases){
        Release best=null;
        for(Release r:releases)if(!r.preview()){
            if(best==null){best=r;continue;}
            Integer cmp=Version.compare(r.tag(),best.tag());
            if(cmp!=null&&cmp>0)best=r;
        }
        return best;
    }
    public static boolean newer(Release r,PackageInfo info){
        if(r==null||info==null)return false;
        Integer cmp=Version.compare(r.tag(),info.versionName);
        return cmp!=null&&cmp>0;
    }
    static String read(InputStream in,int max) throws IOException{
        ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[8192];int n;
        while((n=in.read(b))!=-1){if(out.size()+n>max)throw new IOException("Response too large");out.write(b,0,n);}
        return out.toString(StandardCharsets.UTF_8.name());
    }
}

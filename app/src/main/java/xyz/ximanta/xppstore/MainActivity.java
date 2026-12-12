package xyz.ximanta.xppstore;
import android.app.*;
import android.os.*;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.provider.Settings;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.concurrent.*;

public class MainActivity extends Activity {
    static final int BG=0xff101411,CARD=0xff1d251e,TEXT=0xfff2f6ef,MUTED=0xffa8b5aa,LIME=0xffb7f76a;
    private static MainActivity active;
    private final ExecutorService io=Executors.newSingleThreadExecutor();
    private final Map<String,List<Store.Release>> releases=new HashMap<>();
    private final Map<String,String> errors=new HashMap<>();
    private List<Store.App> apps=List.of();
    private Store store;private LinearLayout root,rows;private TextView status;private boolean busy,installedOnly,updatesOnly;
    private String query="";
    @Override public void onCreate(Bundle state){
        super.onCreate(state);store=new Store(this);
        if(Build.VERSION.SDK_INT>=35)getWindow().getDecorView().setOnApplyWindowInsetsListener((view,insets)->{
            android.graphics.Insets i=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            view.setPadding(i.left,i.top,i.right,i.bottom);return insets;
        });
        build();
        try{apps=store.catalog();for(Store.App a:apps)releases.put(a.packageId(),store.cached(a));}catch(Exception e){status.setText(e.getMessage());}
        render();
        UpdateWorker.schedule(this,getPreferencesEnabled());
        refresh();
    }
    private boolean getPreferencesEnabled(){return getSharedPreferences("settings",0).getBoolean("updates",true);}
    @Override protected void onResume(){super.onResume();active=this;if(rows!=null)render();}
    @Override protected void onPause(){if(active==this)active=null;super.onPause();}
    @Override protected void onDestroy(){io.shutdown();super.onDestroy();}
    static boolean deliverConfirmation(Intent i){
        if(active==null)return false;
        try{active.startActivity(i);return true;}catch(Exception e){return false;}
    }
    static void deliverResult(String message){if(active!=null){active.status.setText(message);active.render();}}
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    TextView text(String value,int size,int color){TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(color);return t;}
    Button button(String label,Runnable action){Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setOnClickListener(v->action.run());return b;}
    LinearLayout vertical(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    void build(){
        root=vertical();root.setPadding(dp(16),dp(12),dp(16),dp(8));root.setBackgroundColor(BG);
        TextView title=text("XppStore",32,LIME);title.setTypeface(null,Typeface.BOLD);root.addView(title);
        root.addView(text("Your apps. Direct from GitHub.",14,MUTED));
        LinearLayout tabs=new LinearLayout(this);tabs.addView(button("Store",()->{installedOnly=false;updatesOnly=false;render();}),new LinearLayout.LayoutParams(0,-2,1));
        tabs.addView(button("Installed",()->{installedOnly=true;updatesOnly=false;render();}),new LinearLayout.LayoutParams(0,-2,1));
        tabs.addView(button("Updates",()->{installedOnly=false;updatesOnly=true;render();}),new LinearLayout.LayoutParams(0,-2,1));root.addView(tabs);
        EditText search=new EditText(this);search.setSingleLine(true);search.setHint("Search your apps");root.addView(search);
        search.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int start,int count,int after){}public void onTextChanged(CharSequence s,int start,int before,int count){query=s.toString().toLowerCase(Locale.ROOT);render();}public void afterTextChanged(android.text.Editable e){}});
        LinearLayout actions=new LinearLayout(this);actions.addView(button("Refresh",this::refresh),new LinearLayout.LayoutParams(0,-2,1));actions.addView(button("Settings",this::settings),new LinearLayout.LayoutParams(0,-2,1));root.addView(actions);
        status=text("Checking GitHub…",13,MUTED);root.addView(status);
        ScrollView scroll=new ScrollView(this);rows=vertical();scroll.addView(rows);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));setContentView(root);
    }
    void render(){
        rows.removeAllViews();int count=0;
        for(Store.App a:apps){
            PackageInfo p=store.installed(a);List<Store.Release> history=releases.getOrDefault(a.packageId(),List.of());Store.Release latest=Store.latest(history);
            boolean update=Store.newer(latest,p);
            if(installedOnly&&p==null||updatesOnly&&!update||!a.name().toLowerCase(Locale.ROOT).contains(query)&&!a.packageId().toLowerCase(Locale.ROOT).contains(query))continue;
            count++;LinearLayout card=vertical();card.setPadding(dp(14),dp(12),dp(14),dp(10));
            GradientDrawable bg=new GradientDrawable();bg.setColor(CARD);bg.setCornerRadius(dp(16));card.setBackground(bg);
            TextView name=text(a.name(),21,TEXT);name.setTypeface(null,Typeface.BOLD);card.addView(name);
            card.addView(text(a.repo(),12,MUTED));
            String available=latest==null?"No verified stable APK found":"Latest "+latest.tag();
            card.addView(text((p==null?"Not installed":"Installed "+p.versionName+" ("+p.getLongVersionCode()+")")+"  •  "+available,14,update?LIME:MUTED));
            if(p!=null&&latest!=null&&Version.compare(latest.tag(),p.versionName)==null)card.addView(text("Version comparison unavailable; inspect APK history.",12,MUTED));
            if(errors.containsKey(a.packageId()))card.addView(text("Cached data • "+errors.get(a.packageId()),12,0xffffc289));
            LinearLayout actions=new LinearLayout(this);
            if(latest!=null&&(p==null||update))actions.addView(button(p==null?"Install":"Update",()->chooseAsset(a,latest)));
            if(!history.isEmpty())actions.addView(button("Versions",()->versions(a,history)));
            if(p!=null)actions.addView(button("Open",()->{Intent launch=getPackageManager().getLaunchIntentForPackage(a.packageId());if(launch!=null)startActivity(launch);else status.setText("No launcher activity.");}));
            actions.addView(button("GitHub",()->startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(a.url())))));card.addView(actions);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(10);rows.addView(card,lp);
        }
        if(count==0)rows.addView(text("No matching apps.",16,MUTED));
    }
    void refresh(){
        if(busy)return;busy=true;status.setText("Refreshing release catalog…");
        io.execute(()->{
            Map<String,List<Store.Release>> results=new HashMap<>();Map<String,String> failed=new HashMap<>();
            Set<String> checked=new HashSet<>();
            for(Store.App a:apps){
                try{List<Store.Release> list=checked.add(a.repo())?store.refresh(a):store.cached(a);results.put(a.packageId(),list);}
                catch(Exception e){failed.put(a.packageId(),e.getMessage()==null?"Refresh failed":e.getMessage());}
            }
            runOnUiThread(()->{if(isDestroyed())return;releases.putAll(results);errors.clear();errors.putAll(failed);busy=false;status.setText(failed.isEmpty()?"Catalog refreshed":"Some repositories could not refresh. Cached results shown.");render();});
        });
    }
    void versions(Store.App a,List<Store.Release> history){
        String[] labels=history.stream().map(r->r.tag()+(r.preview()?" • prerelease":"")).toArray(String[]::new);
        new AlertDialog.Builder(this).setTitle(a.name()+" • versions").setItems(labels,(d,i)->{Store.Release release=history.get(i);new AlertDialog.Builder(this).setTitle(a.name()+" • "+release.tag()).setMessage(release.notes().trim().isEmpty()?"No release notes.":release.notes()).setPositiveButton("Choose APK",(dialog,which)->chooseAsset(a,release)).setNegativeButton("Back",(dialog,which)->versions(a,history)).show();}).setNegativeButton("Close",null).show();
    }
    void chooseAsset(Store.App a,Store.Release r){
        String[] labels=r.assets().stream().map(x->x.name()+" • "+String.format(Locale.ROOT,"%.1f MB",x.size()/1048576.0)).toArray(String[]::new);
        if(labels.length==1){confirm(a,r,r.assets().get(0));return;}
        new AlertDialog.Builder(this).setTitle("Choose APK • "+r.tag()).setItems(labels,(d,i)->confirm(a,r,r.assets().get(i))).setNegativeButton("Cancel",null).show();
    }
    void confirm(Store.App a,Store.Release r,Store.Asset asset){
        if(busy){status.setText("Another operation is running.");return;}
        if(!getPackageManager().canRequestPackageInstalls()){
            status.setText("Allow installs from XppStore, then select the APK again.");
            startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+getPackageName())));return;
        }
        // Selecting a specific APK is the explicit request to install. Debug/prerelease assets get a disclosure.
        Runnable go=()->download(a,asset);
        if(r.preview()||asset.name().toLowerCase(Locale.ROOT).contains("debug")){
            new AlertDialog.Builder(this).setTitle("Development build").setMessage("This APK may use a debug signing key or be unstable. "+r.tag()).setPositiveButton("Continue",(d,w)->go.run()).setNegativeButton("Cancel",null).show();
        }else go.run();
    }
    void download(Store.App a,Store.Asset asset){
        if(busy)return;busy=true;status.setText("Downloading "+a.name()+"…");
        io.execute(()->{
            try{Installer.install(this,a,asset,pct->runOnUiThread(()->status.setText("Downloading "+a.name()+" • "+pct+"%")));
                runOnUiThread(()->{busy=false;status.setText("APK verified; Android is processing the installation.");});
            }catch(Exception e){runOnUiThread(()->{busy=false;status.setText("Install stopped: "+e.getMessage());});}
        });
    }
    void settings(){
        boolean enabled=getPreferencesEnabled();
        new AlertDialog.Builder(this).setTitle("Settings").setMultiChoiceItems(new String[]{"Hourly update checks"},new boolean[]{enabled},(d,i,on)->{
            getSharedPreferences("settings",0).edit().putBoolean("updates",on).apply();UpdateWorker.schedule(this,on);
        }).setNeutralButton("Notifications",(d,w)->{
            if(Build.VERSION.SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},19);
            else startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()));
        }).setPositiveButton("Done",null).show();
    }
}

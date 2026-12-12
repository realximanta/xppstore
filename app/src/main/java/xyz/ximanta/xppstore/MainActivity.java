package xyz.ximanta.xppstore;

import android.animation.ValueAnimator;
import android.app.*;
import android.os.*;
import android.content.*;
import android.content.pm.*;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.provider.Settings;
import android.view.*;
import android.view.animation.OvershootInterpolator;
import android.widget.*;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.core.view.GravityCompat;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import java.util.*;
import java.util.concurrent.*;

public class MainActivity extends Activity {
    static final int BG=0xff101411,CARD=0xff1d251e,TEXT=0xfff2f6ef,MUTED=0xffb4c2b3,LIME=0xffb7f76a,INK=0xff182710,RAISED=0xff2c392d;
    private static MainActivity active;
    private final ExecutorService io=Executors.newSingleThreadExecutor();
    private final Map<String,List<Store.Release>> releases=new HashMap<>();
    private final Map<String,String> errors=new HashMap<>();
    private List<Store.App> apps=List.of();
    private Store store;
    private FrameLayout host;
    private DrawerLayout drawer;
    private LinearLayout root,rows,drawerPanel,dock,entry;
    private TextView status,heading,summary;
    private CircularProgressIndicator progress;
    private final MaterialButton[] tabs=new MaterialButton[3];
    private ElasticScroll scroll;
    private boolean busy,entered;
    private int tab;
    private String query="";
    private static final String[] TITLES={"Discover","Installed","Updates"};
    private static final String[] NAV={"Store","Installed","Updates"};

    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        store=new Store(this);
        if(state!=null){entered=state.getBoolean("entered");tab=Math.max(0,Math.min(2,state.getInt("tab")));query=state.getString("query","");}
        build();
        try{apps=store.catalog();for(Store.App a:apps)releases.put(a.packageId(),store.cached(a));}
        catch(Exception e){status.setText(e.getMessage());}
        render();
        if(!entered&&getSharedPreferences("settings",0).getBoolean("slide_entry",true))showEntry();
        else entered=true;
        UpdateWorker.schedule(this,getPreferencesEnabled());
        refresh();
    }
    @Override protected void onSaveInstanceState(Bundle out){super.onSaveInstanceState(out);out.putBoolean("entered",entered);out.putInt("tab",tab);out.putString("query",query);}
    private boolean getPreferencesEnabled(){return getSharedPreferences("settings",0).getBoolean("updates",true);}
    @Override protected void onResume(){super.onResume();active=this;if(rows!=null)render();}
    @Override protected void onPause(){if(active==this)active=null;super.onPause();}
    @Override protected void onDestroy(){io.shutdown();super.onDestroy();}
    @SuppressWarnings("deprecation")
    @Override public void onBackPressed(){if(drawer.isDrawerOpen(drawerPanel)){drawer.closeDrawer(drawerPanel);return;}super.onBackPressed();}
    static boolean deliverConfirmation(Intent i){
        if(active==null)return false;
        try{active.startActivity(i);return true;}catch(Exception e){return false;}
    }
    static void deliverResult(String message){if(active!=null){active.status.setText(message);active.render();}}
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    boolean motion(){return ValueAnimator.areAnimatorsEnabled();}
    GradientDrawable shape(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    TextView text(String value,int size,int color){TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(color);return t;}
    TextView bold(String value,int size,int color){TextView t=text(value,size,color);t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));return t;}
    LinearLayout vertical(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    LinearLayout horizontal(){LinearLayout l=new LinearLayout(this);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    MaterialButton button(String label,Runnable action){return button(label,false,action);}
    MaterialButton button(String label,boolean primary,Runnable action){
        MaterialButton b=new MaterialButton(this);
        b.setText(label);b.setAllCaps(false);b.setTextSize(14);
        b.setTextColor(primary?INK:TEXT);b.setBackgroundTintList(ColorStateList.valueOf(primary?LIME:RAISED));
        b.setCornerRadius(dp(22));b.setInsetTop(dp(2));b.setInsetBottom(dp(2));b.setMinHeight(dp(48));
        b.setMinimumWidth(0);b.setMinWidth(0);b.setPadding(dp(12),0,dp(12),0);
        b.setOnClickListener(v->action.run());return b;
    }
    void space(LinearLayout l,int height){l.addView(new View(this),new LinearLayout.LayoutParams(1,dp(height)));}
    void full(LinearLayout parent,View child){parent.addView(child,new LinearLayout.LayoutParams(-1,-2));}
    void weight(LinearLayout parent,View child){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMargins(dp(3),0,dp(3),0);parent.addView(child,p);}
    void build(){
        host=new FrameLayout(this);host.setBackgroundColor(BG);
        host.setOnApplyWindowInsetsListener((view,insets)->{
            android.graphics.Insets i=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            view.setPadding(i.left,i.top,i.right,Math.max(i.bottom,insets.getInsets(WindowInsets.Type.ime()).bottom));return insets;
        });
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        drawer=new DrawerLayout(this);
        host.addView(drawer,new FrameLayout.LayoutParams(-1,-1));
        root=vertical();root.setBackgroundColor(BG);root.setPadding(dp(16),dp(8),dp(16),dp(10));
        drawer.addView(root,new DrawerLayout.LayoutParams(-1,-1));
        LinearLayout top=horizontal();
        MaterialButton menu=button("☰",()->drawer.openDrawer(drawerPanel));menu.setContentDescription("Open navigation drawer");
        top.addView(menu,new LinearLayout.LayoutParams(dp(52),dp(52)));
        LinearLayout brand=vertical();brand.setPadding(dp(12),0,0,0);brand.addView(bold("XppStore",23,TEXT));brand.addView(text("GITHUB  /  APP LIBRARY",10,MUTED));
        top.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
        MaterialButton sync=button("↻",this::refresh);sync.setTextSize(22);sync.setContentDescription("Refresh releases");
        top.addView(sync,new LinearLayout.LayoutParams(dp(52),dp(52)));root.addView(top);
        space(root,10);
        LinearLayout hero=vertical();hero.setPadding(dp(18),dp(12),dp(18),dp(14));hero.setBackground(shape(CARD,30));
        hero.addView(text("YOUR PERSONAL APP STORE",11,LIME));
        heading=bold(TITLES[tab],34,TEXT);hero.addView(heading);
        summary=text("Your apps. Direct from GitHub.",13,MUTED);hero.addView(summary);root.addView(hero);
        space(root,10);
        EditText search=new EditText(this);search.setSingleLine(true);search.setTextSize(15);search.setTextColor(TEXT);search.setHintTextColor(MUTED);search.setHint("Search apps or package names");
        search.setBackground(shape(RAISED,26));search.setPadding(dp(18),dp(10),dp(18),dp(10));search.setText(query);search.setInputType(android.text.InputType.TYPE_CLASS_TEXT);search.setContentDescription("Search apps");
        root.addView(search,new LinearLayout.LayoutParams(-1,dp(50)));
        search.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int start,int count,int after){}public void onTextChanged(CharSequence s,int start,int before,int count){query=s.toString().toLowerCase(Locale.ROOT);render();}public void afterTextChanged(android.text.Editable e){}});
        LinearLayout operation=horizontal();operation.setPadding(dp(8),dp(6),dp(4),dp(4));
        progress=new CircularProgressIndicator(this);progress.setIndicatorSize(dp(28));progress.setTrackThickness(dp(3));progress.setIndicatorColor(LIME);progress.setTrackColor(RAISED);progress.setVisibility(View.GONE);
        operation.addView(progress,new LinearLayout.LayoutParams(dp(36),dp(36)));
        status=text("Checking GitHub…",12,MUTED);status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);status.setPadding(dp(6),0,0,0);operation.addView(status,new LinearLayout.LayoutParams(0,-2,1));
        root.addView(operation);
        scroll=new ElasticScroll();scroll.setFillViewport(false);scroll.setClipToPadding(false);scroll.setVerticalScrollBarEnabled(false);
        rows=vertical();rows.setPadding(0,dp(4),0,dp(12));scroll.addView(rows,new ScrollView.LayoutParams(-1,-2));
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        dock=horizontal();dock.setPadding(dp(5),dp(5),dp(5),dp(5));dock.setBackground(shape(RAISED,32));dock.setElevation(dp(7));
        for(int i=0;i<tabs.length;i++){final int index=i;tabs[i]=button(NAV[i],()->selectTab(index));tabs[i].setTextSize(13);weight(dock,tabs[i]);}
        LinearLayout.LayoutParams dockParams=new LinearLayout.LayoutParams(-1,-2);dockParams.setMargins(dp(5),dp(3),dp(5),dp(4));root.addView(dock,dockParams);
        drawerPanel=vertical();drawerPanel.setPadding(dp(18),dp(24),dp(18),dp(18));drawerPanel.setBackground(shape(CARD,24));
        DrawerLayout.LayoutParams dl=new DrawerLayout.LayoutParams(Math.min(dp(310),getResources().getDisplayMetrics().widthPixels-dp(48)),-1,GravityCompat.START);
        drawer.addView(drawerPanel,dl);drawer.setScrimColor(0xa0000000);drawer.setDrawerTitle(GravityCompat.START,"Navigation");
        ImageView icon=new ImageView(this);icon.setImageResource(R.drawable.ic_store);drawerPanel.addView(icon,new LinearLayout.LayoutParams(dp(64),dp(64)));
        space(drawerPanel,10);drawerPanel.addView(bold("XppStore",30,TEXT));drawerPanel.addView(text("Your release library",14,MUTED));space(drawerPanel,24);
        for(int i=0;i<NAV.length;i++){final int index=i;full(drawerPanel,button(NAV[i],()->{drawer.closeDrawer(drawerPanel);selectTab(index);}));space(drawerPanel,6);}
        full(drawerPanel,button("Refresh catalog",()->{drawer.closeDrawer(drawerPanel);refresh();}));
        full(drawerPanel,button("Settings",()->{drawer.closeDrawer(drawerPanel);settings();}));
        full(drawerPanel,button("Project on GitHub",()->openUrl("https://github.com/realximanta/xppstore")));
        drawerPanel.addView(new View(this),new LinearLayout.LayoutParams(1,0,1));
        drawerPanel.addView(text("XIMANTA  /  RELEASE CHANNEL",11,LIME));
        setContentView(host);host.requestApplyInsets();updateDock(false);
    }
    void showEntry(){
        entry=vertical();entry.setGravity(Gravity.CENTER);entry.setPadding(dp(24),dp(24),dp(24),dp(24));entry.setBackgroundColor(BG);
        TextView kicker=text("X I M A N T A   /   A P P S",12,LIME);entry.addView(kicker);
        space(entry,24);
        ImageView logo=new ImageView(this);logo.setImageResource(R.drawable.ic_store);entry.addView(logo,new LinearLayout.LayoutParams(dp(108),dp(108)));
        space(entry,20);TextView title=bold("XppStore.",42,TEXT);title.setGravity(Gravity.CENTER);entry.addView(title);
        TextView desc=text("A direct line to your apps.\nDiscover, install and stay up to date.",16,MUTED);desc.setGravity(Gravity.CENTER);entry.addView(desc);
        space(entry,32);
        LinearLayout sliderBox=vertical();sliderBox.setPadding(dp(16),dp(12),dp(16),dp(12));sliderBox.setBackground(shape(RAISED,32));
        TextView prompt=bold("Slide to enter  →",16,LIME);prompt.setGravity(Gravity.CENTER);sliderBox.addView(prompt);
        SeekBar slide=new SeekBar(this);slide.setMax(100);slide.setProgress(0);slide.setProgressTintList(ColorStateList.valueOf(LIME));slide.setThumbTintList(ColorStateList.valueOf(LIME));slide.setProgressBackgroundTintList(ColorStateList.valueOf(CARD));slide.setContentDescription("Slide right to enter XppStore");
        slide.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar s){}
            public void onProgressChanged(SeekBar s,int p,boolean user){if(user&&p>=90)enter();}
            public void onStopTrackingTouch(SeekBar s){if(!entered)s.setProgress(0,true);}
        });
        sliderBox.addView(slide,new LinearLayout.LayoutParams(-1,dp(52)));full(entry,sliderBox);
        space(entry,12);full(entry,button("Enter without sliding",this::enter));
        host.addView(entry,new FrameLayout.LayoutParams(-1,-1));
        drawer.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        if(motion()){logo.setScaleX(.8f);logo.setScaleY(.8f);logo.animate().scaleX(1).scaleY(1).setDuration(450).setInterpolator(new OvershootInterpolator()).start();}
    }
    void enter(){
        if(entered)return;entered=true;
        drawer.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
        LinearLayout overlay=entry;entry=null;
        if(overlay==null)return;
        overlay.setEnabled(false);
        if(motion())overlay.animate().translationY(-dp(70)).alpha(0).setDuration(260).withEndAction(()->host.removeView(overlay)).start();
        else host.removeView(overlay);
    }
    void selectTab(int next){
        if(tab==next)return;tab=next;updateDock(true);render();scroll.scrollTo(0,0);
        if(motion()){rows.animate().cancel();rows.setAlpha(.6f);rows.setTranslationY(dp(12));rows.animate().alpha(1).translationY(0).setDuration(220).start();}
    }
    void updateDock(boolean animate){
        for(int i=0;i<tabs.length;i++){MaterialButton b=tabs[i];boolean selected=i==tab;b.setSelected(selected);b.setBackgroundTintList(ColorStateList.valueOf(selected?LIME:RAISED));b.setTextColor(selected?INK:MUTED);b.setContentDescription(NAV[i]+(selected?", selected":""));
            b.animate().cancel();b.setScaleX(1);b.setScaleY(1);
            if(selected&&animate&&motion()){b.setScaleX(.86f);b.setScaleY(.86f);b.animate().scaleX(1).scaleY(1).setDuration(360).setInterpolator(new OvershootInterpolator(1.5f)).start();}
        }
        heading.setText(TITLES[tab]);
    }
    void render(){
        if(rows==null)return;rows.removeAllViews();int count=0,installedCount=0,updateCount=0;
        for(Store.App a:apps){
            PackageInfo p=store.installed(a);List<Store.Release> history=releases.getOrDefault(a.packageId(),List.of());Store.Release latest=Store.latest(history);
            boolean update=Store.newer(latest,p);if(p!=null)installedCount++;if(update)updateCount++;
            if((tab==1&&p==null)||(tab==2&&!update)||(!a.name().toLowerCase(Locale.ROOT).contains(query)&&!a.packageId().toLowerCase(Locale.ROOT).contains(query)))continue;
            count++;LinearLayout card=vertical();card.setPadding(dp(15),dp(14),dp(15),dp(12));card.setBackground(shape(CARD,26));
            LinearLayout head=horizontal();ImageView appIcon=new ImageView(this);appIcon.setBackground(shape(RAISED,18));appIcon.setPadding(dp(8),dp(8),dp(8),dp(8));
            if(p!=null){try{appIcon.setImageDrawable(getPackageManager().getApplicationIcon(a.packageId()));}catch(PackageManager.NameNotFoundException e){appIcon.setImageResource(R.drawable.ic_store);}}
            else appIcon.setImageResource(R.drawable.ic_store);
            head.addView(appIcon,new LinearLayout.LayoutParams(dp(52),dp(52)));
            LinearLayout names=vertical();names.setPadding(dp(12),0,0,0);names.addView(bold(a.name(),20,TEXT));TextView repo=text(a.repo(),12,MUTED);repo.setMaxLines(1);repo.setEllipsize(android.text.TextUtils.TruncateAt.END);names.addView(repo);
            head.addView(names,new LinearLayout.LayoutParams(0,-2,1));card.addView(head);space(card,10);
            String available=latest==null?"No verified stable APK found":"Latest "+latest.tag();
            TextView state=text((p==null?"Not installed":"Installed "+p.versionName)+"  •  "+available,13,update?LIME:MUTED);card.addView(state);
            if(p!=null&&latest!=null&&Version.compare(latest.tag(),p.versionName)==null)card.addView(text("Version comparison unavailable; inspect APK history.",12,MUTED));
            if(errors.containsKey(a.packageId()))card.addView(text("Cached data • "+errors.get(a.packageId()),12,0xffffc289));
            space(card,9);LinearLayout actions=horizontal();
            if(latest!=null&&(p==null||update))weight(actions,button(p==null?"Install":"Update",true,()->chooseAsset(a,latest)));
            else if(p!=null)weight(actions,button("Open",true,()->launch(a)));
            else if(!history.isEmpty())weight(actions,button("Versions",true,()->versions(a,history)));
            else weight(actions,button("GitHub",true,()->openUrl(a.url())));
            weight(actions,button("Details",()->details(a,p,latest,history)));card.addView(actions);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(10);rows.addView(card,lp);
        }
        summary.setText(tab==0?apps.size()+" apps  •  "+installedCount+" installed":tab==1?installedCount+" installed from your catalog":updateCount+" available updates");
        tabs[2].setText(updateCount>0?"Updates · "+updateCount:"Updates");
        if(count==0){LinearLayout empty=vertical();empty.setPadding(dp(20),dp(24),dp(20),dp(24));empty.setBackground(shape(CARD,24));empty.addView(bold(tab==2&&query.isEmpty()?"You're up to date":"No matching apps",22,TEXT));empty.addView(text(tab==2?"Pull down to check again.":"Try another search or refresh your catalog.",14,MUTED));rows.addView(empty);}
    }
    void launch(Store.App a){Intent launch=getPackageManager().getLaunchIntentForPackage(a.packageId());if(launch!=null)startActivity(launch);else status.setText("No launcher activity.");}
    void openUrl(String url){try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(ActivityNotFoundException e){status.setText("No browser available.");}}
    void operation(String message,int percent){
        status.setText(message);
        if(percent<0){progress.setVisibility(View.GONE);return;}
        boolean indeterminate=percent>100;
        if(progress.isIndeterminate()!=indeterminate){progress.setVisibility(View.GONE);progress.setIndeterminate(indeterminate);}
        progress.setVisibility(View.VISIBLE);
        if(!indeterminate)progress.setProgressCompat(percent,motion());
    }
    void refresh(){
        if(busy)return;busy=true;operation("Refreshing release catalog…",101);
        io.execute(()->{
            Map<String,List<Store.Release>> results=new HashMap<>();Map<String,String> failed=new HashMap<>();
            Set<String> checked=new HashSet<>();
            for(Store.App a:apps){
                try{List<Store.Release> list=checked.add(a.repo())?store.refresh(a):store.cached(a);results.put(a.packageId(),list);}
                catch(Exception e){failed.put(a.packageId(),e.getMessage()==null?"Refresh failed":e.getMessage());}
            }
            runOnUiThread(()->{if(isDestroyed())return;releases.putAll(results);errors.clear();errors.putAll(failed);busy=false;operation(failed.isEmpty()?"Catalog refreshed":"Some repositories could not refresh. Cached results shown.",-1);render();});
        });
    }
    private final class ElasticScroll extends ScrollView {
        float x,y,pull;boolean atTop,drag;
        final int slop=ViewConfiguration.get(MainActivity.this).getScaledTouchSlop();
        ElasticScroll(){super(MainActivity.this);}
        @Override public boolean onInterceptTouchEvent(android.view.MotionEvent e){
            switch(e.getActionMasked()){
                case MotionEvent.ACTION_DOWN: x=e.getX();y=e.getY();atTop=!canScrollVertically(-1);drag=false;break;
                case MotionEvent.ACTION_MOVE:
                    float dy=e.getY()-y;
                    if(atTop&&!busy&&dy>slop&&dy>Math.abs(e.getX()-x)*1.25f){drag=true;getParent().requestDisallowInterceptTouchEvent(true);return true;}break;
                default:break;
            }
            return super.onInterceptTouchEvent(e);
        }
        @Override public boolean onTouchEvent(MotionEvent e){
            if(!drag&&atTop&&!busy&&e.getActionMasked()==MotionEvent.ACTION_MOVE&&e.getY()-y>slop&&e.getY()-y>Math.abs(e.getX()-x)*1.25f)drag=true;
            if(!drag)return super.onTouchEvent(e);
            if(e.getActionMasked()==MotionEvent.ACTION_MOVE){
                pull=Math.min(dp(110),Math.max(0,(e.getY()-y)*.48f));rows.animate().cancel();if(motion())rows.setTranslationY(pull);
                status.setText(pull>=dp(62)?"Release to refresh":"Pull down to refresh");return true;
            }
            if(e.getActionMasked()==MotionEvent.ACTION_UP||e.getActionMasked()==MotionEvent.ACTION_CANCEL){
                boolean trigger=e.getActionMasked()==MotionEvent.ACTION_UP&&pull>=dp(62);
                drag=false;pull=0;getParent().requestDisallowInterceptTouchEvent(false);
                if(motion())rows.animate().translationY(0).setDuration(330).setInterpolator(new OvershootInterpolator()).start();else rows.setTranslationY(0);
                if(trigger)refresh();else status.setText("Ready to refresh");return true;
            }
            return true;
        }
        @Override public boolean performClick(){return super.performClick();}
    }
    private record Sheet(BottomSheetDialog dialog,LinearLayout content){}
    Sheet sheet(String title,String subtitle){
        BottomSheetDialog d=new BottomSheetDialog(this);
        ScrollView sc=new ScrollView(this);sc.setFillViewport(false);
        LinearLayout l=vertical();l.setPadding(dp(22),dp(8),dp(22),dp(26));
        View grip=new View(this);grip.setBackground(shape(MUTED,4));LinearLayout.LayoutParams gp=new LinearLayout.LayoutParams(dp(36),dp(4));gp.gravity=Gravity.CENTER_HORIZONTAL;gp.bottomMargin=dp(18);l.addView(grip,gp);
        l.addView(bold(title,26,TEXT));if(!subtitle.isEmpty())l.addView(text(subtitle,14,MUTED));space(l,16);
        sc.addView(l,new ScrollView.LayoutParams(-1,-2));d.setContentView(sc);
        d.setOnShowListener(v->d.getBehavior().setState(com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_EXPANDED));
        return new Sheet(d,l);
    }
    void details(Store.App a,PackageInfo p,Store.Release latest,List<Store.Release> history){
        Sheet s=sheet(a.name(),a.packageId());LinearLayout l=s.content();
        l.addView(text(p==null?"Not installed":"Installed "+p.versionName+" ("+p.getLongVersionCode()+")",16,TEXT));
        l.addView(text(latest==null?"No verified stable APK":"Latest "+latest.tag(),14,MUTED));space(l,12);
        if(latest!=null&&(p==null||Store.newer(latest,p)))full(l,button(p==null?"Install":"Update",true,()->{s.dialog().dismiss();chooseAsset(a,latest);}));
        if(p!=null)full(l,button("Open app",()->{s.dialog().dismiss();launch(a);}));
        if(!history.isEmpty())full(l,button("Version history · "+history.size(),()->{s.dialog().dismiss();versions(a,history);}));
        full(l,button("View on GitHub",()->openUrl(a.url())));s.dialog().show();
    }
    void versions(Store.App a,List<Store.Release> history){
        Sheet s=sheet("Version history",a.name()+" · "+history.size()+" releases");
        for(Store.Release r:history){full(s.content(),button(r.tag()+(r.preview()?" · prerelease":""),()->{s.dialog().dismiss();releaseNotes(a,r,history);}));space(s.content(),5);}
        s.dialog().show();
    }
    void releaseNotes(Store.App a,Store.Release r,List<Store.Release> history){
        Sheet s=sheet(r.tag(),a.name()+" · Release notes");s.content().addView(text(r.notes().trim().isEmpty()?"No release notes.":r.notes(),14,TEXT));space(s.content(),14);
        full(s.content(),button("Choose APK",true,()->{s.dialog().dismiss();chooseAsset(a,r);}));
        full(s.content(),button("Back to versions",()->{s.dialog().dismiss();versions(a,history);}));s.dialog().show();
    }
    void chooseAsset(Store.App a,Store.Release r){
        if(r.assets().size()==1){confirm(a,r,r.assets().get(0));return;}
        Sheet s=sheet("Choose APK",r.tag());
        for(Store.Asset asset:r.assets()){full(s.content(),button(asset.name()+" · "+String.format(Locale.ROOT,"%.1f MB",asset.size()/1048576.0),()->{s.dialog().dismiss();confirm(a,r,asset);}));space(s.content(),6);}
        s.dialog().show();
    }
    void confirm(Store.App a,Store.Release r,Store.Asset asset){
        if(busy){status.setText("Another operation is running.");return;}
        if(!getPackageManager().canRequestPackageInstalls()){
            status.setText("Allow installs from XppStore, then select the APK again.");
            startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+getPackageName())));return;
        }
        Runnable go=()->download(a,asset);
        if(r.preview()||asset.name().toLowerCase(Locale.ROOT).contains("debug")){
            Sheet s=sheet("Development build",r.tag());
            s.content().addView(text("This APK may use a debug signing key or be unstable.",15,TEXT));space(s.content(),12);
            full(s.content(),button("Continue",true,()->{s.dialog().dismiss();go.run();}));
            full(s.content(),button("Cancel",()->s.dialog().dismiss()));s.dialog().show();
        }else go.run();
    }
    void download(Store.App a,Store.Asset asset){
        if(busy)return;busy=true;operation("Downloading "+a.name()+"…",0);
        io.execute(()->{
            try{Installer.install(this,a,asset,pct->runOnUiThread(()->{if(!isDestroyed())operation("Downloading "+a.name()+" · "+pct+"%",pct);}));
                runOnUiThread(()->{if(isDestroyed())return;busy=false;operation("APK verified; Android is processing the installation.",-1);});
            }catch(Exception e){runOnUiThread(()->{if(isDestroyed())return;busy=false;operation("Install stopped: "+e.getMessage(),-1);});}
        });
    }
    void settings(){
        Sheet s=sheet("Settings","Make XppStore yours");
        Switch updates=new Switch(this);updates.setText("Hourly update checks");updates.setTextColor(TEXT);updates.setMinHeight(dp(56));updates.setChecked(getPreferencesEnabled());
        updates.setOnCheckedChangeListener((v,on)->{getSharedPreferences("settings",0).edit().putBoolean("updates",on).apply();UpdateWorker.schedule(this,on);});full(s.content(),updates);
        Switch slide=new Switch(this);slide.setText("Slide to enter on launch");slide.setTextColor(TEXT);slide.setMinHeight(dp(56));slide.setChecked(getSharedPreferences("settings",0).getBoolean("slide_entry",true));
        slide.setOnCheckedChangeListener((v,on)->getSharedPreferences("settings",0).edit().putBoolean("slide_entry",on).apply());full(s.content(),slide);space(s.content(),12);
        full(s.content(),button("Notification settings",()->{s.dialog().dismiss();
            if(Build.VERSION.SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},19);
            else startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()));
        }));
        full(s.content(),button("Done",true,()->s.dialog().dismiss()));s.dialog().show();
    }
}

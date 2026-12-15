package io.github.daqinshihuang.umusic;

import android.content.Context;
import android.content.ContextWrapper;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import io.github.libxposed.api.XposedInterface;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONObject;

/**
 * Native settings rows built through the host's own {@code Setting.Builder}.
 *
 * <p>Injection hangs on {@code BaseSettingPackage} itself: its constructor and
 * {@code rebuildSetting()} are the only two places where the host fills the row list, and
 * both are declared on the stable base class. Hooking them covers every subclass without
 * naming one, so no obfuscated provider carrier or package class has to be discovered.
 * The drawer is recognised by its own "设置" row, and the module page by the marker bundle
 * it was opened with; every other host page is left untouched.
 */
final class HostSettings {
    private static final String BASE="com.tencent.qqmusic.fragment.morefeatures.settings.base.";
    private static final String ROOT="com.tencent.qqmusic.fragment.morefeatures.";
    private static final String TAG="umusic-settings";
    private static final String ENTRY_TITLE="U音助手设置";
    /** The host row our entry follows; a product string, not an obfuscated name. */
    private static final String SETTINGS_LABEL="设置";
    /** Integer tags keep our rows distinguishable from host rows without string compares. */
    private static final int MARKER=0x55_4D_01;
    private static final int MARKER_BASE=0x55_4D_10;
    private static final int TYPE_CLICKABLE=2;   // TYPE_BUTTON_WITH_ARROW
    private static final int TYPE_SECTION=3;
    private record Row(String key,String title) {}
    private record Group(String title,Row... rows) {}
    private static final Group[] GROUPS={
            new Group("通用",new Row("enabled","U音助手总开关"),new Row("startup_toast","显示启动提示")),
            new Group("播放与设备",new Row("cast_sync","同步设备投放播放状态"),new Row("sound_effects","解锁本地音效"),
                    new Row("disable_lock_screen","关闭 QQ 音乐锁屏"),
                    new Row("player_share_guide","隐藏播放页分享引导"),new Row("player_music_pet","隐藏播放页音乐宠物"),
                    new Row("player_live_guide","隐藏播放页直播引导")),
            new Group("广告与推广",new Row("splash","跳过开屏广告"),new Row("shake","禁止广告摇一摇"),
                    new Row("mask","隐藏广告蒙层"),new Row("player_ads","拦截播放器广告"),
                    new Row("minibar_promo","隐藏迷你播放器音效推广"),new Row("home_promo","隐藏首页运营推广"),
                    new Row("mine","净化我的页广告"),new Row("search_ads","去除搜索页广告"),
                    new Row("comment_ads","屏蔽评论区广告"),
                    new Row("block_comment_banners","屏蔽评论横幅广告"),
                    new Row("block_promotional_push","拦截推广通知"),
                    new Row("audio_ads","拦截电台与长音频广告"),new Row("recognize_ads","拦截听歌识曲广告"),
                    new Row("car_ads","拦截车载推广弹窗"),
                    new Row("hide_vip_weak_reminder","隐藏播放页会员提醒"),
                    new Row("block_promo_dialogs","拦截云端推广弹窗")),
            new Group("界面与入口",new Row("home_search_hint","隐藏首页搜索推荐词"),
                    new Row("search_blank_hint","清空搜索框提示文字"),new Row("search_hot_words","隐藏搜索页热词"),
                    new Row("search_shortcuts","隐藏搜索页快捷入口"),
                    new Row("home_extra_tabs","隐藏首页金币、AI 作歌与刷歌标签"),new Row("home_coin_badge","隐藏首页金币红点"),
                    new Row("coins","去除金币与领现金入口"),new Row("mine_pull_coins","屏蔽我的页下拉金币入口"),
                    new Row("copy_enhance","长按自由复制（评论与专辑简介）"),
                    new Row("home_auto_refresh","禁止首页自动刷新"),
                    new Row("yuanbao","关闭元宝入口"),new Row("more_red_dot","屏蔽更多页小红点")),
            new Group("会员与签到",new Row("local_vip","解锁本地会员"),new Row("vip_popup","去除开通会员弹窗"),
                    new Row("earning_promo","拦截赚会员引导"),new Row("sign_promo","拦截签到福利弹窗"),
                    new Row("auto_sign","自动签到与领奖"))
    };
    private Method setSubtitle;
    private int groupHeaderType=-1,groupFooterType=-1,groupSpacerType=-1;
    private final Entry module;
    private Class<?> baseClass,settingClass,builderClass,switcherClass,pageFragmentClass,minibarClass,eventClass,drawerPackageClass;
    private Field bundleField,contextField,settingsField,providersField;
    private Method newBuilder,build,getTag,getTitle,getType,builderTitle,builderType,builderTag,builderClick,builderSwitcher,setSwitchOn,addSecondFragment;
    private final List<XposedInterface.HookHandle> handles=new ArrayList<>();
    private final List<String> notes=new ArrayList<>();
    private final java.util.Set<String> reportedFailures=java.util.Collections.synchronizedSet(new java.util.HashSet<>());
    private final java.util.Map<Class<?>,Method> argumentsMethods=java.util.Collections.synchronizedMap(new java.util.HashMap<>());
    private static final Method MISSING;
    static{
        try{MISSING=Object.class.getMethod("toString");}catch(NoSuchMethodException e){throw new AssertionError(e);}
    }

    private HostSettings(Entry module){this.module=module;}

    static boolean install(Entry module,ClassLoader cl){
        HostSettings integration=new HostSettings(module);
        try{
            integration.setup(cl);
        }catch(Throwable t){
            module.warning("settings","setup",t);module.note("settings","notes="+integration.notes);
            integration.rollback();Log.e("UMusic","native settings integration unavailable",t);
            return false;
        }
        // Everything below merely improves the page. A missing symbol here must not undo a
        // working entry, which is why it runs after the required hooks are committed.
        try{integration.setupOptional();}catch(Throwable t){module.warning("settings","optional",t);}
        Log.i("UMusic","native settings integration installed: "+integration.notes);
        module.note("settings",integration.notes.toString());
        return true;
    }

    private void setup(ClassLoader cl)throws Exception{
        module.expected("settings");
        baseClass=Class.forName(BASE+"BaseSettingPackage",false,cl);
        settingClass=Class.forName(BASE+"Setting",false,cl);
        builderClass=Class.forName(BASE+"Setting$Builder",false,cl);
        Class<?> eventClass=Class.forName(BASE+"SettingEvent",false,cl);
        this.eventClass=eventClass;
        switcherClass=Class.forName(ROOT+"settings.view.SettingView$d",false,cl);
        pageFragmentClass=Class.forName(ROOT+"SettingFeaturesFragment",false,cl);
        if(!switcherClass.isInterface())throw new IllegalStateException("switcher contract changed");
        bundleField=field(baseClass,"bundle");
        contextField=field(baseClass,"context");
        settingsField=field(baseClass,"settings");
        // Optional: only cleared on the module page so host providers stay inert there.
        try{providersField=field(baseClass,"settingProviders");}catch(Throwable ignored){providersField=null;}
        newBuilder=settingClass.getMethod("builder",Context.class);
        build=builderClass.getMethod("build");
        getTag=settingClass.getMethod("getTag");
        getTitle=settingClass.getMethod("getTitleText");
        getType=settingClass.getMethod("getType");
        setSwitchOn=settingClass.getMethod("setSwitchOn",boolean.class);
        try{setSubtitle=settingClass.getMethod("setSubTitleBelowText",String.class);}
        catch(NoSuchMethodException ignored){}
        try{
            groupHeaderType=settingClass.getField("TYPE_GRUOP_BLANK_HEADER").getInt(null);
            groupFooterType=settingClass.getField("TYPE_GROUP_BLANK_FOOTER").getInt(null);
            groupSpacerType=settingClass.getField("TYPE_BLANK").getInt(null);
        }catch(ReflectiveOperationException ignored){}
        builderTitle=builderClass.getMethod("title",String.class);
        builderType=builderClass.getMethod("type",int.class);
        builderTag=builderClass.getMethod("tag",Object.class);
        builderClick=builderClass.getMethod("click",View.OnClickListener.class);
        builderSwitcher=builderClass.getMethod("switcher",switcherClass);
        switcherClass.getMethod("isSwitchOn");
        switcherClass.getMethod("onSwitchStatusChange",boolean.class);
        Class<?> activity=Class.forName("com.tencent.qqmusic.activity.base.BaseFragmentActivity",false,cl);
        addSecondFragment=activity.getMethod("addSecondFragment",Class.class,Bundle.class);
        // Navigation is only valid from the minibar-capable subclass the host itself checks.
        // Absent on some builds; treat it as optional and fall back to the activity type.
        try{minibarClass=Class.forName("com.tencent.qqmusic.activity.base.BaseFragmentActivityWithMinibar",false,cl);}
        catch(Throwable ignored){minibarClass=null;}
        // The constructor fills settings from the providers; rebuildSetting() refills them on
        // every refresh. Decorating after both keeps the entry alive across rebuilds without
        // ever touching a provider list. The rebuild hook is the one that must exist: the
        // constructor already calls it on current builds, so a changed constructor signature
        // only costs one redundant signal, not the entry.
        drawerPackageClass=scanDrawerPackage(cl);
        notes.add("drawer="+(drawerPackageClass==null?"content-only":drawerPackageClass.getSimpleName()));
        hookRowList(baseClass.getDeclaredMethod("rebuildSetting"),"umusic-settings-rebuild");
        try{hookRowList(baseClass.getDeclaredConstructor(Context.class,eventClass,Bundle.class),"umusic-settings-package");}
        catch(Throwable t){notes.add("ctor:"+t.getClass().getSimpleName());module.debug("settings","constructor hook unavailable");}
        module.installed("settings");
    }

    /** Title handling and page suppression: cosmetic, individually optional. */
    private void setupOptional(){
        try{
            Method title=pageFragmentClass.getDeclaredMethod("initTitleBar",View.class);
            handles.add(module.hook(title).setId("umusic-settings-title")
                    .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE).intercept(c->{
                        Object result=c.proceed();
                        if(markedPage(c.getThisObject()))renameTitle((View)c.getArg(0));
                        return result;
                    }));
        }catch(Throwable t){notes.add("title-hook:"+t.getClass().getSimpleName());module.debug("settings","title hook unavailable");}
        for(String name:new String[]{"initSuperVipBtnConfig","showSimpleModeTip"}){
            try{
                Method m=pageFragmentClass.getDeclaredMethod(name);
                handles.add(module.hook(m).setId("umusic-settings-"+name)
                        .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE).intercept(c->markedPage(c.getThisObject())?null:c.proceed()));
            }catch(Throwable t){notes.add(name+":"+t.getClass().getSimpleName());}
        }
    }

    /**
     * The drawer's package class, discovered from the semantic fragment that owns it.
     *
     * <p>Purely a second signal next to the 设置 row: when the row title cannot be read, a
     * package known to be the drawer still gets the entry at the top instead of losing it.
     */
    private Class<?> scanDrawerPackage(ClassLoader cl){
        try{
            Class<?> fragment=Class.forName(ROOT+"MoreFeaturesFragment",false,cl);
            for(Class<?> c=fragment;c!=null&&c!=Object.class;c=c.getSuperclass()){
                for(Field f:c.getDeclaredFields()){
                    Class<?> t=f.getType();
                    if(!baseClass.isAssignableFrom(t)||t.isInterface()
                            ||java.lang.reflect.Modifier.isAbstract(t.getModifiers()))continue;
                    t.getDeclaredConstructor(Context.class,eventClass,Bundle.class);
                    return t;
                }
            }
        }catch(Throwable t){notes.add("drawer-scan:"+t.getClass().getSimpleName());}
        return null;
    }

    private void hookRowList(java.lang.reflect.Executable target,String id){
        handles.add(module.hook(target).setId(id)
                .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE).intercept(c->{
                    Object result=c.proceed();
                    decorate(c.getThisObject());
                    return result;
                }));
    }

    private static Field field(Class<?> type,String name)throws Exception{Field f=type.getDeclaredField(name);f.setAccessible(true);return f;}

    private boolean markedPage(Object fragment){
        try{
            Method getArguments=argumentsMethods.get(fragment.getClass());
            if(getArguments==null){
                try{getArguments=fragment.getClass().getMethod("getArguments");}
                catch(NoSuchMethodException missing){getArguments=MISSING;}
                argumentsMethods.put(fragment.getClass(),getArguments);
            }
            if(getArguments==MISSING)return false;
            Object b=getArguments.invoke(fragment);
            return b instanceof Bundle&&((Bundle)b).getBoolean(TAG,false);
        }catch(Throwable t){return false;}
    }

    /** True when this package was built with the module's marker bundle. */
    private boolean marked(Object pkg){
        try{Object b=bundleField.get(pkg);return b instanceof Bundle&&((Bundle)b).getBoolean(TAG,false);}
        catch(Throwable t){return false;}
    }

    @SuppressWarnings("unchecked")
    private List<Object> settingsOf(Object pkg)throws Exception{return (List<Object>)settingsField.get(pkg);}

    /**
     * Adds the module's rows to a freshly built host list.
     *
     * <p>The module page replaces the rows outright; the drawer gains exactly one entry after
     * its own 设置 row. Anything else — the host's own settings page included — has no anchor
     * and is deliberately left alone.
     */
    private void decorate(Object pkg){
        try{
            List<Object> settings=settingsOf(pkg);
            if(settings==null)return;
            if(marked(pkg)){renderModulePage(pkg,settings);return;}
            if(settings.isEmpty())return;
            if(containsMarker(settings))return;
            int at=entryPosition(settings);
            if(at<0){
                // No readable 设置 row: only a package known to be the drawer still gets the
                // entry, at the top, so a renamed or resource-bound label cannot hide it.
                if(drawerPackageClass==null||pkg.getClass()!=drawerPackageClass)return;
                at=0;
            }
            Object entry=entrySetting((Context)contextField.get(pkg));
            if(entry==null)return;
            settings.add(at,entry);
            module.note("settings","drawer entry at="+at+" of="+settings.size());
            module.hit("settings");
        }catch(Throwable t){
            // A rebuild happens on every drawer open; repeating the same failure would flood
            // the log and the error field, so each distinct cause is reported once.
            String reason=t.getClass().getSimpleName();
            if(reportedFailures.add(reason))module.warning("settings","decorate",t);
        }
    }

    /** True when one of our rows is already in the list (rebuild-safe). */
    private boolean containsMarker(List<Object> settings)throws Exception{
        for(Object setting:settings){
            if(setting==null)continue;
            Object tag=getTag.invoke(setting);
            if(!(tag instanceof Integer))continue;
            int value=(Integer)tag;
            if(value==MARKER||(value>=MARKER_BASE&&value<MARKER_BASE+0x100))return true;
        }
        return false;
    }

    /** Index right after the host's own settings entry, or -1 when this is not the drawer. */
    private int entryPosition(List<Object> settings)throws Exception{
        for(int i=0;i<settings.size();i++){
            Object setting=settings.get(i);
            if(setting==null)continue;
            Object title=getTitle.invoke(setting);
            Object type=getType.invoke(setting);
            if(type instanceof Integer&&(Integer)type==TYPE_CLICKABLE
                    &&title instanceof String&&SETTINGS_LABEL.equals(title))return i+1;
        }
        return -1;
    }

    /** The entry row: a clickable host Setting carrying our marker tag. */
    private Object entrySetting(Context ctx)throws Exception{
        return buildRow(ctx,ENTRY_TITLE,TYPE_CLICKABLE,MARKER,(View.OnClickListener)v->navigate(v.getContext()),null);
    }

    /** Replaces the marked page's rows with the module's own groups and switches. */
    private void renderModulePage(Object pkg,List<Object> settings)throws Exception{
        if(containsMarker(settings))return;
        Context ctx=(Context)contextField.get(pkg);
        List<Object> rows=moduleSettings(ctx);
        settings.clear();
        settings.addAll(rows);
        // Host providers belong to the host's own page; leaving them would let onCreate() run
        // their side effects against a page that now shows only module rows.
        if(providersField!=null){
            Object providers=providersField.get(pkg);
            if(providers instanceof List)((List<?>)providers).clear();
        }
        module.note("settings","page rows="+rows.size());
        module.hit("settings");
    }

    /** Builds the same title, header, rows and footer sequence as the host settings page. */
    private List<Object> moduleSettings(Context ctx)throws Exception{
        List<Object> rows=new ArrayList<>();
        SharedPreferences prefs=module.preferences(ctx);
        JSONObject report=new JSONObject(module.diagnostics());
        for(Group group:GROUPS){
            addRow(rows,buildRow(ctx,group.title(),TYPE_SECTION,nextTag(rows),null,null));
            addRow(rows,buildRow(ctx,"",groupHeaderType,nextTag(rows),null,null));
            for(Row row:group.rows()){
                String status=status(row.key(),prefs,report);
                Object setting=buildRow(ctx,row.title(),0,nextTag(rows),null,switchProxy(row.key(),prefs));
                if(setting==null)continue;
                if(setSubtitle!=null&&status!=null)setSubtitle.invoke(setting,status);
                setSwitchOn.invoke(setting,isOn(prefs,row.key()));
                rows.add(setting);
                if(setSubtitle==null&&status!=null)
                    addRow(rows,buildRow(ctx,status,TYPE_SECTION,nextTag(rows),null,null));
                if("auto_sign".equals(row.key())){
                    JSONObject tasks=report.optJSONObject("signTasks");
                    if(tasks==null)continue;
                    boolean enabled=prefs.getBoolean("enabled",true)&&prefs.getBoolean(row.key(),Entry.defaultOn(row.key()));
                    for(java.util.Iterator<String> it=tasks.keys();it.hasNext();){
                        String name=it.next();
                        String value=enabled?tasks.optString(name,"未执行"):"未启用";
                        addRow(rows,buildRow(ctx,name+" · "+value,TYPE_SECTION,nextTag(rows),null,null));
                    }
                }
            }
            addRow(rows,buildRow(ctx,"",groupFooterType,nextTag(rows),null,null));
            addRow(rows,buildRow(ctx,"",groupSpacerType,nextTag(rows),null,null));
        }
        return rows;
    }

    private static int nextTag(List<Object> rows){return MARKER_BASE+rows.size();}

    private static void addRow(List<Object> rows,Object row){if(row!=null)rows.add(row);}

    /** One host row, assembled through the host Builder so its own assertions hold. */
    private Object buildRow(Context ctx,String title,int type,Object tag,View.OnClickListener click,Object switcher)throws Exception{
        if(type<0)return null;
        Object b=newBuilder.invoke(null,ctx);
        builderTitle.invoke(b,title);
        builderType.invoke(b,type);
        builderTag.invoke(b,tag);
        if(click!=null)builderClick.invoke(b,click);
        if(switcher!=null)builderSwitcher.invoke(b,switcher);
        return build.invoke(b);
    }

    private String status(String key,SharedPreferences prefs,JSONObject report){
        JSONObject stat=report.optJSONObject(key);
        if(stat==null)return null;
        boolean enabled=prefs.getBoolean("enabled",true)&&isOn(prefs,key);
        if("cast_sync".equals(key))return !enabled?"未启用":
                "compatible".equals(stat.optString("status"))?"宿主适配就绪":"当前版本未适配";
        return StatusText.format(key,stat.optInt("installed"),stat.optInt("expected"),enabled,stat.optLong("hits"),
                report.optString("dailySignResult","未执行"),report.optInt("dailySignStreak"));
    }

    /** New QMHelper-fused switches default off unless the user opts in. */
    private static boolean defaultOn(String key){
        return Entry.defaultOn(key);
    }

    static boolean isOn(SharedPreferences prefs,String key){
        return prefs.getBoolean(key,defaultOn(key));
    }

    /** The switch listener must be on the Builder before build(), as the host asserts it. */
    private Object switchProxy(String key,SharedPreferences prefs){
        return Proxy.newProxyInstance(switcherClass.getClassLoader(),new Class<?>[]{switcherClass},
                (proxy,m,args)->{
                    switch(m.getName()){
                        case "isSwitchOn":return isOn(prefs,key);
                        case "onSwitchStatusChange":
                            prefs.edit().putBoolean(key,(Boolean)args[0]).apply();
                            if("cast_sync".equals(key)||"enabled".equals(key))module.updateCastPreference();
                            module.settingChanged();return null;
                        case "hashCode":return System.identityHashCode(proxy);
                        case "equals":return proxy==args[0];
                        case "toString":return "U音助手 "+key;
                        default:throw new UnsupportedOperationException(m.toString());
                    }
                });
    }

    private void navigate(Context ctx){
        try{
            while(ctx instanceof ContextWrapper&&!(ctx instanceof android.app.Activity)){
                Context next=((ContextWrapper)ctx).getBaseContext();
                if(next==ctx)throw new IllegalStateException("context cycle");
                ctx=next;
            }
            if(!(ctx instanceof android.app.Activity)){
                module.note("settings","nav:no-activity "+(ctx==null?"null":ctx.getClass().getName()));
                return;
            }
            // The host only navigates from a minibar-capable activity (see p1$a.onClick);
            // calling from anything else leaves the fragment stack untouched.
            if(minibarClass!=null&&!minibarClass.isInstance(ctx)){
                module.note("settings","nav:not-minibar "+ctx.getClass().getName());
                return;
            }
            Bundle args=new Bundle();args.putBoolean(TAG,true);
            addSecondFragment.invoke(ctx,pageFragmentClass,args);
            module.note("settings","nav:ok");
        }catch(Throwable t){module.warning("settings","navigate",t);Log.e("UMusic","native settings navigation failed",t);}
    }

    private static void renameTitle(View root){
        if(root instanceof TextView&&"设置".contentEquals(((TextView)root).getText()))((TextView)root).setText(ENTRY_TITLE);
        if(root instanceof ViewGroup){ViewGroup g=(ViewGroup)root;for(int i=0;i<g.getChildCount();i++)renameTitle(g.getChildAt(i));}
    }

    private void rollback(){
        for(int i=handles.size()-1;i>=0;i--)try{handles.get(i).unhook();}catch(Throwable ignored){}
        handles.clear();
    }
}

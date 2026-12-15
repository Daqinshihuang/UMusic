#!/usr/bin/env python3
"""Compile small host contracts through D8 to exercise cloud feature discovery."""
import json
import os
from pathlib import Path
import subprocess
import tempfile

from fetch_host import (
    Dex, EXTRACTION_REVISION, MARKERS, add_feature_roles, current_record, merge_same_apk,
)

ROOT = Path(__file__).resolve().parent.parent
MORE = 'com.tencent.qqmusic.fragment.morefeatures'
SETTING = MORE + '.settings.base.Setting'
VIEW = MORE + '.settings.view.SettingView'
ROTATE = 'com.tencent.qqmusic.business.playercommon.normalplayer.optimized.ad'
NETWORK = 'com.tencent.qqmusicplayerprocess.network'
SOUND = 'com.tencent.qqmusic.activity.soundfx.supersound.rights'

with tempfile.TemporaryDirectory(prefix='umusic-hostdb-') as temp:
    work = Path(temp)

    def source(name, body):
        package, simple = name.rsplit('.', 1)
        path = work / (name.replace('.', '/') + '.java')
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(f'package {package}; public class {simple} {{ {body} }}')

    source('androidx.recyclerview.widget.RecyclerView', 'public static class ViewHolder {}')
    source('android.widget.ImageView', 'public void setVisibility(int v) {} public int getVisibility(){return 0;}')
    source(SETTING, 'public boolean isShowRedDot(){return true;}')
    source(VIEW, f'android.widget.ImageView renamedDot = new android.widget.ImageView(); public void setSetting({SETTING} s){{}} '
           f'public void redraw(){{boolean show=new {SETTING}().isShowRedDot(); renamedDot.setVisibility(show?0:8); System.out.println(renamedDot.getVisibility());}}')
    source(MORE + '.MoreFeaturesFragment', '')
    source(MORE + '.RenamedDrawer', f'''
        public RenamedDrawer(MoreFeaturesFragment owner) {{}}
        public static class RenamedRow extends androidx.recyclerview.widget.RecyclerView.ViewHolder {{
            public {VIEW} renamedView = new {VIEW}();
        }}
        public void onBindViewHolder(androidx.recyclerview.widget.RecyclerView.ViewHolder row, int position) {{
            if (row instanceof RenamedRow) ((RenamedRow)row).renamedView.setSetting(new {SETTING}());
        }}''')
    source(MORE + '.GenericSettingsAdapter', f'''
        public static class OtherRow extends androidx.recyclerview.widget.RecyclerView.ViewHolder {{
            public {VIEW} other = new {VIEW}();
        }}
        public void onBindViewHolder(androidx.recyclerview.widget.RecyclerView.ViewHolder row, int position) {{
            if (row instanceof OtherRow) ((OtherRow)row).other.setSetting(new {SETTING}());
        }}''')
    source(NETWORK + '.RenamedRequest', '')
    source('rx.Observable', '')
    source('io.reactivex.Single', 'public Object blockingGet(){return null;}')
    source(SOUND + '.Result', '')
    source(SOUND + '.SoundEffectRightsManager', '''
        public rx.Observable movedAsync(int effect, int id) {
            System.out.println("[openEffect] SVip"); return null;
        }
        public Result movedSync(int effect, int id) {
            return (Result)new io.reactivex.Single().blockingGet();
        }''')
    source(ROTATE + '.RenamedManager', f'''
        public static rx.Observable moved({NETWORK}.RenamedRequest request) {{
            System.out.println("requestAdvertising, network not available"); return null;
        }}
        public static rx.Observable unrelated(int value) {{
            System.out.println("requestAdvertising, network not available"); return null;
        }}''')
    # P1 anchors: push notifications, the player membership nudge, cloud promos and the CGI
    # response parser. The marker literals and signatures mirror what the host logs contain.
    source('android.content.Context', '')
    source('android.app.Notification', '')
    source('android.view.View', '')
    source('org.json.JSONObject', '')
    source('kotlin.Unit', '')
    source('com.tme.qqmusic.knative.data.KuiklyRouterInfo', '')
    source('com.tencent.qqmusic.business.ad.freemode.push.RenamedAllSongs', '''
        public void allSongs() { System.out.println("AllSongsFreeTIPS is empty"); }''')
    source('com.tencent.qqmusic.business.ad.freemode.push.RenamedFreeMode', '''
        public void freeMode() { System.out.println("TIPS is empty"); }''')
    source('com.tencent.qqmusic.business.ad.carAd.RenamedCarPush', '''
        public void carPush(android.content.Context context, android.app.Notification notification) {
            System.out.println("null cannot be cast to non-null type android.app.NotificationManager");
        }''')
    source('com.tencent.qqmusic.business.ad.freemode.RenamedWeak', '''
        public void weak(android.content.Context context, String scene, android.view.View a,
                         android.view.View b, android.view.View c, android.view.View d,
                         com.tme.qqmusic.knative.data.KuiklyRouterInfo router) {
            System.out.println("[showDialogIfReady] show dialog, renderType=" + scene);
        }''')
    source('com.tencent.qqmusic.business.ad.freemode.RenamedFreeDialog', '''
        public void show(android.content.Context context, String scene, int delay) {
            System.out.println("[showAdVipBlockDialog]scene:" + scene);
        }''')
    source('com.tencent.qqmusic.business.ad.freemode.RenamedRoute', '''
        public void open(android.content.Context context, String url) {
            System.out.println("goFragmentOrScheme jumpUrl:" + url);
        }''')
    source('com.tencent.qqmusic.business.ad.freemode.RenamedGreen', '''
        public void request() {
            System.out.println("[showAdGreenVipOpenDialog] set needStopPlayingBlockDialog = true");
        }
        public static kotlin.Unit reset(int queue) {
            System.out.println("[showAdGreenVipOpenDialog] onError, reset needStopPlayingBlockDialog = false");
            return null;
        }''')
    source('com.tencent.qqmusic.cgi.RenamedParser', '''
        public void parseModuleItem(int type, String path, org.json.JSONObject body) {
            System.out.println("[parseModuleItem] " + path);
        }
        public void wrongShape(int type, String path) {
            System.out.println("[parseModuleItem] " + path);
        }''')
    classes = work / 'classes'
    classes.mkdir()
    subprocess.run(['javac', '-d', str(classes), *map(str, work.rglob('*.java'))], check=True)
    dependencies = Path(os.environ.get('DL', ROOT / '.tools'))
    subprocess.run(['java', '-cp', str(dependencies / 'r8.jar'), 'com.android.tools.r8.D8',
                    '--min-api', '28', '--output', str(work), *map(str, sorted(classes.rglob('*.class')))], check=True)
    dex = Dex((work / 'classes.dex').read_bytes())
    candidates = {}
    dex.scan(dex.wanted_strings({marker for _, marker, _ in MARKERS}), candidates)
    record = {'hooks': {}}
    add_feature_roles(record, candidates, [])
    assert record['hooks'] == {
        'more.red_dot_bind': f'{MORE}.RenamedDrawer#onBindViewHolder(androidx.recyclerview.widget.RecyclerView$ViewHolder,int)',
        'more.red_dot_row': f'{MORE}.RenamedDrawer$RenamedRow#renamedView',
        'more.red_dot_view': f'{VIEW}#renamedDot',
        'player.rotate_request': f'{ROTATE}.RenamedManager#moved({NETWORK}.RenamedRequest)',
        'sound.rights_async': f'{SOUND}.SoundEffectRightsManager#movedAsync(int,int)',
        'sound.rights_sync': f'{SOUND}.SoundEffectRightsManager#movedSync(int,int)',
        'push.all_songs': 'com.tencent.qqmusic.business.ad.freemode.push.RenamedAllSongs#allSongs()',
        'push.free_mode': 'com.tencent.qqmusic.business.ad.freemode.push.RenamedFreeMode#freeMode()',
        'push.car_ad': 'com.tencent.qqmusic.business.ad.carAd.RenamedCarPush#carPush(android.content.Context,android.app.Notification)',
        'vip.weak_reminder': 'com.tencent.qqmusic.business.ad.freemode.RenamedWeak#weak(android.content.Context,java.lang.String,'
                             'android.view.View,android.view.View,android.view.View,android.view.View,'
                             'com.tme.qqmusic.knative.data.KuiklyRouterInfo)',
        'ad.free_listen_dialog': 'com.tencent.qqmusic.business.ad.freemode.RenamedFreeDialog#show(android.content.Context,java.lang.String,int)',
        'ad.free_listen_route': 'com.tencent.qqmusic.business.ad.freemode.RenamedRoute#open(android.content.Context,java.lang.String)',
        'ad.green_trial_dialog': 'com.tencent.qqmusic.business.ad.freemode.RenamedGreen#request()',
        'ad.green_trial_reset': 'com.tencent.qqmusic.business.ad.freemode.RenamedGreen#reset(int)',
        'cgi.response': 'com.tencent.qqmusic.cgi.RenamedParser#parseModuleItem(int,java.lang.String,org.json.JSONObject)',
    }, record
    candidates['more.red_dot_view'].add(f'{VIEW}#otherDot')
    ambiguous = {'hooks': {}}
    add_feature_roles(ambiguous, candidates, [])
    assert not any(role.startswith('more.red_dot_') for role in ambiguous['hooks']), ambiguous

    previous = json.loads((ROOT / 'hostdb/21.0.6.8.json').read_text())
    upgraded = {'versionName': previous['versionName'], 'apk': dict(previous['apk']), 'hooks': {}}
    merge_same_apk(upgraded, previous)
    assert upgraded['hooks'] == previous['hooks'] and upgraded['versionCode'] == 7808
    md5 = previous['apk']['md5']
    assert not current_record(upgraded, previous['versionName'], md5)
    upgraded['extractionRevision'] = EXTRACTION_REVISION
    assert current_record(upgraded, previous['versionName'], md5.lower())
    upgraded['apk']['md5'] = '0' * 32
    upgraded['hooks'].clear()
    merge_same_apk(upgraded, previous)
    assert not upgraded['hooks'] and not current_record(upgraded, previous['versionName'], md5)
print('PASS: renamed DEX roles, drawer scope, ambiguous field rejection, same-APK backfill and revision gate')

from axml_base import Builder,TYPE_STRING
from pathlib import Path
import sys,json
PACKAGE='io.github.daqinshihuang.umusic'
release=json.loads((Path(__file__).resolve().parents[1]/'release.json').read_text())
b=Builder()
b.open('manifest',[(0xffffffff,b.pool.get('package'),b.pool.get(PACKAGE),TYPE_STRING,b.pool.get(PACKAGE)),b._attr('versionCode',release['version_code'],is_string=False),b._attr('versionName',release['version_name'])])
b.simple('uses-sdk',[b._attr('minSdkVersion',26,is_string=False),b._attr('targetSdkVersion',34,is_string=False)])
b.open('queries')
b.simple('package',[b._attr('name','com.tencent.qqmusic')]);b.close()
b.open('application',[b._attr('label','U音助手'),b.ref('icon',0x7f030000),b._attr('allowBackup',False,is_string=False),b._attr('forceQueryable',True,is_string=False)])
for name,value in [('xposedmodule','true'),('xposeddescription','U音助手：QQ音乐净化、广告整理、本地会员、自动签到与入口整理'),('xposedminversion','82')]:
 b.simple('meta-data',[b._attr('name',name),b._attr('value',value)])
b.simple('meta-data',[b._attr('name','xposedscope'),b.ref('resource',0x7f010000)])
# Launcher console: log pages, version and update entry. The module remains a pure
# injection module for QQ Music; this Activity only reads the module's own log files.
b.open('activity',[b._attr('name',PACKAGE+'.SettingsActivity'),b._attr('label','U音助手'),b._attr('exported',True,is_string=False)])
b.open('intent-filter')
b.simple('action',[b._attr('name','android.intent.action.MAIN')])
b.simple('category',[b._attr('name','android.intent.category.LAUNCHER')])
b.close();b.close()
# Receives log lines from the hooked host process. Writes are restricted in code to this
# package and com.tencent.qqmusic.
b.simple('provider',[b._attr('name',PACKAGE+'.LogProvider'),b._attr('authorities','io.github.daqinshihuang.umusic.logs'),b._attr('exported',True,is_string=False)])
b.close();b.close()
Path(sys.argv[1]).write_bytes(b.build(PACKAGE))

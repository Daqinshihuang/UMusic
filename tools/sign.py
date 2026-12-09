#!/usr/bin/env python3
"""Sign using a persistent private key in CI, or the tool's test key locally."""
import os,pathlib,subprocess,sys
args=['java','-jar',str(pathlib.Path(os.environ.get('DL','.tools'))/'signer.jar'),'--allowResign','--skipZipAlign','-a',sys.argv[1],'-o',sys.argv[2]]
key=os.environ.get('SIGNING_KEYSTORE')
if os.environ.get('CI') and not key:raise SystemExit('CI requires SIGNING_KEYSTORE')
if key:
    store_pass=os.environ['SIGNING_PASSWORD']
    args+=['--ks',key,'--ksAlias',os.environ.get('SIGNING_KEY_ALIAS') or 'release','--ksPass',store_pass,'--ksKeyPass',os.environ.get('SIGNING_KEY_PASSWORD') or store_pass]
p=subprocess.run(args,stdout=subprocess.PIPE,stderr=subprocess.STDOUT)
if p.returncode:raise SystemExit('APK signing failed; diagnostic output suppressed to protect signing secrets')
print('APK signing succeeded')

"""Encrypted files for the panel op {"recv":N} (see panel.mjs). python3 panel-send.py <remote> <local file>=<server path> ...
Text configs (.yml, .json, .properties) are written as text, everything else is uploaded."""
import sys, os, json, gzip, base64, hashlib, subprocess, time
from cryptography.hazmat.primitives import hashes, serialization
from cryptography.hazmat.primitives.asymmetric import padding
from cryptography.hazmat.primitives.ciphers.aead import AESGCM
remote, pairs = sys.argv[1], [a.split('=', 1) for a in sys.argv[2:]]
git = lambda *a, i=None: subprocess.run(['git', *a], input=i, capture_output=True, check=True).stdout
old = subprocess.run(['git', 'ls-remote', remote, 'refs/heads/xfer-key'], capture_output=True).stdout
print('waiting for a new key', flush=True)
for _ in range(100):
    now = subprocess.run(['git', 'ls-remote', remote, 'refs/heads/xfer-key'], capture_output=True).stdout
    if now and now != old: break
    time.sleep(3)
else: sys.exit('no key')
git('fetch', '-q', remote, 'xfer-key'); pem = git('show', 'FETCH_HEAD:key.pem'); kid = hashlib.sha256(pem).hexdigest()[:16]
files = [{'dir': os.path.dirname(t), 'name': os.path.basename(t), 'text': t.endswith(('.yml', '.json', '.properties')), 'data': base64.b64encode(open(f, 'rb').read()).decode()} for f, t in pairs]
key, iv = AESGCM.generate_key(256), os.urandom(12)
blob = serialization.load_pem_public_key(pem).encrypt(key, padding.OAEP(padding.MGF1(hashes.SHA256()), hashes.SHA256(), None)) + iv + AESGCM(key).encrypt(iv, gzip.compress(json.dumps(files).encode()), kid.encode())
tree = git('mktree', i=b'100644 blob ' + git('hash-object', '-w', '--stdin', i=blob).strip() + b'\tdata.bin\n').strip().decode()
commit = git('commit-tree', tree, '-m', 'data ' + kid).strip().decode()
git('push', '-q', '-f', remote, commit + ':refs/heads/xfer-data'); print('sent', kid, len(blob), 'bytes')

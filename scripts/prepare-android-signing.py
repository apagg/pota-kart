"""Install the private Actions secret into runner temp; never artifact this directory."""
import base64, hashlib, json, os, pathlib, subprocess
secret = json.loads(os.environ['POTA_ANDROID_SIGNING'])
assert set(secret) == {'keystore', 'storePassword', 'keyPassword', 'alias'}
for value in secret.values():
    assert isinstance(value, str) and value and '\n' not in value and '\r' not in value
    print('::add-mask::' + value, flush=True)
directory = pathlib.Path(os.environ['RUNNER_TEMP']) / 'pota-signing'
directory.mkdir(mode=0o700, exist_ok=True)
key = directory / 'pota-kart.p12'
key.write_bytes(base64.b64decode(secret['keystore'], validate=True))
key.chmod(0o600)
env = dict(os.environ, POTA_STORE_PASSWORD=secret['storePassword'])
certificate = subprocess.check_output(['keytool', '-exportcert', '-keystore', str(key), '-storepass:env', 'POTA_STORE_PASSWORD', '-alias', secret['alias']], env=env, stderr=subprocess.DEVNULL)
expected = pathlib.Path('android-prototype/signing-certificate.sha256').read_text().strip()
assert hashlib.sha256(certificate).hexdigest() == expected, 'Unexpected signing certificate'
with open(os.environ['GITHUB_ENV'], 'a') as out:
    for name, value in {'POTA_KEYSTORE': str(key), 'POTA_STORE_PASSWORD': secret['storePassword'], 'POTA_KEY_PASSWORD': secret['keyPassword'], 'POTA_KEY_ALIAS': secret['alias']}.items():
        out.write(name + '=' + value + '\n')
print('Permanent signing certificate verified')

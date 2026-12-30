# SERVER-SIDE ONLY: never package the secret in the Android application.
import hashlib, hmac, os, sys
secret = os.environ['SHREE_ACTIVATION_SECRET'].encode()
device, plan = sys.argv[1:3]
print(hmac.new(secret, f'{device}:{plan}'.encode(), hashlib.sha256).hexdigest().upper())

import base64
from pathlib import Path

MOBILE_ROOT = Path(__file__).resolve().parent
REPO_ROOT = MOBILE_ROOT.parents[1]

with open(REPO_ROOT / 'caspian-extensions' / 'core' / 'developer.png', 'rb') as f:
    b64 = base64.b64encode(f.read()).decode('utf-8')

data_uri = f"data:image/png;base64,{b64}"

with open(MOBILE_ROOT / 'assets' / 'dev_avatar.txt', 'w') as out:
    out.write(data_uri)

print(f"Successfully generated dev avatar Data URI! Length: {len(data_uri)}")

import base64
from pathlib import Path

MOBILE_ROOT = Path(__file__).resolve().parent
REPO_ROOT = MOBILE_ROOT.parents[1]

def get_b64(path):
    with open(path, 'rb') as f:
        return 'data:image/png;base64,' + base64.b64encode(f.read()).decode('utf-8')

gpt_b64 = get_b64(MOBILE_ROOT / 'icon images' / 'chatgpt-icon.png')
gemini_b64 = get_b64(MOBILE_ROOT / 'icon images' / 'google-gemini-icon.png')
google_b64 = get_b64(MOBILE_ROOT / 'icon images' / 'google.png')
youtube_b64 = get_b64(MOBILE_ROOT / 'icon images' / 'youtube2.png')

# Write to mobile track (and legacy beta-a if present)
paths = [
    MOBILE_ROOT / 'assets' / 'site_icons.py',
    REPO_ROOT / 'caspian-apks' / 'legacy' / 'beta-a' / 'assets' / 'site_icons.py',
]

for p in paths:
    with open(p, 'w') as f:
        f.write(f"GPT_ICON_B64 = '{gpt_b64}'\n")
        f.write(f"GEMINI_ICON_B64 = '{gemini_b64}'\n")
        f.write(f"GOOGLE_ICON_B64 = '{google_b64}'\n")
        f.write(f"YOUTUBE_ICON_B64 = '{youtube_b64}'\n")

print("Successfully encoded site icons for both tracks!")

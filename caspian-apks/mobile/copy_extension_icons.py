import os
import shutil
from pathlib import Path

MOBILE_ROOT = Path(__file__).resolve().parent
REPO_ROOT = MOBILE_ROOT.parents[1]
src_icon = str(REPO_ROOT / 'caspian-extensions' / 'core' / 'icon128.png')
res_dir = str(MOBILE_ROOT / 'app' / 'src' / 'main' / 'res')

dirs = ['mipmap-mdpi', 'mipmap-hdpi', 'mipmap-xhdpi', 'mipmap-xxhdpi', 'mipmap-xxxhdpi']

for folder in dirs:
    target_folder = os.path.join(res_dir, folder)
    os.makedirs(target_folder, exist_ok=True)
    
    launcher_path = os.path.join(target_folder, 'ic_launcher.png')
    round_path = os.path.join(target_folder, 'ic_launcher_round.png')
    
    shutil.copyfile(src_icon, launcher_path)
    shutil.copyfile(src_icon, round_path)

print("Successfully copied official Caspian extension icon (Image 4) to all Android mipmap directories!")

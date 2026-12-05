import os
import re
import sys

REQUIRED_CONTROL_MODULES = [
    'control/bridgeClient.js',
    'control/engine.js',
    'control/tabs.js',
    'control/waveguard.js',
    'control/casks.js',
    'control/updater.js',
]


def is_external_ref(ref: str) -> bool:
    lower = ref.strip().lower()
    return (
        not lower
        or lower.startswith('http://')
        or lower.startswith('https://')
        or lower.startswith('data:')
        or lower.startswith('//')
    )


def validate_control_assets(flow_dir: str) -> list[str]:
    errors: list[str] = []
    assets_dir = os.path.join(flow_dir, 'app', 'src', 'main', 'assets')
    html_path = os.path.join(assets_dir, 'browser_control.html')

    if not os.path.isfile(html_path):
        return [f'Missing browser_control.html at {html_path}']

    with open(html_path, 'r', encoding='utf-8') as f:
        html = f.read()

    script_srcs = re.findall(r'<script\b[^>]*\bsrc=["\']([^"\']+)["\']', html, flags=re.IGNORECASE)
    link_hrefs = re.findall(r'<link\b[^>]*\bhref=["\']([^"\']+)["\']', html, flags=re.IGNORECASE)

    local_refs = [ref for ref in (script_srcs + link_hrefs) if not is_external_ref(ref)]
    for rel_ref in local_refs:
        clean_rel = rel_ref.split('?', 1)[0].split('#', 1)[0]
        target = os.path.normpath(os.path.join(assets_dir, clean_rel))
        if not os.path.isfile(target):
            errors.append(f'Missing referenced local asset: {rel_ref}')
        elif os.path.getsize(target) == 0:
            errors.append(f'Empty referenced local asset: {rel_ref}')

    # Verify required control/*.js modules appear in dependency order before browser_control.js
    last_idx = -1
    for mod in REQUIRED_CONTROL_MODULES:
        if mod not in script_srcs:
            errors.append(f'Missing required control module <script> tag: {mod}')
            continue
        idx = script_srcs.index(mod)
        if idx < last_idx:
            errors.append(f'Out-of-order control module <script> tag: {mod}')
        last_idx = idx

    if 'browser_control.js' not in script_srcs:
        errors.append('Missing browser_control.js <script> tag in browser_control.html')
    elif last_idx > script_srcs.index('browser_control.js'):
        errors.append('control/*.js modules must be loaded before browser_control.js')

    # Verify no hardcoded version literals remain in brand tag or updater card sub
    brand_match = re.search(r'<span\s+class="sheet-brand-tag">([^<]*)</span>', html)
    if not brand_match:
        errors.append('Missing .sheet-brand-tag element in browser_control.html')
    elif re.search(r'V\d+\.\d+\.\d+', brand_match.group(1)):
        errors.append(f'Hardcoded version found in .sheet-brand-tag: {brand_match.group(1)}')

    sub_match = re.search(r'<div\s+id="updater-status-sub"[^>]*>([^<]+)', html)
    if not sub_match:
        errors.append('Missing #updater-status-sub element in browser_control.html')
    elif re.search(r'Current:\s*V\d+\.\d+\.\d+', sub_match.group(1)):
        errors.append(f'Hardcoded version found in #updater-status-sub: {sub_match.group(1)}')

    return errors


def main() -> int:
    flow_dir = os.path.dirname(os.path.abspath(__file__))
    errors = validate_control_assets(flow_dir)
    if errors:
        for err in errors:
            print(f'ERROR: {err}', file=sys.stderr)
        return 1

    print(
        f'Validated browser_control.html and {len(REQUIRED_CONTROL_MODULES)} control/*.js modules '
        '(zero missing/empty assets, zero hardcoded version literals).'
    )
    return 0


if __name__ == '__main__':
    sys.exit(main())

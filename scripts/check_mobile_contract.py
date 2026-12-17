#!/usr/bin/env python3
"""Validate the AP-0054 design artifacts. Does not test a running backend."""
import argparse
import hashlib
import json
from pathlib import Path
import re
import subprocess
import sys
import uuid

ROOT = Path(__file__).resolve().parents[1]
DOC = ROOT / 'docs/mobile-contract'


def read(name):
    return json.loads((DOC / name).read_text())


def require(ok, message):
    if not ok:
        raise ValueError(message)


def validate(value, schema, schemas):
    if '$ref' in schema:
        return validate(value, schemas[schema['$ref'].split('/')[-1]], schemas)
    for part in schema.get('allOf', []):
        validate(value, part, schemas)
    kind = schema.get('type')
    if kind:
        kinds = kind if isinstance(kind, list) else [kind]
        actual = ('null' if value is None else 'boolean' if isinstance(value, bool)
                  else 'integer' if isinstance(value, int) else 'number' if isinstance(value, float)
                  else 'string' if isinstance(value, str) else 'array' if isinstance(value, list)
                  else 'object' if isinstance(value, dict) else 'invalid')
        require(actual in kinds or actual == 'integer' and 'number' in kinds, f'type {actual} != {kind}')
    if 'enum' in schema:
        require(value in schema['enum'], 'enum mismatch')
    if 'const' in schema:
        require(value == schema['const'], 'const mismatch')
    if isinstance(value, dict):
        require(set(schema.get('required', [])) <= set(value), 'missing required fields')
        props = schema.get('properties', {})
        if schema.get('additionalProperties') is False:
            require(set(value) <= set(props), 'unknown property')
        for key, field in value.items():
            if key in props:
                validate(field, props[key], schemas)
    if isinstance(value, list):
        require(len(value) <= schema.get('maxItems', sys.maxsize), 'too many items')
        for field in value:
            validate(field, schema.get('items', {}), schemas)
    if isinstance(value, str):
        require(len(value) <= schema.get('maxLength', sys.maxsize), 'too long')
        if 'pattern' in schema:
            require(re.fullmatch(schema['pattern'], value) is not None, 'pattern mismatch')
        if schema.get('format') == 'uuid':
            uuid.UUID(value)
        if schema.get('description', '').startswith('Exact nonnegative'):
            require(int(value) <= 9223372036854775807, 'int64 overflow')
    if isinstance(value, (int, float)) and not isinstance(value, bool):
        require(value >= schema.get('minimum', -float('inf')), 'below minimum')
        require(value <= schema.get('maximum', float('inf')), 'above maximum')


def scan(mobile):
    calls = {}
    routes = {}
    for folder in ['app', 'hooks', 'providers', 'components', 'lib']:
        for path in (mobile / folder).rglob('*'):
            if path.suffix not in ['.ts', '.tsx']:
                continue
            text = path.read_text()
            found = list(re.finditer(r'\bapi\.([A-Za-z_]\w*(?:\.[A-Za-z_]\w*)+)', text))
            if folder == 'app':
                routes[str(path.relative_to(mobile))] = sorted({m.group(1) for m in found})
            if not re.search(r'import.*\bapi\b.*_generated/api', text):
                continue
            for match in found:
                calls.setdefault(match.group(1), []).append({
                    'file': str(path.relative_to(mobile)),
                    'line': text.count('\n', 0, match.start()) + 1,
                })
    return calls, routes


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--mobile-root', type=Path)
    args = parser.parse_args()
    inventory, routes, spec = read('operations.json'), read('routes.json'), read('openapi.json')
    schemas = spec['components']['schemas']
    require(spec['openapi'] == '3.1.0', 'unexpected OpenAPI version')
    ops = inventory['operations']
    require(len({r['sourceOperation'] for r in ops}) == len(ops), 'duplicate source operation')
    for row in ops:
        target = spec['paths'][row['path']][row['method']]
        require(row['sourceOperation'] in target['x-source-operations'], 'unmapped operation')
        require(row['response'] in schemas, 'missing response schema')
        require(row['body'] is None or row['body'] in schemas, 'missing body schema')
        for field in ['actor', 'ticket', 'sourceArguments', 'callSites', 'empty', 'loading', 'errors', 'errorHandling']:
            require(bool(row[field]), f'missing {field}')
        require(list((ROOT / '.architecture-backlog/tickets').glob(row['ticket'] + '-*.md')), 'missing owning task')
    # Resolve every local OpenAPI reference and verify path parameter declarations/security/error contracts.
    def walk(value):
        if isinstance(value, dict):
            if '$ref' in value:
                ref = value['$ref']
                require(ref.startswith('#/components/'), 'external/unsupported reference')
                target = spec
                for key in ref[2:].split('/'):
                    require(key in target, 'broken local reference')
                    target = target[key]
            for child in value.values():
                walk(child)
        elif isinstance(value, list):
            for child in value:
                walk(child)
    walk(spec)
    count = 0
    for path, methods in spec['paths'].items():
        for method, operation in methods.items():
            count += 1
            profile_implemented = (path, method) in {('/api/v1/mobile/me', 'get'), ('/api/v1/mobile/me/profile', 'patch'), ('/api/v1/mobile/me/language', 'patch')}
            store_implemented = path in {'/api/v1/mobile/me/store', '/api/v1/mobile/stores/{sellerPublicId}'}
            expected_status = ('IMPLEMENTED_AP0058_OPT_IN' if store_implemented else
                               'IMPLEMENTED_AP0057_OPT_IN' if profile_implemented else
                               'IMPLEMENTED_AP0056_OPT_IN' if path == '/auth/mobile/exchange' else 'TARGET_ONLY')
            require(operation['x-implementation'] == expected_status, 'incorrect implementation status')
            require(bool(operation['security']), 'missing security')
            expected = set(re.findall(r'\{(\w+)\}', path))
            actual = {p['name'] for p in operation.get('parameters', []) if p['in'] == 'path' and p.get('required')}
            require(expected == actual, 'path parameters missing')
            require('401' in operation['responses'] and '500' in operation['responses'], 'missing safe error contract')
    for case in read('examples.json')['schemaCases']:
        valid = True
        try:
            validate(case['value'], schemas[case['schema']], schemas)
        except (ValueError, TypeError, KeyError):
            valid = False
        require(valid == case['valid'], 'schema fixture: ' + case['name'])
    for case in read('examples.json')['commissionCases']:
        actual = (int(case['amountMinor']) * 500 + 5000) // 10000
        require(str(actual) == case['commissionMinor'], 'commission rounding mismatch')
    for case in read('examples.json')['lifecycleCases']:
        require(case['allocationStatus'] != 'CLOSED' or not case['discoverable'], 'closed request discoverable')
        require(case['completed'] == (case['buyerConfirmed'] and case['sellerConfirmed']), 'premature completion')
        require(case['captured'] == case['completed'], 'capture not aligned with completion')
    if args.mobile_root:
        mobile = args.mobile_root.resolve()
        sha = subprocess.check_output(['git', '-C', str(mobile), 'rev-parse', 'HEAD'], text=True).strip()
        require(sha == inventory['sourceRevision'] == routes['sourceRevision'], 'mobile SHA changed; regenerate/refine contract')
        require(not subprocess.check_output(['git', '-C', str(mobile), 'status', '--porcelain'], text=True).strip(), 'mobile source is dirty')
        found, found_routes = scan(mobile)
        excluded = {r['operation'] for r in inventory['excluded']}
        require(set(found) == {r['sourceOperation'] for r in ops} | excluded, 'active/dormant coverage drift')
        for row in ops:
            require(found[row['sourceOperation']] == row['callSites'], 'source callsite drift')
            text = (mobile / row['sourceFile']).read_text()
            require(text.splitlines()[row['sourceLine'] - 1].startswith('export const '), 'source definition drift')
            function = row['sourceOperation'].split('.')[-1]
            match = re.search(r'export const ' + function + r'\s*=.*?(?=\nexport (?:const|async)|\Z)', text, re.S)
            require(match is not None, 'source function missing')
            segment = match.group(0)
            observed = re.sub(r'\s+', ' ', segment[segment.find('args:'):segment.find('handler:')].strip())
            require(observed == row['sourceArguments'], 'source input drift')
        require(found_routes == {r['file']: r['calls'] for r in routes['routes']}, 'route coverage drift')
    baseline_file = DOC / 'baseline.json'
    if baseline_file.exists():
        baseline = read('baseline.json')
        base = baseline['backendMain']
        require(subprocess.run(['git', '-C', str(ROOT), 'merge-base', '--is-ancestor', base, 'HEAD'], capture_output=True).returncode == 0, 'feature not based on selected main')
        for evidence in baseline['sourceEvidence']:
            data = subprocess.check_output(['git', '-C', str(ROOT), 'show', base + ':' + evidence['path']])
            require(hashlib.sha256(data).hexdigest() == evidence['sha256'], 'baseline source hash mismatch')
        changed = subprocess.check_output(['git', '-C', str(ROOT), 'diff', base, baseline['contractCommit'], '--name-only', '--', *baseline['runtimeScope']], text=True)
        require(not changed.strip(), 'historical F14 contract commit changed runtime')
        unavailable = 0
        for work in baseline['otherWork']:
            result = subprocess.run(['git', '-C', str(ROOT), 'merge-base', '--is-ancestor', work['candidate'], base], capture_output=True)
            if result.returncode not in (0, 1):
                unavailable += 1
                print('LIMIT: separate historical candidate object unavailable locally:', work['candidate'])
                continue
            require((result.returncode == 0) == work['includedInBase'], 'dependency ancestry mismatch')
        require(baseline['mobileRevision'] == inventory['sourceRevision'], 'baseline/inventory mobile mismatch')
        print(f'PASS: baseline ancestry, source hashes and historical F14 runtime scope; historical ancestry checks unavailable: {unavailable}.')
    print(f'PASS: {len(ops)} active operations, {len(routes["routes"])} route/layout modules, {count} HTTP targets; schema references, authority, fixtures and lifecycle invariants checked.')
    print('Design-artifact validation only; not a full OpenAPI meta-schema validator or runtime verification.')


if __name__ == '__main__':
    try:
        main()
    except (ValueError, KeyError, AssertionError) as exc:
        sys.exit('FAIL: ' + str(exc))

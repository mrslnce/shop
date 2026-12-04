#!/usr/bin/env python3
"""Check local Java packages, references and module boundaries without running Java."""
from __future__ import annotations

import argparse
import json
import re
from pathlib import Path

from build_docs import delimiters, inventory_file, mask_java

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / 'src/main/java'
PREFIX = 'ir.ac.store.'


def require(condition: bool, message: str) -> None:
    if not condition:
        raise AssertionError(message)


def allowed(owner: str, dependency: str) -> bool:
    if owner.startswith(PREFIX + 'shared.kernel.'):
        return dependency.startswith(PREFIX + 'shared.kernel.')
    if '.domain.' in owner:
        module = owner.split('.domain.', 1)[0]
        return dependency.startswith(module + '.domain.') or dependency.startswith(PREFIX + 'shared.kernel.')
    if '.api.' in owner:
        return '.api.' in dependency or dependency.startswith(PREFIX + 'shared.kernel.')
    if '.application.' in owner and '.infrastructure.' in dependency:
        return False
    if owner.startswith(PREFIX + 'modules.'):
        module = '.'.join(owner.split('.')[:5])
        return (dependency.startswith(module + '.')
                or dependency.startswith(PREFIX + 'shared.kernel.')
                or ('.infrastructure.' in owner and dependency.startswith(PREFIX + 'shared.infrastructure.'))
                or (dependency.startswith(PREFIX + 'modules.') and '.api.' in dependency))
    return True


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--write-report', action='store_true', help='Write target/source-checks.json')
    args = parser.parse_args()
    files = sorted(JAVA.rglob('*.java'))
    tests = sorted((ROOT / 'src/test/java').rglob('*.java'))
    types = [entry for path in files for entry in inventory_file(path)]
    names = {entry['name'] for entry in types}
    require(len(names) == len(types), 'Duplicate fully qualified Java type')
    test_count = 0
    for path in files + tests:
        source = path.read_text(encoding='utf-8')
        masked = mask_java(source)
        delimiters(masked)
        match = re.search(r'\bpackage\s+([\w.]+);', masked)
        require(match is not None, f'Missing package: {path}')
        package = match.group(1)
        source_root = JAVA if path in files else ROOT / 'src/test/java'
        require(path.parent == source_root / package.replace('.', '/'), f'Wrong package path: {path}')
        for target in re.findall(r'\bimport\s+([\w.*]+);', masked):
            if target.startswith(PREFIX) and not target.endswith('.*'):
                require(target in names, f'Unknown local import {target}: {path}')
        if path in files:
            owner = package + '.' + path.stem
            for dependency in re.findall(r'ir\.ac\.store\.[\w.]+(?:\*)?', masked[match.end():]):
                require(allowed(owner, dependency), f'Forbidden dependency: {owner} -> {dependency}')
            if path.stem.endswith('Repository'):
                if path.stem.startswith('InMemory'):
                    require('.infrastructure.persistence.memory' in package, f'Misplaced repository adapter: {path}')
                else:
                    require(package.endswith('.domain.repository') and 'public interface ' in masked,
                            f'Repository contract must be a domain interface: {path}')
        else:
            test_count += len(re.findall(r'@Test\b', masked))
    report = {
        'static_checks': 'passed',
        'main_java_files': len(files),
        'declared_types_including_nested': len(types),
        'test_java_files': len(tests),
        'junit_tests_written': test_count,
        'checks': ['balanced delimiters', 'package paths', 'local imports', 'domain independence',
                   'module boundaries', 'public DTO boundaries', 'repository contracts'],
        'limitation': 'Static checks do not replace compilation, JUnit or CLI execution.',
    }
    if args.write_report:
        destination = ROOT / 'target/source-checks.json'
        destination.parent.mkdir(parents=True, exist_ok=True)
        destination.write_text(json.dumps(report, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')
    print(json.dumps(report, ensure_ascii=False, indent=2))


if __name__ == '__main__':
    main()

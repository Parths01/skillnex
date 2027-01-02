#!/usr/bin/env python3
"""Validate the unified public study corpus without printing source material."""
import argparse
import collections
import json
import re
import sys
import unicodedata
from pathlib import Path
from urllib.parse import urlparse

BASE = Path(__file__).resolve().parents[1]
LIBRARY = BASE / 'backend/src/main/resources/curriculum'
BANNED_BOARD = re.compile(r'\b(?:CBSE|CBSC|ICSE|ICSC|ISC|CISCE|SCERT|NCERT|MSBSHSE|Maharashtra\s+State\s+Board|State\s+Board|Balbharati)\b', re.I)
CANONICAL_ID = re.compile(r'g(?:[1-9]|1[012])-[a-z0-9]+(?:-[a-z0-9]+)+$')


def normalize(value):
    return ' '.join(re.findall(r'\w+', unicodedata.normalize('NFKC', value).casefold()))


def check(files, strict=True):
    problems, counts, by_subject = [], collections.Counter(), collections.Counter()
    ids, keys, notes_seen = set(), set(), {}
    for file in sorted(files):
        try:
            entries = json.loads(file.read_text(encoding='utf-8'))
        except (OSError, ValueError) as error:
            problems.append(f'{file.name}: invalid JSON ({type(error).__name__})')
            continue
        if not isinstance(entries, list):
            problems.append(f'{file.name}: expected an array')
            continue
        for i, record in enumerate(entries):
            label = f'{file.name}:{i+1}'
            if not isinstance(record, dict):
                problems.append(f'{label}: expected an object'); continue
            chapter_id = record.get('id')
            grade = record.get('grade')
            if not isinstance(chapter_id, str) or not CANONICAL_ID.fullmatch(chapter_id):
                problems.append(f'{label}: invalid id'); continue
            label = chapter_id
            if chapter_id in ids: problems.append(f'{label}: duplicate id')
            ids.add(chapter_id)
            if type(grade) is not int or grade not in range(1, 13) or not chapter_id.startswith(f'g{grade}-'):
                problems.append(f'{label}: invalid or mismatched grade'); continue
            fields = ('subject', 'title', 'summary', 'notes')
            if any(not isinstance(record.get(key), str) or not record[key].strip() for key in fields):
                problems.append(f'{label}: missing required text field'); continue
            key = (grade, normalize(record['subject']), normalize(record['title']))
            if key in keys: problems.append(f'{label}: duplicate grade/subject/title')
            keys.add(key)
            text = normalize(record['notes'])
            if len(text.split()) < 20: problems.append(f'{label}: notes too short (minimum 20 words)')
            if text in notes_seen: problems.append(f'{label}: identical notes to {notes_seen[text]}')
            notes_seen[text] = label
            visible = [record[key] for key in fields]
            for field in ('concepts','practice','keywords'):
                collection = record.get(field)
                if not isinstance(collection, list) or not collection or not all(isinstance(item,str) and item.strip() for item in collection):
                    problems.append(f'{label}: invalid {field}')
                else: visible.extend(collection)
            if any(BANNED_BOARD.search(item) for item in visible):
                problems.append(f'{label}: board identity leaked into public content')
            refs = record.get('sourceRefs')
            if not isinstance(refs,list) or not refs or any(not isinstance(ref,str) or urlparse(ref).scheme != 'https' or not urlparse(ref).hostname for ref in refs):
                problems.append(f'{label}: missing/invalid HTTPS curriculum source references')
            counts[grade] += 1
            by_subject[record['subject']] += 1
    if strict and set(counts) != set(range(1,13)):
        problems.append('Missing grades: ' + ', '.join(map(str, sorted(set(range(1,13))-set(counts)))))
    return problems, counts, by_subject


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--partial',action='store_true',help='validate work-in-progress subsets')
    args=parser.parse_args()
    problems, counts, subjects = check(LIBRARY.glob('*.json'), not args.partial)
    print(f'Curriculum records: {sum(counts.values())} across {len(counts)} grades and {len(subjects)} subjects.')
    print('By grade:', ', '.join(f'{grade}={count}' for grade,count in sorted(counts.items())))
    print('By subject:', ', '.join(f'{subject}={count}' for subject,count in sorted(subjects.items())))
    for problem in problems: print(f'ERROR: {problem}', file=sys.stderr)
    return bool(problems)

if __name__ == '__main__': sys.exit(main())

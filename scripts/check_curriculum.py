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
ADVANCED_ID = re.compile(r'(?:ug|pg)-[a-z0-9]+(?:-[a-z0-9]+)+$')
ADVANCED_COURSES = {'UNDERGRADUATE': {'BCA', 'BSC_CS'}, 'POSTGRADUATE': {'MCA', 'MSC_CS'}}
HIGHER_LIBRARY = BASE / 'backend/src/main/resources/higher-education'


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
            stage = record.get('stage')
            advanced = stage in ADVANCED_COURSES
            pattern = ADVANCED_ID if advanced else CANONICAL_ID
            if not isinstance(chapter_id, str) or not pattern.fullmatch(chapter_id):
                problems.append(f'{label}: invalid id'); continue
            label = chapter_id
            if chapter_id in ids: problems.append(f'{label}: duplicate id')
            ids.add(chapter_id)
            if advanced:
                courses = record.get('courses')
                if grade is not None or not chapter_id.startswith('ug-' if stage == 'UNDERGRADUATE' else 'pg-') or not isinstance(courses, list) or not courses or not all(isinstance(c, str) and c in ADVANCED_COURSES[stage] for c in courses) or len(courses) != len(set(courses)):
                    problems.append(f'{label}: invalid advanced stage, grade or course'); continue
                answers = record.get('practiceAnswers')
                if not isinstance(answers, list) or not isinstance(record.get('practice'), list) or len(answers) != len(record['practice']) or not all(isinstance(a, str) and a.strip() for a in answers):
                    problems.append(f'{label}: missing aligned practice explanations')
                elif any(BANNED_BOARD.search(a) for a in answers):
                    problems.append(f'{label}: board identity leaked into explanations')
            elif type(grade) is not int or grade not in range(1, 13) or not chapter_id.startswith(f'g{grade}-'):
                problems.append(f'{label}: invalid or mismatched grade'); continue
            fields = ('subject', 'title', 'summary', 'notes')
            if any(not isinstance(record.get(key), str) or not record[key].strip() for key in fields):
                problems.append(f'{label}: missing required text field'); continue
            key = (stage if advanced else grade, normalize(record['subject']), normalize(record['title']))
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
            counts[stage if advanced else grade] += 1
            by_subject[record['subject']] += 1
    if strict and not set(range(1,13)).issubset(counts):
        problems.append('Missing grades: ' + ', '.join(map(str, sorted(set(range(1,13))-set(counts)))))
    return problems, counts, by_subject


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--partial',action='store_true',help='validate work-in-progress subsets')
    args=parser.parse_args()
    problems, counts, subjects = check([*LIBRARY.glob('*.json'), *HIGHER_LIBRARY.glob('*.json')], not args.partial)
    print(f'Curriculum records: {sum(counts.values())} across {len([k for k in counts if isinstance(k,int)])} grades, {len([k for k in counts if isinstance(k,str)])} advanced stages and {len(subjects)} subjects.')
    print('By grade:', ', '.join(f'{grade}={count}' for grade,count in sorted(counts.items(), key=lambda item: (isinstance(item[0],str), item[0]))))
    print('By subject:', ', '.join(f'{subject}={count}' for subject,count in sorted(subjects.items())))
    for problem in problems: print(f'ERROR: {problem}', file=sys.stderr)
    return bool(problems)

if __name__ == '__main__': sys.exit(main())

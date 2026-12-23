"""Run with python tools/qa/test_language.py from any directory."""
import json
import re
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / 'shared/src/main/resources/assets/humanverification'
PREFIX = 'screen.humanverification.'


def unique(pairs):
    result = dict(pairs)
    if len(result) != len(pairs):
        raise ValueError('Duplicate translation key')
    return result


class LanguageTest(unittest.TestCase):
    def setUp(self):
        self.en, self.zh = [json.loads((ASSETS / 'lang' / name).read_text('utf8'),
                                      object_pairs_hook=unique)
                            for name in ('en_us.json', 'zh_cn.json')]

    def test_keys_and_arguments(self):
        self.assertSetEqual(set(self.en), set(self.zh))
        tokens = re.compile(r'%%|%(?:\d+\$)?[a-zA-Z]|%|\{\}')
        for key, value in self.en.items():
            self.assertTrue(value.strip() and self.zh[key].strip(), key)
            self.assertEqual(tokens.findall(value), tokens.findall(self.zh[key]), key)

    def test_catalog(self):
        for prefix, count in [('service', 71), ('gallery.note', 71), ('providerIntro', 4),
                              ('award', 28), ('goal', 28), ('trust.branch', 5)]:
            start = PREFIX + prefix
            for lang in (self.en, self.zh):
                self.assertSetEqual({start + str(i) for i in range(count)},
                                    {k for k in lang if k.startswith(start) and k[len(start):].isdigit()})


if __name__ == '__main__':
    unittest.main()

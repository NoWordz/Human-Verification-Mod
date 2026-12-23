from contextlib import chdir
import json
import os
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch

import publish_curseforge as cf
import release


class ReleaseTest(unittest.TestCase):
    @patch.object(cf, 'plan', side_effect=TimeoutError())
    def test_preflight_failure_preserves_retry_state(self, _):
        with tempfile.TemporaryDirectory() as folder, chdir(folder):
            receipt = Path('receipt.json')
            for expected in [{}, {'mod': {'id': 123}}]:
                if expected:
                    cf.save_receipt(receipt, expected)
                with self.assertRaises(TimeoutError):
                    cf.main(['v1.0.1', '--publish', '--minecraft', '26.2'])
                self.assertEqual(json.loads(receipt.read_text()), expected)

    def test_no_wrong_tag_or_preview_upload(self):
        with self.assertRaises(ValueError):
            release.check_tag(release.TAG + '-wrong')
        with self.assertRaises(ValueError):
            cf.plan('v1.0.1-rc1', Path('.'), '26.3')
        with self.assertRaises(ValueError):
            release.english('Only one language')

    def test_real_jar_and_github_digest(self):
        for mc in release.MINECRAFT:
            with self.subTest(minecraft=mc):
                self.check_asset(mc)

    def check_asset(self, mc):
        jar = release.ROOT / 'build/dist' / f'Human-Verification-Fabric-{mc}-{release.TAG}.jar'
        with self.assertRaisesRegex(ValueError, 'Minecraft target'):
            release.verify(jar, release.VERSION, 'wrong')
        if '-' in release.TAG:
            release.verify(jar, release.VERSION, mc)
            return
        with jar.open('rb') as stream:
            asset = {'name': jar.name, 'digest': 'sha256:' + cf.file_digest(stream, 'sha256').hexdigest()}
        data = dict(assets=[asset], tagName=release.TAG, isDraft=False, isPrerelease=False, body=release.notes())
        with patch.object(cf.subprocess, 'check_output') as view, patch.object(cf.subprocess, 'run'):
            view.return_value = json.dumps(data)
            _, _, body = cf.plan(release.TAG, jar.parent, mc)
            self.assertEqual(body['gameVersionNames'], [mc, 'Fabric', 'Client'])
            self.assertEqual(body['changelog'], data['body'].split('----')[1].strip())
            self.assertEqual({p['projectID'] for p in body['relations']['projects']}, {1790947, 306612})
            asset['digest'] = 'sha256:invalid'
            view.return_value = json.dumps(data)
            with self.assertRaisesRegex(ValueError, 'digest mismatch'):
                cf.plan(release.TAG, jar.parent, mc)

    @patch.dict(os.environ, CURSEFORGE_UPLOAD_TOKEN='test')
    @patch.object(cf, 'public_files', return_value=[])
    @patch.object(cf, 'fetch_json', return_value={'data': None})
    @patch.object(cf, 'version_ids', return_value=[1, 2, 3])
    @patch.object(cf, 'upload')
    def test_no_duplicate_post_while_pending_or_unknown(self, upload, *_):
        with tempfile.TemporaryDirectory() as folder:
            for status in [123, None]:
                receipt = Path(folder) / f'{status}.json'
                args = Path('mod.jar'), 'digest', {'gameVersionNames': []}, receipt
                pending = Path(folder) / 'pending' / 'receipt.json'
                cf.prepare(args[0], args[1], receipt, pending)
                with self.assertRaisesRegex(ValueError, 'unknown upload'):
                    cf.publish(*args[:3], pending)
                upload.assert_not_called()
                upload.reset_mock()
                upload.return_value = status
                upload.side_effect = None if status else TimeoutError()
                if status:
                    cf.publish(*args)
                    cf.publish(*args)
                else:
                    with self.assertRaises(TimeoutError):
                        cf.publish(*args)
                    with self.assertRaisesRegex(ValueError, 'unknown upload'):
                        cf.publish(*args)
                upload.assert_called_once()
                cf.prepare(args[0], args[1], receipt, pending)
                self.assertEqual(json.loads(pending.read_text()), json.loads(receipt.read_text()))
                upload.reset_mock()

import 'package:flutter/material.dart';

import '../theme.dart';
import 'widgets.dart';

/// Ingest — a port of the chrome from `web/src/app/upload/page.tsx`.
///
/// The four pipeline stages are shown, but inference is not wired up here: the
/// detector, spectral reconstruction and heatmap are ~1,500 lines living in
/// `web/src/lib/` with no Dart equivalent yet. The screen says so rather than
/// pretending to scan — a fake progress bar would be worse than an honest gap.
class UploadScreen extends StatelessWidget {
  const UploadScreen({super.key});

  static const _stages = [
    ('Data Ingestion', 'Decode, bound to 1600px longest edge'),
    ('Noise Reduction', 'Per-channel contrast stretch, 400–1000nm curve'),
    ('CNN Analysis', 'Inference letterboxed to 640², per-class NMS'),
    ('Heatmap Generation', 'Gaussian field, screen-blended and composited'),
  ];

  @override
  Widget build(BuildContext context) {
    final c = SpectraColors.of(context);

    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        const PageHeading(
          eyebrow: 'Data ingestion',
          title: 'New Scan',
          subtitle: 'Feed a frame into the detection pipeline. Everything runs '
              'on this device until you choose to sync.',
        ),

        const Notice(
          'Inference is not yet ported to Flutter. The pipeline below is the '
          'shape of the work, not a running scan — use the web console to '
          'analyse a frame today.',
          accent: Accent.warn,
        ),
        const SizedBox(height: 24),

        SCard(
          padding: const EdgeInsets.all(32),
          child: Column(
            children: [
              Icon(Icons.cloud_upload_outlined, size: 40, color: c.inkFaint),
              const SizedBox(height: 16),
              Text('Drop a frame, or choose a file',
                  textAlign: TextAlign.center,
                  style: TextStyle(
                      color: c.ink,
                      fontSize: 16,
                      fontWeight: FontWeight.w600)),
              const SizedBox(height: 8),
              Text('JPEG, PNG or WebP · up to 20MB',
                  style: TextStyle(color: c.inkFaint, fontSize: 12)),
              const SizedBox(height: 24),
              SButton(label: 'Choose file', gradient: true, onPressed: () {}),
            ],
          ),
        ),

        const SizedBox(height: 32),
        const Eyebrow('The pipeline'),
        const SizedBox(height: 16),
        for (var i = 0; i < _stages.length; i++)
          Padding(
            padding: const EdgeInsets.only(bottom: 12),
            child: SpineCard(
              accent: Accent.faint,
              child: Row(
                children: [
                  Container(
                    width: 40,
                    height: 40,
                    alignment: Alignment.center,
                    decoration: BoxDecoration(
                      color: c.surfaceRaised,
                      borderRadius: BorderRadius.circular(12),
                    ),
                    child: Text('${i + 1}',
                        style: TextStyle(
                            color: c.inkFaint,
                            fontFamily: 'monospace',
                            fontWeight: FontWeight.bold)),
                  ),
                  const SizedBox(width: 16),
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        Text(_stages[i].$1,
                            style: TextStyle(
                                color: c.ink,
                                fontSize: 14,
                                fontWeight: FontWeight.w600)),
                        const SizedBox(height: 4),
                        Text(_stages[i].$2,
                            style: TextStyle(
                                color: c.inkFaint,
                                fontSize: 12,
                                height: 1.4)),
                      ],
                    ),
                  ),
                ],
              ),
            ),
          ),
      ],
    );
  }
}

import 'package:flutter/material.dart';
import 'package:url_launcher/url_launcher.dart';

import '../services.dart';
import '../theme.dart';
import 'widgets.dart';

/// About us — a port of `web/src/app/about/page.tsx`, footer included.
class AboutScreen extends StatelessWidget {
  const AboutScreen({super.key});

  static const _pipeline = [
    (
      Icons.cloud_upload_outlined,
      'Capture',
      'A frame arrives from the browser, a phone camera or a stored cube. An '
          'optional per-channel contrast stretch normalises it before anything '
          'looks at it.',
    ),
    (
      Icons.grid_view,
      'Inference',
      'A YOLOv8 model runs locally — ONNX Runtime in the browser, TFLite on '
          'Android. Nothing leaves the device on this path.',
    ),
    (
      Icons.insert_chart_outlined,
      'Spectral reconstruction',
      'Reflectance per band, the absorption peak and material clusters are '
          'derived from the frame, then compared against a baseline for '
          'variance.',
    ),
    (
      Icons.auto_awesome,
      'Interpretation',
      'Gemini turns the numbers into a field report. It reads the measurements '
          '— it does not replace them, and its narrative is always labelled as '
          'machine-authored.',
    ),
  ];

  static const _principles = [
    (
      Accent.cyan,
      'Local-first, always',
      'Every scan is written to the device before any network call. A dropped '
          'connection costs you nothing.',
    ),
    (
      Accent.alert,
      'A result says where it came from',
      'Trained weights, Gemini Vision and placeholder output are three '
          'different things, and the product never lets them look alike.',
    ),
    (
      Accent.violet,
      'Your data stays yours',
      'Scans sync only to your own account tree, and only when you switch '
          'cloud sync on.',
    ),
    (
      Accent.warn,
      'Three clients, one product',
      'Android, browser and console share a domain model and a design '
          'language, so a scan made on any of them reads identically on the '
          'others.',
    ),
  ];

  Future<void> _open(Uri uri) async {
    await launchUrl(uri, mode: LaunchMode.externalApplication);
  }

  @override
  Widget build(BuildContext context) {
    final c = SpectraColors.of(context);

    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        const PageHeading(
          eyebrow: 'About us',
          title: 'HyperDetect AI',
          subtitle: 'Anomaly detection for hyperspectral and ordinary imagery — '
              'on-device inference, spectral reconstruction, and field reports '
              'an operator can act on.',
        ),

        SPanel(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            mainAxisSize: MainAxisSize.min,
            children: [
              const Wrap(
                spacing: 12,
                runSpacing: 8,
                children: [
                  SChip('SPECTRA_AI console',
                      accent: Accent.cyan, filled: true),
                  SChip('v$appVersion'),
                ],
              ),
              const SizedBox(height: 20),
              Text(
                'Hyperspectral instruments see what a camera cannot — the '
                'reflectance of a surface across bands the eye never resolves. '
                'The hard part was never the sensor; it was turning a cube of '
                'numbers into something a person in the field can decide on.',
                style: bodyStyle(c),
              ),
            ],
          ),
        ),

        const SizedBox(height: 40),
        const Eyebrow('How a scan works', accent: Accent.violet),
        const SizedBox(height: 16),
        for (var i = 0; i < _pipeline.length; i++)
          Padding(
            padding: const EdgeInsets.only(bottom: 12),
            child: SCard(
              child: Row(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Container(
                    width: 40,
                    height: 40,
                    decoration: BoxDecoration(
                      color: c.cyan.withValues(alpha: 0.10),
                      borderRadius: BorderRadius.circular(12),
                    ),
                    child:
                        Icon(_pipeline[i].$1, size: 20, color: c.cyan),
                  ),
                  const SizedBox(width: 16),
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        Text('STAGE ${i + 1}',
                            style: TextStyle(
                                color: c.inkFaint,
                                fontSize: 10,
                                fontFamily: 'monospace',
                                letterSpacing: 0.8)),
                        const SizedBox(height: 4),
                        Text(_pipeline[i].$2,
                            style: TextStyle(
                                color: c.ink,
                                fontSize: 14,
                                fontWeight: FontWeight.bold)),
                        const SizedBox(height: 8),
                        Text(_pipeline[i].$3,
                            style: TextStyle(
                                color: c.inkSoft,
                                fontSize: 12,
                                height: 1.6)),
                      ],
                    ),
                  ),
                ],
              ),
            ),
          ),

        const SizedBox(height: 28),
        const Eyebrow('What we hold to', accent: Accent.violet),
        const SizedBox(height: 16),
        for (final p in _principles)
          Padding(
            padding: const EdgeInsets.only(bottom: 12),
            child: SpineCard(
              accent: p.$1,
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                mainAxisSize: MainAxisSize.min,
                children: [
                  Text(p.$2,
                      style: TextStyle(
                          color: c.ink,
                          fontSize: 14,
                          fontWeight: FontWeight.bold)),
                  const SizedBox(height: 8),
                  Text(p.$3,
                      style: TextStyle(
                          color: c.inkSoft, fontSize: 12, height: 1.6)),
                ],
              ),
            ),
          ),

        const SizedBox(height: 28),
        SCard(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            mainAxisSize: MainAxisSize.min,
            children: [
              const Eyebrow('Contact us', accent: Accent.violet),
              const SizedBox(height: 16),
              Text(
                'Detection-quality reports are the ones that change the model, '
                'so they reach the team first.',
                style: bodyStyle(c),
              ),
              const SizedBox(height: 20),
              _ContactTile(
                icon: Icons.mail_outline,
                accent: Accent.cyan,
                label: 'Email',
                value: contactEmail,
                onTap: () => _open(Uri(
                  scheme: 'mailto',
                  path: contactEmail,
                  query: 'subject=HyperDetect AI v$appVersion — enquiry',
                )),
              ),
              const SizedBox(height: 12),
              _ContactTile(
                icon: Icons.chat_bubble_outline,
                accent: Accent.ok,
                label: 'WhatsApp',
                value: contactWhatsAppDisplay,
                trailing: Icons.open_in_new,
                onTap: () => _open(Uri.parse(
                  'https://wa.me/$contactWhatsAppE164?text='
                  '${Uri.encodeComponent('Hello, I am using HyperDetect AI v$appVersion.')}',
                )),
              ),
              const SizedBox(height: 12),
              Text('Tap WhatsApp to open a chat with us directly.',
                  style: TextStyle(color: c.inkFaint, fontSize: 11)),
            ],
          ),
        ),

        const SizedBox(height: 40),
        Divider(color: c.edgeSoft),
        const SizedBox(height: 16),
        Text('HYPERDETECT AI · V$appVersion',
            style: TextStyle(
                color: c.inkFaint,
                fontSize: 10,
                fontFamily: 'monospace',
                letterSpacing: 1.4)),
      ],
    );
  }
}

class _ContactTile extends StatelessWidget {
  final IconData icon;
  final Accent accent;
  final String label;
  final String value;
  final IconData? trailing;
  final VoidCallback onTap;

  const _ContactTile({
    required this.icon,
    required this.accent,
    required this.label,
    required this.value,
    required this.onTap,
    this.trailing,
  });

  @override
  Widget build(BuildContext context) {
    final c = SpectraColors.of(context);
    final color = accentColor(accent, c);

    return InkWell(
      onTap: onTap,
      borderRadius: BorderRadius.circular(12),
      child: Container(
        padding: const EdgeInsets.all(14),
        decoration: BoxDecoration(
          color: c.surfaceSunken,
          border: Border.all(color: c.edge),
          borderRadius: BorderRadius.circular(12),
        ),
        child: Row(
          children: [
            Container(
              width: 36,
              height: 36,
              decoration: BoxDecoration(
                color: color.withValues(alpha: 0.10),
                borderRadius: BorderRadius.circular(10),
              ),
              child: Icon(icon, size: 16, color: color),
            ),
            const SizedBox(width: 14),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                mainAxisSize: MainAxisSize.min,
                children: [
                  Eyebrow(label),
                  const SizedBox(height: 3),
                  Text(value,
                      maxLines: 1,
                      overflow: TextOverflow.ellipsis,
                      style: TextStyle(
                          color: color,
                          fontSize: 12,
                          fontFamily: 'monospace')),
                ],
              ),
            ),
            if (trailing != null)
              Icon(trailing, size: 16, color: c.inkFaint),
          ],
        ),
      ),
    );
  }
}

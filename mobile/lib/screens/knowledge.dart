import 'package:flutter/material.dart';

import '../theme.dart';
import 'widgets.dart';

/// Technical documentation — a port of `web/src/app/knowledge/page.tsx`.
///
/// The point of this screen is calibration: an operator who understands where
/// a number comes from reads the analysis correctly, and one who does not will
/// over-trust it.
class KnowledgeScreen extends StatelessWidget {
  const KnowledgeScreen({super.key});

  static const _topics = [
    (
      Accent.cyan,
      'What hyperspectral means here',
      'A real cube carries hundreds of measured narrow bands. A phone camera '
          'gives three. The curve you see is reconstructed by unmixing RGB '
          'through the response windows those channels approximate — useful for '
          'triage, not a laboratory reading.',
    ),
    (
      Accent.violet,
      'Where the boxes come from',
      'A YOLOv8 model produces regions and a confidence per region. That '
          'confidence is the model’s certainty about its own guess, not a '
          'probability that the anomaly is real.',
    ),
    (
      Accent.alert,
      'Reading a verdict honestly',
      'ANOMALY means at least one detection cleared your sensitivity '
          'threshold. Raising sensitivity surfaces weaker signals and more '
          'false positives — for survey work start near 60%, for compliance '
          'inspection hold nearer 80%.',
    ),
    (
      Accent.warn,
      'The absorption peak',
      'The wavelength at which reflectance dips hardest. Different materials '
          'absorb at different wavelengths, which is what makes spectral triage '
          'possible at all.',
    ),
  ];

  @override
  Widget build(BuildContext context) {
    final c = SpectraColors.of(context);

    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        const PageHeading(
          eyebrow: 'Knowledge base',
          title: 'Neural Intelligence Guide',
          subtitle: 'What the numbers on an analysis actually mean, and what '
              'they do not.',
        ),
        for (final topic in _topics)
          Padding(
            padding: const EdgeInsets.only(bottom: 12),
            child: SpineCard(
              accent: topic.$1,
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                mainAxisSize: MainAxisSize.min,
                children: [
                  Text(topic.$2,
                      style: TextStyle(
                          color: c.ink,
                          fontSize: 14,
                          fontWeight: FontWeight.bold)),
                  const SizedBox(height: 8),
                  Text(topic.$3,
                      style: TextStyle(
                          color: c.inkSoft, fontSize: 12, height: 1.6)),
                ],
              ),
            ),
          ),
      ],
    );
  }
}

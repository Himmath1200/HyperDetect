import 'package:flutter/material.dart';
import 'package:intl/intl.dart';

import '../models.dart';
import '../theme.dart';
import 'dashboard.dart';
import 'widgets.dart';

/// Results view for one scan — a port of `web/src/app/analysis/[id]/page.tsx`.
class AnalysisScreen extends StatelessWidget {
  final ScanRecord scan;
  const AnalysisScreen({super.key, required this.scan});

  @override
  Widget build(BuildContext context) {
    final c = SpectraColors.of(context);
    final accent = ScanListItem.accentFor(scan.verdict);
    final color = accentColor(accent, c);

    return Scaffold(
      backgroundColor: c.ground,
      appBar: AppBar(
        backgroundColor: c.chrome,
        surfaceTintColor: Colors.transparent,
        foregroundColor: c.ink,
        elevation: 0,
        shape: Border(bottom: BorderSide(color: c.edgeSoft)),
        title: Text('ANALYSIS',
            style: TextStyle(
              color: c.cyan,
              fontSize: 14,
              fontWeight: FontWeight.w900,
              letterSpacing: 2.0,
            )),
      ),
      body: SingleChildScrollView(
        padding: const EdgeInsets.fromLTRB(20, 24, 20, 48),
        child: Center(
          child: ConstrainedBox(
            constraints: const BoxConstraints(maxWidth: 900),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                PageHeading(
                  eyebrow: verdictLabel(scan.verdict),
                  title: scan.title,
                  subtitle: DateFormat('d MMMM yyyy, HH:mm').format(
                    DateTime.fromMillisecondsSinceEpoch(scan.createdAt),
                  ),
                ),

                if (scan.backend != ScanBackend.onnx) ...[
                  ProvenanceNotice(backend: scan.backend),
                  const SizedBox(height: 24),
                ],

                SCard(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    mainAxisSize: MainAxisSize.min,
                    children: [
                      Row(
                        mainAxisAlignment: MainAxisAlignment.spaceBetween,
                        children: [
                          Expanded(
                            child: Text('ANALYSIS_SUMMARY',
                                style: TextStyle(
                                    color: c.ink,
                                    fontSize: 20,
                                    fontWeight: FontWeight.w900,
                                    letterSpacing: -0.4)),
                          ),
                          SChip(verdictLabel(scan.verdict),
                              accent: accent, filled: true),
                        ],
                      ),
                      const SizedBox(height: 24),
                      Row(
                        crossAxisAlignment: CrossAxisAlignment.end,
                        children: [
                          Text(
                            '${(scan.topConfidence * 100).toStringAsFixed(1)}%',
                            style: TextStyle(
                              color: color,
                              fontSize: 46,
                              fontWeight: FontWeight.w900,
                              height: 1,
                              letterSpacing: -1.2,
                            ),
                          ),
                          const SizedBox(width: 16),
                          Padding(
                            padding: const EdgeInsets.only(bottom: 8),
                            child: Text('DETECTION\nCERTAINTY',
                                style: eyebrowStyle(c, color: c.inkSoft)),
                          ),
                        ],
                      ),
                      const SizedBox(height: 20),
                      Meter(scan.topConfidence, accent: accent),
                      const SizedBox(height: 24),
                      TileGrid(minTileWidth: 150, children: [
                        _Fact('Detections', '${scan.detections.length}'),
                        _Fact('Inference', '${scan.inferenceMs} ms'),
                        _Fact('Bands', '${scan.bandsScanned}'),
                        _Fact('Peak',
                            '${scan.absorptionPeakNm.toStringAsFixed(0)} nm'),
                      ]),
                    ],
                  ),
                ),

                const SizedBox(height: 24),
                SCard(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    mainAxisSize: MainAxisSize.min,
                    children: [
                      const Eyebrow('Metadata'),
                      const SizedBox(height: 16),
                      FactRow('Scan ID',
                          scan.id.substring(0, scan.id.length.clamp(0, 8)).toUpperCase()),
                      FactRow('Coordinates',
                          scan.geoTag?.formatted ?? 'Not tagged'),
                      FactRow('Model', scan.modelId),
                      FactRow('Engine', backendLabel(scan.backend)),
                      FactRow('Variance', scan.varianceScore.toStringAsFixed(3)),
                      FactRow('Sync', scan.synced ? 'Cloud' : 'Local only'),
                    ],
                  ),
                ),

                if (scan.detections.isNotEmpty) ...[
                  const SizedBox(height: 24),
                  SCard(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        const Eyebrow('Detected regions'),
                        const SizedBox(height: 20),
                        for (final d in scan.detections)
                          Padding(
                            padding: const EdgeInsets.only(bottom: 16),
                            child: Column(
                              crossAxisAlignment: CrossAxisAlignment.start,
                              mainAxisSize: MainAxisSize.min,
                              children: [
                                Row(
                                  children: [
                                    Expanded(
                                      child: Text(
                                        d.label
                                            .replaceAll('_', ' ')
                                            .toUpperCase(),
                                        maxLines: 1,
                                        overflow: TextOverflow.ellipsis,
                                        style: TextStyle(
                                          color: c.ink,
                                          fontSize: 12,
                                          fontWeight: FontWeight.w600,
                                          letterSpacing: 0.8,
                                        ),
                                      ),
                                    ),
                                    Text(
                                      '${(d.confidence * 100).toStringAsFixed(1)}%',
                                      style: TextStyle(
                                        color: accentColor(
                                            _toneFor(d.confidence), c),
                                        fontSize: 14,
                                        fontWeight: FontWeight.bold,
                                      ),
                                    ),
                                  ],
                                ),
                                const SizedBox(height: 8),
                                Meter(d.confidence,
                                    accent: _toneFor(d.confidence)),
                              ],
                            ),
                          ),
                      ],
                    ),
                  ),
                ] else ...[
                  const SizedBox(height: 24),
                  SCard(
                    child: Text(
                      'No anomalies exceeded the current sensitivity threshold. '
                      'Raise sensitivity in Settings to surface weaker signals.',
                      style: bodyStyle(c),
                    ),
                  ),
                ],

                if (scan.materialClusters.isNotEmpty) ...[
                  const SizedBox(height: 24),
                  SCard(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        const Eyebrow('Detected clusters'),
                        const SizedBox(height: 20),
                        for (var i = 0;
                            i < scan.materialClusters.length;
                            i++) ...[
                          Row(
                            mainAxisAlignment: MainAxisAlignment.spaceBetween,
                            children: [
                              Expanded(
                                  child: Text(scan.materialClusters[i].name,
                                      style: readoutStyle(c, color: c.inkSoft))),
                              Text(
                                '${(scan.materialClusters[i].abundance * 100).toStringAsFixed(1)}%',
                                style: TextStyle(
                                  color: i == 0 ? c.cyan : c.violet,
                                  fontSize: 14,
                                  fontWeight: FontWeight.bold,
                                ),
                              ),
                            ],
                          ),
                          const SizedBox(height: 8),
                          Meter(scan.materialClusters[i].abundance,
                              accent: i == 0 ? Accent.cyan : Accent.violet),
                          const SizedBox(height: 16),
                        ],
                      ],
                    ),
                  ),
                ],

                if (scan.aiSummary.isNotEmpty) ...[
                  const SizedBox(height: 24),
                  SCard(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        Row(
                          children: [
                            Icon(Icons.auto_awesome,
                                size: 16, color: c.violet),
                            const SizedBox(width: 12),
                            const Eyebrow('Gemini field report',
                                accent: Accent.violet),
                          ],
                        ),
                        const SizedBox(height: 20),
                        Text(scan.aiSummary, style: bodyStyle(c)),
                        const SizedBox(height: 16),
                        Text(
                          'Machine-authored interpretation. Verify against the '
                          'measurements above before acting on it.',
                          style: TextStyle(
                              color: c.inkFaint, fontSize: 11, height: 1.5),
                        ),
                      ],
                    ),
                  ),
                ],
              ],
            ),
          ),
        ),
      ),
    );
  }

  static Accent _toneFor(double confidence) {
    if (confidence >= 0.85) return Accent.alert;
    if (confidence >= 0.6) return Accent.cyan;
    return Accent.warn;
  }
}

class _Fact extends StatelessWidget {
  final String label;
  final String value;
  const _Fact(this.label, this.value);

  @override
  Widget build(BuildContext context) {
    final c = SpectraColors.of(context);
    return Container(
      padding: const EdgeInsets.all(12),
      decoration: BoxDecoration(
        color: c.surfaceSunken,
        borderRadius: BorderRadius.circular(12),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        mainAxisSize: MainAxisSize.min,
        children: [
          Text(label.toUpperCase(),
              style: TextStyle(
                color: c.inkFaint,
                fontSize: 9,
                fontFamily: 'monospace',
                letterSpacing: 0.8,
              )),
          const SizedBox(height: 6),
          Text(value,
              style: TextStyle(
                  color: c.ink, fontSize: 14, fontWeight: FontWeight.w600)),
        ],
      ),
    );
  }
}

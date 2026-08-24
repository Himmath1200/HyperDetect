import 'package:flutter/material.dart';
import 'package:intl/intl.dart';

import '../models.dart';
import '../services.dart';
import '../theme.dart';
import 'analysis.dart';
import 'widgets.dart';

/// Operator overview — a port of `web/src/app/dashboard/page.tsx`.
class DashboardScreen extends StatefulWidget {
  const DashboardScreen({super.key});

  @override
  State<DashboardScreen> createState() => _DashboardScreenState();
}

class _DashboardScreenState extends State<DashboardScreen> {
  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addPostFrameCallback((_) {
      AppScope.of(context).refresh();
    });
  }

  @override
  Widget build(BuildContext context) {
    final state = AppScope.of(context);
    final c = SpectraColors.of(context);
    final stats = state.stats;
    final firstName =
        (state.profile?.fullName ?? 'Operator').split(' ').first;
    final recent = state.scans.take(5).toList();

    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        PageHeading(
          eyebrow: 'Architect authorization confirmed',
          title: 'Welcome, $firstName',
          actions: [
            SButton(label: 'New Scan', gradient: true, onPressed: () {}),
            GhostButton(
                label: 'Model Status', accent: Accent.cyan, onPressed: () {}),
          ],
        ),

        TileGrid(children: [
          MetricTile(
              label: 'Images Processed',
              value: '${stats.totalScans}',
              accent: Accent.cyan),
          MetricTile(
              label: 'Anomalies Detected',
              value: '${stats.anomaliesDetected}',
              accent: Accent.alert),
          MetricTile(
              label: 'Critical Priority',
              value: '${stats.criticalCount}',
              caption: 'Confidence ≥ 90%',
              accent: Accent.warn),
          MetricTile(
            label: 'Mean Confidence',
            value: stats.totalScans == 0
                ? '—'
                : '${(stats.averageConfidence * 100).toStringAsFixed(1)}%',
            caption: 'Top detection per scan',
            accent: Accent.violet,
          ),
        ]),

        const SizedBox(height: 24),
        SPanel(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            mainAxisSize: MainAxisSize.min,
            children: [
              Row(
                children: const [
                  PulseDot(),
                  SizedBox(width: 12),
                  Eyebrow('Neural engine active', accent: Accent.cyan),
                ],
              ),
              const SizedBox(height: 20),
              Text('System Performance Optimal',
                  style: TextStyle(
                    color: c.ink,
                    fontSize: 22,
                    fontWeight: FontWeight.w600,
                  )),
              const SizedBox(height: 16),
              Text(
                'Hybrid (CNN+AE)  |  Latency: 22ms  |  Sensitivity: 60%  |  '
                'Inference: on-device',
                style: readoutStyle(c, color: c.inkSoft),
              ),
              const SizedBox(height: 20),
              const Wrap(
                spacing: 8,
                runSpacing: 8,
                children: [
                  SChip('PRECISION 99.2%', accent: Accent.cyan, filled: true),
                  SChip('IoU 0.45', accent: Accent.violet),
                  SChip('Cloud sync on', accent: Accent.ok),
                  SChip('AI reports on', accent: Accent.ok),
                ],
              ),
            ],
          ),
        ),

        const SizedBox(height: 32),
        Row(
          mainAxisAlignment: MainAxisAlignment.spaceBetween,
          children: [
            const Eyebrow('Recent analyses'),
            GhostButton(
                label: 'Refresh',
                icon: Icons.refresh,
                onPressed: state.refresh),
          ],
        ),
        const SizedBox(height: 16),

        if (recent.isEmpty)
          const EmptyState('No scans yet. Runs synced from any client appear here.')
        else
          for (final scan in recent)
            Padding(
              padding: const EdgeInsets.only(bottom: 12),
              child: ScanListItem(scan: scan),
            ),
      ],
    );
  }
}

/// One row in the history list, shared with the dashboard's "recent" section so
/// both stay identical when the row changes.
class ScanListItem extends StatelessWidget {
  final ScanRecord scan;
  const ScanListItem({super.key, required this.scan});

  static Accent accentFor(ScanVerdict v) => switch (v) {
        ScanVerdict.anomaly => Accent.alert,
        ScanVerdict.inconclusive => Accent.warn,
        ScanVerdict.normal => Accent.cyan,
      };

  @override
  Widget build(BuildContext context) {
    final c = SpectraColors.of(context);
    final accent = accentFor(scan.verdict);
    final color = accentColor(accent, c);

    return SCard(
      padding: const EdgeInsets.all(12),
      onTap: () => Navigator.of(context).push(
        MaterialPageRoute(builder: (_) => AnalysisScreen(scan: scan)),
      ),
      child: Row(
        children: [
          Container(
            width: 64,
            height: 64,
            decoration: BoxDecoration(
              color: c.surfaceSunken,
              borderRadius: BorderRadius.circular(12),
            ),
            child: Icon(Icons.image_outlined, size: 22, color: c.inkFaint),
          ),
          const SizedBox(width: 16),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              mainAxisSize: MainAxisSize.min,
              children: [
                Text(scan.title,
                    maxLines: 1,
                    overflow: TextOverflow.ellipsis,
                    style: TextStyle(
                        color: c.ink,
                        fontSize: 14,
                        fontWeight: FontWeight.w600)),
                const SizedBox(height: 4),
                Text(
                  DateFormat('MMM dd, yyyy, hh:mm a').format(
                    DateTime.fromMillisecondsSinceEpoch(scan.createdAt),
                  ).toUpperCase(),
                  style: TextStyle(
                      color: c.inkFaint,
                      fontSize: 10,
                      fontFamily: 'monospace',
                      letterSpacing: 0.8),
                ),
                const SizedBox(height: 8),
                Wrap(
                  spacing: 8,
                  runSpacing: 4,
                  crossAxisAlignment: WrapCrossAlignment.center,
                  children: [
                    Row(
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        Container(
                          width: 6,
                          height: 6,
                          decoration: BoxDecoration(
                              color: color, shape: BoxShape.circle),
                        ),
                        const SizedBox(width: 8),
                        Text(verdictLabel(scan.verdict),
                            style: TextStyle(
                              color: color,
                              fontSize: 10,
                              fontFamily: 'monospace',
                              letterSpacing: 0.8,
                            )),
                      ],
                    ),
                    if (scan.backend == ScanBackend.demo)
                      const SChip('simulated', accent: Accent.warn),
                    if (scan.backend == ScanBackend.gemini)
                      const SChip('gemini', accent: Accent.violet),
                  ],
                ),
              ],
            ),
          ),
          const SizedBox(width: 12),
          Column(
            crossAxisAlignment: CrossAxisAlignment.end,
            mainAxisSize: MainAxisSize.min,
            children: [
              SChip('${(scan.topConfidence * 100).toStringAsFixed(0)}%',
                  accent: accent, filled: true),
              const SizedBox(height: 6),
              Text('CONFIDENCE',
                  style: TextStyle(
                      color: c.inkFaint,
                      fontSize: 9,
                      fontFamily: 'monospace',
                      letterSpacing: 0.8)),
            ],
          ),
        ],
      ),
    );
  }
}

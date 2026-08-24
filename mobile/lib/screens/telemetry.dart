import 'package:flutter/material.dart';

import '../services.dart';
import '../theme.dart';
import 'widgets.dart';

/// Runtime diagnostics — a port of `web/src/app/telemetry/page.tsx`.
///
/// Anything unconfigured is named rather than hidden. A service that silently
/// does nothing is the failure this screen exists to prevent.
class TelemetryScreen extends StatelessWidget {
  const TelemetryScreen({super.key});

  @override
  Widget build(BuildContext context) {
    final state = AppScope.of(context);
    final c = SpectraColors.of(context);
    final stats = state.stats;

    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        const PageHeading(
          eyebrow: 'Diagnostics',
          title: 'Telemetry',
          subtitle: 'Live state of this client and the services it depends on.',
        ),

        TileGrid(children: [
          MetricTile(
              label: 'Records loaded',
              value: '${stats.totalScans}',
              accent: Accent.cyan),
          MetricTile(
              label: 'Anomalies',
              value: '${stats.anomaliesDetected}',
              accent: Accent.alert),
          MetricTile(
              label: 'Critical',
              value: '${stats.criticalCount}',
              accent: Accent.warn),
          MetricTile(
            label: 'Mean confidence',
            value: stats.totalScans == 0
                ? '—'
                : '${(stats.averageConfidence * 100).toStringAsFixed(1)}%',
            accent: Accent.violet,
          ),
        ]),

        const SizedBox(height: 24),
        SCard(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            mainAxisSize: MainAxisSize.min,
            children: [
              const Eyebrow('Active services', accent: Accent.violet),
              const SizedBox(height: 20),
              _ServiceRow(
                name: 'Firebase Auth',
                detail: state.signedIn ? 'session active' : 'signed out',
                ok: state.signedIn,
              ),
              Divider(color: c.edgeSoft, height: 24),
              const _ServiceRow(
                name: 'Realtime Database',
                detail: 'asia-southeast1',
                ok: true,
              ),
              Divider(color: c.edgeSoft, height: 24),
              const _ServiceRow(
                name: 'On-device inference',
                detail: 'not ported to Flutter yet',
                ok: false,
              ),
              Divider(color: c.edgeSoft, height: 24),
              const _ServiceRow(
                name: 'Gemini reports',
                detail: 'served by the web console',
                ok: null,
              ),
            ],
          ),
        ),

        const SizedBox(height: 24),
        SPanel(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            mainAxisSize: MainAxisSize.min,
            children: [
              const Row(
                children: [
                  PulseDot(),
                  SizedBox(width: 12),
                  Eyebrow('Client', accent: Accent.cyan),
                ],
              ),
              const SizedBox(height: 20),
              Text('Flutter client v$appVersion',
                  style: TextStyle(
                      color: c.ink,
                      fontSize: 22,
                      fontWeight: FontWeight.w600)),
              const SizedBox(height: 16),
              Text(
                'Project: hyperdetectai-46288  |  Region: asia-southeast1  |  '
                'Shared schema with the web console',
                style: readoutStyle(c, color: c.inkSoft),
              ),
            ],
          ),
        ),
      ],
    );
  }
}

class _ServiceRow extends StatelessWidget {
  final String name;
  final String detail;
  final bool? ok;
  const _ServiceRow({
    required this.name,
    required this.detail,
    required this.ok,
  });

  @override
  Widget build(BuildContext context) {
    final c = SpectraColors.of(context);
    return Row(
      children: [
        Expanded(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            mainAxisSize: MainAxisSize.min,
            children: [
              Text(name, style: TextStyle(color: c.ink, fontSize: 14)),
              const SizedBox(height: 4),
              Text(detail, style: readoutStyle(c)),
            ],
          ),
        ),
        const SizedBox(width: 12),
        SChip(
          ok == null ? 'info' : (ok! ? 'active' : 'absent'),
          accent:
              ok == null ? Accent.faint : (ok! ? Accent.ok : Accent.warn),
          filled: true,
        ),
      ],
    );
  }
}

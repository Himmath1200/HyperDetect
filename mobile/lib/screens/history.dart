import 'package:flutter/material.dart';

import '../models.dart';
import '../services.dart';
import '../theme.dart';
import 'dashboard.dart';
import 'widgets.dart';

enum _Filter { all, anomaly, normal }

/// Searchable, filterable archive — a port of `web/src/app/history/page.tsx`.
class HistoryScreen extends StatefulWidget {
  const HistoryScreen({super.key});

  @override
  State<HistoryScreen> createState() => _HistoryScreenState();
}

class _HistoryScreenState extends State<HistoryScreen> {
  final _query = TextEditingController();
  _Filter filter = _Filter.all;

  @override
  void dispose() {
    _query.dispose();
    super.dispose();
  }

  List<ScanRecord> _visible(List<ScanRecord> scans) {
    final needle = _query.text.trim().toLowerCase();
    return scans.where((s) {
      final matchesFilter = switch (filter) {
        _Filter.all => true,
        _Filter.anomaly => s.verdict == ScanVerdict.anomaly,
        _Filter.normal => s.verdict == ScanVerdict.normal,
      };
      final matchesQuery = needle.isEmpty ||
          s.title.toLowerCase().contains(needle) ||
          s.detections.any((d) => d.label.toLowerCase().contains(needle));
      return matchesFilter && matchesQuery;
    }).toList();
  }

  @override
  Widget build(BuildContext context) {
    final state = AppScope.of(context);
    final c = SpectraColors.of(context);
    final stats = state.stats;
    final visible = _visible(state.scans);

    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        const PageHeading(
          eyebrow: 'Archive',
          title: 'Scan History',
          subtitle:
              'Every analysis on this account, plus anything synced from the '
              'other clients.',
        ),

        TileGrid(minTileWidth: 240, children: [
          MetricTile(
              label: 'Total scans',
              value: '${stats.totalScans}',
              accent: Accent.cyan),
          MetricTile(
              label: 'Anomalies',
              value: '${stats.anomaliesDetected}',
              accent: Accent.alert),
          MetricTile(
            label: 'Mean confidence',
            value: stats.totalScans == 0
                ? '—'
                : '${(stats.averageConfidence * 100).toStringAsFixed(1)}%',
            accent: Accent.violet,
          ),
        ]),

        const SizedBox(height: 32),
        TextField(
          controller: _query,
          onChanged: (_) => setState(() {}),
          style: TextStyle(
              color: c.ink, fontSize: 14, fontFamily: 'monospace'),
          decoration: InputDecoration(
            filled: true,
            fillColor: c.surface,
            hintText: 'Search past scans…',
            hintStyle: TextStyle(color: c.inkFaint, fontSize: 14),
            prefixIcon: Icon(Icons.search, size: 18, color: c.inkFaint),
            contentPadding:
                const EdgeInsets.symmetric(horizontal: 16, vertical: 14),
            border: OutlineInputBorder(
              borderRadius: BorderRadius.circular(12),
              borderSide: BorderSide(color: c.edge),
            ),
            enabledBorder: OutlineInputBorder(
              borderRadius: BorderRadius.circular(12),
              borderSide: BorderSide(color: c.edge),
            ),
            focusedBorder: OutlineInputBorder(
              borderRadius: BorderRadius.circular(12),
              borderSide: BorderSide(color: c.cyan),
            ),
          ),
        ),
        const SizedBox(height: 16),

        Wrap(
          spacing: 8,
          runSpacing: 8,
          children: [
            for (final f in _Filter.values)
              _FilterPill(
                label: switch (f) {
                  _Filter.all => 'All Scans',
                  _Filter.anomaly => 'Anomalies',
                  _Filter.normal => 'Normal',
                },
                selected: filter == f,
                onTap: () => setState(() => filter = f),
              ),
          ],
        ),

        const SizedBox(height: 32),
        Eyebrow('Recent hyperspectral analyses (${visible.length})'),
        const SizedBox(height: 16),

        if (visible.isEmpty)
          EmptyState(state.scans.isEmpty
              ? 'No scans yet. Run one from the Upload tab.'
              : 'No scans match this filter.')
        else
          for (final scan in visible)
            Padding(
              padding: const EdgeInsets.only(bottom: 12),
              child: ScanListItem(scan: scan),
            ),
      ],
    );
  }
}

class _FilterPill extends StatelessWidget {
  final String label;
  final bool selected;
  final VoidCallback onTap;
  const _FilterPill(
      {required this.label, required this.selected, required this.onTap});

  @override
  Widget build(BuildContext context) {
    final c = SpectraColors.of(context);
    return InkWell(
      onTap: onTap,
      borderRadius: BorderRadius.circular(999),
      child: Container(
        padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 10),
        decoration: BoxDecoration(
          color: selected ? c.cyan.withValues(alpha: 0.10) : c.surface,
          border: Border.all(color: selected ? c.cyan : c.edge),
          borderRadius: BorderRadius.circular(999),
        ),
        child: Text(label,
            style: TextStyle(
                color: selected ? c.cyan : c.inkSoft, fontSize: 14)),
      ),
    );
  }
}

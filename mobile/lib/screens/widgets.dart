import 'package:flutter/material.dart';

import '../models.dart';
import '../theme.dart';

/// Shared surfaces and controls — a Flutter mirror of `web/src/components/ui.tsx`.
///
/// Same radii, same hairline borders, same accent spine encoding severity. A
/// screen built from these reads identically to the browser console, which is
/// the whole point: one product, three targets.

// ---------------------------------------------------------------------------
// Surfaces
// ---------------------------------------------------------------------------

/// The workhorse container: raised panel, hairline border, 16px radius, 20px pad.
class SCard extends StatelessWidget {
  final Widget child;
  final EdgeInsetsGeometry padding;
  final Accent? accent;
  final VoidCallback? onTap;

  const SCard({
    super.key,
    required this.child,
    this.padding = const EdgeInsets.all(20),
    this.accent,
    this.onTap,
  });

  @override
  Widget build(BuildContext context) {
    final c = SpectraColors.of(context);
    final border = accent == null
        ? c.edge
        : accentColor(accent!, c).withValues(alpha: 0.40);

    final body = Container(
      padding: padding,
      decoration: BoxDecoration(
        color: c.surface,
        border: Border.all(color: border),
        borderRadius: BorderRadius.circular(16),
      ),
      child: child,
    );

    if (onTap == null) return body;
    return InkWell(
      onTap: onTap,
      borderRadius: BorderRadius.circular(16),
      child: body,
    );
  }
}

/// Card with a coloured spine down its left edge — the pattern that encodes
/// severity at a glance (cyan nominal, salmon alert, violet model activity).
class SpineCard extends StatelessWidget {
  final Accent accent;
  final Widget child;
  final VoidCallback? onTap;

  const SpineCard({
    super.key,
    required this.accent,
    required this.child,
    this.onTap,
  });

  @override
  Widget build(BuildContext context) {
    final c = SpectraColors.of(context);
    final body = Container(
      decoration: BoxDecoration(
        color: c.surface,
        border: Border.all(color: c.edgeSoft),
        borderRadius: BorderRadius.circular(16),
      ),
      clipBehavior: Clip.antiAlias,
      child: IntrinsicHeight(
        child: Row(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            Container(width: 3, color: accentColor(accent, c)),
            Expanded(
              child: Padding(padding: const EdgeInsets.all(20), child: child),
            ),
          ],
        ),
      ),
    );

    if (onTap == null) return body;
    return InkWell(
      onTap: onTap,
      borderRadius: BorderRadius.circular(16),
      child: body,
    );
  }
}

/// Hero panel — one per view, or it stops reading as emphasis.
class SPanel extends StatelessWidget {
  final Widget child;
  const SPanel({super.key, required this.child});

  @override
  Widget build(BuildContext context) {
    final c = SpectraColors.of(context);
    return Container(
      padding: const EdgeInsets.all(24),
      decoration: BoxDecoration(
        gradient: LinearGradient(
          begin: Alignment.topCenter,
          end: Alignment.bottomCenter,
          colors: c.panelWash,
        ),
        border: Border.all(color: c.edge),
        borderRadius: BorderRadius.circular(16),
      ),
      child: child,
    );
  }
}

/// Small uppercase caption that labels a section.
class Eyebrow extends StatelessWidget {
  final String text;
  final Accent accent;
  const Eyebrow(this.text, {super.key, this.accent = Accent.faint});

  @override
  Widget build(BuildContext context) {
    final c = SpectraColors.of(context);
    return Text(
      text.toUpperCase(),
      style: eyebrowStyle(c, color: accentColor(accent, c)),
    );
  }
}

/// Monospace status chip: `SECURE-RSA`, `250ms LATENCY`, `L2-PROCESSED`.
class SChip extends StatelessWidget {
  final String label;
  final Accent accent;
  final bool filled;
  const SChip(this.label,
      {super.key, this.accent = Accent.faint, this.filled = false});

  @override
  Widget build(BuildContext context) {
    final c = SpectraColors.of(context);
    final color = accentColor(accent, c);
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 4),
      decoration: BoxDecoration(
        color: filled ? color.withValues(alpha: 0.10) : null,
        border: Border.all(
          color: accent == Accent.faint ? c.edge : color.withValues(alpha: 0.40),
        ),
        borderRadius: BorderRadius.circular(6),
      ),
      child: Text(
        label.toUpperCase(),
        style: TextStyle(
          color: color,
          fontSize: 10,
          fontFamily: 'monospace',
          letterSpacing: 0.8,
          height: 1.3,
        ),
      ),
    );
  }
}

/// The pulsing "live" dot — the only motion on most views, so it means something.
class PulseDot extends StatefulWidget {
  final Accent accent;
  const PulseDot({super.key, this.accent = Accent.cyan});

  @override
  State<PulseDot> createState() => _PulseDotState();
}

class _PulseDotState extends State<PulseDot>
    with SingleTickerProviderStateMixin {
  late final AnimationController _controller = AnimationController(
    vsync: this,
    duration: const Duration(milliseconds: 1100),
  );

  @override
  void initState() {
    super.initState();
    // Respect the platform setting rather than animating unconditionally.
    if (!WidgetsBinding.instance.platformDispatcher.accessibilityFeatures
        .disableAnimations) {
      _controller.repeat(reverse: true);
    }
  }

  @override
  void dispose() {
    _controller.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final c = SpectraColors.of(context);
    return FadeTransition(
      opacity: Tween<double>(begin: 0.35, end: 1).animate(
        CurvedAnimation(parent: _controller, curve: Curves.easeInOut),
      ),
      child: Container(
        width: 8,
        height: 8,
        decoration: BoxDecoration(
          color: accentColor(widget.accent, c),
          shape: BoxShape.circle,
        ),
      ),
    );
  }
}

// ---------------------------------------------------------------------------
// Metrics
// ---------------------------------------------------------------------------

class MetricTile extends StatelessWidget {
  final String label;
  final String value;
  final String? caption;
  final Accent accent;

  const MetricTile({
    super.key,
    required this.label,
    required this.value,
    this.caption,
    this.accent = Accent.cyan,
  });

  @override
  Widget build(BuildContext context) {
    final c = SpectraColors.of(context);
    return SCard(
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        mainAxisSize: MainAxisSize.min,
        children: [
          Eyebrow(label),
          const SizedBox(height: 8),
          Text(
            value,
            style: TextStyle(
              color: accentColor(accent, c),
              fontSize: 30,
              fontWeight: FontWeight.bold,
              letterSpacing: -0.5,
              height: 1.1,
            ),
          ),
          if (caption != null) ...[
            const SizedBox(height: 8),
            Text(caption!, style: TextStyle(color: c.inkFaint, fontSize: 12)),
          ],
        ],
      ),
    );
  }
}

/// Thin progress bar used in pipelines and abundance readouts.
class Meter extends StatelessWidget {
  final double value;
  final Accent accent;
  const Meter(this.value, {super.key, this.accent = Accent.cyan});

  @override
  Widget build(BuildContext context) {
    final c = SpectraColors.of(context);
    return ClipRRect(
      borderRadius: BorderRadius.circular(999),
      child: LinearProgressIndicator(
        value: value.clamp(0, 1),
        minHeight: 6,
        backgroundColor: c.surfaceRaised,
        valueColor: AlwaysStoppedAnimation(accentColor(accent, c)),
      ),
    );
  }
}

// ---------------------------------------------------------------------------
// Controls
// ---------------------------------------------------------------------------

/// Primary call to action. At most one per view.
class SButton extends StatelessWidget {
  final String label;
  final VoidCallback? onPressed;
  final bool loading;
  final bool gradient;
  final bool expand;

  const SButton({
    super.key,
    required this.label,
    this.onPressed,
    this.loading = false,
    this.gradient = false,
    this.expand = false,
  });

  @override
  Widget build(BuildContext context) {
    final c = SpectraColors.of(context);
    final inert = onPressed == null || loading;

    final child = Row(
      mainAxisSize: expand ? MainAxisSize.max : MainAxisSize.min,
      mainAxisAlignment: MainAxisAlignment.center,
      children: [
        if (loading) ...[
          SizedBox(
            width: 16,
            height: 16,
            child: CircularProgressIndicator(
              strokeWidth: 2,
              valueColor: AlwaysStoppedAnimation(c.onAccent),
            ),
          ),
          const SizedBox(width: 12),
        ],
        Text(
          label.toUpperCase(),
          style: TextStyle(
            color: inert ? c.inkFaint : c.onAccent,
            fontSize: 14,
            fontWeight: FontWeight.bold,
            letterSpacing: 1.7,
          ),
        ),
      ],
    );

    return Semantics(
      button: true,
      child: InkWell(
        onTap: inert ? null : onPressed,
        borderRadius: BorderRadius.circular(999),
        child: Container(
          height: 48,
          padding: const EdgeInsets.symmetric(horizontal: 28),
          decoration: BoxDecoration(
            color: inert ? c.surfaceRaised : (gradient ? null : c.cyan),
            gradient: inert || !gradient
                ? null
                : LinearGradient(colors: c.accentSweep),
            borderRadius: BorderRadius.circular(999),
            boxShadow: inert
                ? null
                : [
                    BoxShadow(
                      color: c.cyan.withValues(alpha: 0.45),
                      blurRadius: 24,
                      spreadRadius: -4,
                    ),
                  ],
          ),
          child: Center(child: child),
        ),
      ),
    );
  }
}

/// Secondary action: outlined, quieter.
class GhostButton extends StatelessWidget {
  final String label;
  final VoidCallback? onPressed;
  final Accent accent;
  final IconData? icon;
  final bool expand;

  const GhostButton({
    super.key,
    required this.label,
    this.onPressed,
    this.accent = Accent.faint,
    this.icon,
    this.expand = false,
  });

  @override
  Widget build(BuildContext context) {
    final c = SpectraColors.of(context);
    final color = accentColor(accent, c);
    final disabled = onPressed == null;

    return Semantics(
      button: true,
      child: InkWell(
        onTap: onPressed,
        borderRadius: BorderRadius.circular(999),
        child: Container(
          height: 44,
          padding: const EdgeInsets.symmetric(horizontal: 20),
          decoration: BoxDecoration(
            border: Border.all(
              color: accent == Accent.faint
                  ? c.edge
                  : color.withValues(alpha: 0.40),
            ),
            borderRadius: BorderRadius.circular(999),
          ),
          child: Row(
            mainAxisSize: expand ? MainAxisSize.max : MainAxisSize.min,
            mainAxisAlignment: MainAxisAlignment.center,
            children: [
              if (icon != null) ...[
                Icon(icon,
                    size: 16,
                    color: disabled ? c.inkFaint : color),
                const SizedBox(width: 8),
              ],
              Text(
                label.toUpperCase(),
                style: TextStyle(
                  color: disabled ? c.inkFaint : color,
                  fontSize: 12,
                  fontWeight: FontWeight.w600,
                  letterSpacing: 1.7,
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}

/// Text input styled as a terminal field. Password fields get a reveal toggle.
class SField extends StatefulWidget {
  final String label;
  final TextEditingController controller;
  final bool obscure;
  final String? hint;
  final String? error;
  final TextInputType? keyboardType;
  final int maxLines;
  final int? maxLength;
  final ValueChanged<String>? onSubmitted;
  final ValueChanged<String>? onChanged;

  const SField({
    super.key,
    required this.label,
    required this.controller,
    this.obscure = false,
    this.hint,
    this.error,
    this.keyboardType,
    this.maxLines = 1,
    this.maxLength,
    this.onSubmitted,
    this.onChanged,
  });

  @override
  State<SField> createState() => _SFieldState();
}

class _SFieldState extends State<SField> {
  bool revealed = false;

  @override
  Widget build(BuildContext context) {
    final c = SpectraColors.of(context);
    final bad = widget.error != null;
    final shown = widget.obscure && revealed;

    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      mainAxisSize: MainAxisSize.min,
      children: [
        Text(
          widget.label.toUpperCase(),
          style: eyebrowStyle(c, color: bad ? c.alert : c.inkSoft),
        ),
        const SizedBox(height: 8),
        TextField(
          controller: widget.controller,
          obscureText: widget.obscure && !revealed,
          keyboardType: widget.keyboardType,
          maxLines: widget.obscure ? 1 : widget.maxLines,
          maxLength: widget.maxLength,
          onSubmitted: widget.onSubmitted,
          onChanged: widget.onChanged,
          style: TextStyle(
            color: c.ink,
            fontSize: 14,
            fontFamily: widget.maxLines > 1 ? null : 'monospace',
          ),
          decoration: InputDecoration(
            filled: true,
            fillColor: c.surfaceSunken,
            hintText: widget.hint,
            hintStyle: TextStyle(color: c.inkFaint, fontSize: 14),
            counterText: '',
            contentPadding:
                const EdgeInsets.symmetric(horizontal: 16, vertical: 14),
            suffixIcon: widget.obscure
                ? IconButton(
                    // Access keys are long and typed on field hardware, often
                    // one-handed. Refusing to show what was typed buys nothing
                    // — the value is already in memory — and costs a failed
                    // sign-in.
                    icon: Icon(
                      shown
                          ? Icons.visibility_off_outlined
                          : Icons.visibility_outlined,
                      size: 18,
                      color: c.inkFaint,
                    ),
                    tooltip: shown ? 'Hide' : 'Show',
                    onPressed: () => setState(() => revealed = !revealed),
                  )
                : null,
            border: _border(bad ? c.alert : c.edge),
            enabledBorder: _border(bad ? c.alert : c.edge),
            focusedBorder: _border(bad ? c.alert : c.cyan, width: 1.5),
          ),
        ),
        if (bad) ...[
          const SizedBox(height: 8),
          Text(widget.error!, style: TextStyle(color: c.alert, fontSize: 12)),
        ],
      ],
    );
  }

  OutlineInputBorder _border(Color color, {double width = 1}) =>
      OutlineInputBorder(
        borderRadius: BorderRadius.circular(12),
        borderSide: BorderSide(color: color, width: width),
      );
}

/// Labelled switch row: icon tile, title, subtitle, toggle.
class ToggleRow extends StatelessWidget {
  final String title;
  final String subtitle;
  final bool value;
  final ValueChanged<bool>? onChanged;
  final Accent accent;
  final IconData? icon;

  const ToggleRow({
    super.key,
    required this.title,
    required this.subtitle,
    required this.value,
    this.onChanged,
    this.accent = Accent.cyan,
    this.icon,
  });

  @override
  Widget build(BuildContext context) {
    final c = SpectraColors.of(context);
    final enabled = onChanged != null;
    final on = value && enabled;
    final color = accentColor(accent, c);

    return SpineCard(
      accent: on ? accent : Accent.faint,
      child: Row(
        children: [
          if (icon != null) ...[
            Container(
              width: 40,
              height: 40,
              decoration: BoxDecoration(
                color: on ? color.withValues(alpha: 0.10) : c.surfaceRaised,
                borderRadius: BorderRadius.circular(12),
              ),
              child: Icon(icon, size: 18, color: on ? color : c.inkFaint),
            ),
            const SizedBox(width: 16),
          ],
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              mainAxisSize: MainAxisSize.min,
              children: [
                Text(title,
                    style: TextStyle(
                        color: c.ink,
                        fontSize: 14,
                        fontWeight: FontWeight.w500)),
                const SizedBox(height: 4),
                Text(subtitle,
                    style: TextStyle(
                        color: c.inkFaint, fontSize: 12, height: 1.4)),
              ],
            ),
          ),
          const SizedBox(width: 12),
          Switch(
            value: value,
            onChanged: onChanged,
            activeThumbColor: Colors.white,
            activeTrackColor: color,
            inactiveTrackColor: c.surfaceRaised,
            inactiveThumbColor: Colors.white,
            trackOutlineColor: WidgetStatePropertyAll(c.edge),
          ),
        ],
      ),
    );
  }
}

/// Notice strip — never a dialog; the operator is often mid-task.
class Notice extends StatelessWidget {
  final String text;
  final Accent accent;
  final IconData icon;

  const Notice(
    this.text, {
    super.key,
    this.accent = Accent.warn,
    this.icon = Icons.warning_amber_rounded,
  });

  @override
  Widget build(BuildContext context) {
    final c = SpectraColors.of(context);
    final color = accentColor(accent, c);
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 12),
      decoration: BoxDecoration(
        color: color.withValues(alpha: 0.10),
        border: Border.all(color: color.withValues(alpha: 0.40)),
        borderRadius: BorderRadius.circular(12),
      ),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Icon(icon, size: 16, color: color),
          const SizedBox(width: 12),
          Expanded(
            child: Text(text,
                style: TextStyle(color: color, fontSize: 12, height: 1.5)),
          ),
        ],
      ),
    );
  }
}

class EmptyState extends StatelessWidget {
  final String text;
  const EmptyState(this.text, {super.key});

  @override
  Widget build(BuildContext context) {
    final c = SpectraColors.of(context);
    return Container(
      constraints: const BoxConstraints(minHeight: 120),
      alignment: Alignment.center,
      padding: const EdgeInsets.symmetric(horizontal: 24, vertical: 32),
      decoration: BoxDecoration(
        color: c.surfaceSunken,
        borderRadius: BorderRadius.circular(12),
      ),
      child: Text(text.toUpperCase(),
          textAlign: TextAlign.center, style: readoutStyle(c)),
    );
  }
}

/// Page heading with an eyebrow above it, and optional actions on the right.
class PageHeading extends StatelessWidget {
  final String eyebrow;
  final String title;
  final String? subtitle;
  final List<Widget> actions;

  const PageHeading({
    super.key,
    required this.eyebrow,
    required this.title,
    this.subtitle,
    this.actions = const [],
  });

  @override
  Widget build(BuildContext context) {
    final c = SpectraColors.of(context);
    return Padding(
      padding: const EdgeInsets.only(bottom: 32),
      child: Wrap(
        alignment: WrapAlignment.spaceBetween,
        crossAxisAlignment: WrapCrossAlignment.end,
        spacing: 16,
        runSpacing: 16,
        children: [
          ConstrainedBox(
            constraints: const BoxConstraints(maxWidth: 640),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              mainAxisSize: MainAxisSize.min,
              children: [
                Text(eyebrow.toUpperCase(),
                    style: eyebrowStyle(c, color: c.cyan)),
                const SizedBox(height: 8),
                Text(title, style: titleStyle(c)),
                if (subtitle != null) ...[
                  const SizedBox(height: 12),
                  Text(subtitle!, style: bodyStyle(c)),
                ],
              ],
            ),
          ),
          if (actions.isNotEmpty)
            Wrap(spacing: 12, runSpacing: 12, children: actions),
        ],
      ),
    );
  }
}

/// Says where a result actually came from. Trained weights, Gemini Vision and
/// placeholder output are three different claims, and a scan that carries no
/// perception at all has to declare it.
class ProvenanceNotice extends StatelessWidget {
  final ScanBackend backend;
  const ProvenanceNotice({super.key, required this.backend});

  @override
  Widget build(BuildContext context) {
    final demo = backend == ScanBackend.demo;
    return Notice(
      demo
          ? 'SIMULATED RESULT — nothing looked at these pixels. No trained '
              'model was present, so these regions are deterministic placeholders.'
          : 'GEMINI VISION — these regions come from a general-purpose vision '
              'model, not weights trained on your anomaly classes. Confidence '
              'is the model\'s own estimate, not a calibrated score.',
      accent: demo ? Accent.warn : Accent.violet,
      icon: demo ? Icons.warning_amber_rounded : Icons.auto_awesome,
    );
  }
}

/// Label/value row used in metadata blocks.
class FactRow extends StatelessWidget {
  final String label;
  final String value;
  const FactRow(this.label, this.value, {super.key});

  @override
  Widget build(BuildContext context) {
    final c = SpectraColors.of(context);
    return Padding(
      padding: const EdgeInsets.only(bottom: 12),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Expanded(flex: 2, child: Text(label, style: readoutStyle(c))),
          Expanded(
            flex: 3,
            child: Text(value,
                textAlign: TextAlign.right,
                style: readoutStyle(c, color: c.ink)),
          ),
        ],
      ),
    );
  }
}

/// Responsive tile grid — the web's `sm:grid-cols-2 lg:grid-cols-4`.
class TileGrid extends StatelessWidget {
  final List<Widget> children;
  final double minTileWidth;
  const TileGrid({super.key, required this.children, this.minTileWidth = 210});

  @override
  Widget build(BuildContext context) {
    return LayoutBuilder(
      builder: (context, constraints) {
        final columns =
            (constraints.maxWidth / minTileWidth).floor().clamp(1, 4);
        const gap = 16.0;
        final width =
            (constraints.maxWidth - gap * (columns - 1)) / columns;
        return Wrap(
          spacing: gap,
          runSpacing: gap,
          children: [
            for (final child in children)
              SizedBox(width: width, child: child),
          ],
        );
      },
    );
  }
}

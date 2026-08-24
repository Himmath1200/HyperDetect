import 'dart:convert';

import 'package:flutter/material.dart';
import 'package:image_picker/image_picker.dart';

import '../services.dart';
import '../theme.dart';
import 'widgets.dart';

/// Profile and settings — a port of `web/src/app/settings/page.tsx`.

const _interestOptions = [
  'Mineral exploration',
  'Vegetation & crop health',
  'Water quality',
  'Environmental compliance',
  'Infrastructure inspection',
  'Food & agriculture',
  'Defence & security',
  'Medical imaging',
  'Research & teaching',
  'Model training',
];

const _maxInterests = 8;

class ProfileScreen extends StatelessWidget {
  const ProfileScreen({super.key});

  @override
  Widget build(BuildContext context) {
    final state = AppScope.of(context);
    final c = SpectraColors.of(context);
    final profile = state.profile;
    final stats = state.stats;

    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        PageHeading(
          eyebrow: 'System configuration',
          title: 'Settings',
          subtitle: 'Configure your analysis interface and data protocols.',
          actions: [
            GhostButton(
              label: 'Sign Out',
              accent: Accent.alert,
              onPressed: state.signOut,
            ),
          ],
        ),

        SCard(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            mainAxisSize: MainAxisSize.min,
            children: [
              Row(
                children: [
                  Avatar(url: profile?.avatarUrl ?? '', size: 64),
                  const SizedBox(width: 16),
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        Eyebrow(profile?.credential ?? '', accent: Accent.cyan),
                        const SizedBox(height: 6),
                        Text(profile?.fullName ?? '—',
                            maxLines: 1,
                            overflow: TextOverflow.ellipsis,
                            style: TextStyle(
                                color: c.ink,
                                fontSize: 20,
                                fontWeight: FontWeight.bold)),
                        Text(profile?.email ?? '',
                            maxLines: 1,
                            overflow: TextOverflow.ellipsis,
                            style: TextStyle(
                                color: c.inkFaint,
                                fontSize: 11,
                                fontFamily: 'monospace')),
                      ],
                    ),
                  ),
                ],
              ),
              const SizedBox(height: 20),
              Wrap(
                spacing: 8,
                runSpacing: 8,
                children: [
                  SChip(profile?.role ?? 'Operator'),
                  SChip('Auth level ${profile?.authLevel ?? 0}',
                      accent: Accent.cyan, filled: true),
                  if ((profile?.organization ?? '').isNotEmpty)
                    SChip(profile!.organization),
                ],
              ),
              const SizedBox(height: 20),
              const Eyebrow('Interests'),
              const SizedBox(height: 10),
              if ((profile?.interests ?? const []).isEmpty)
                Text('None set. Add the survey domains you work in.',
                    style: TextStyle(color: c.inkFaint, fontSize: 12))
              else
                Wrap(
                  spacing: 8,
                  runSpacing: 8,
                  children: [
                    for (final i in profile!.interests)
                      SChip(i, accent: Accent.violet),
                  ],
                ),
              const SizedBox(height: 20),
              GhostButton(
                label: 'Edit profile',
                accent: Accent.cyan,
                expand: true,
                onPressed: () => Navigator.of(context).push(
                  MaterialPageRoute(builder: (_) => const EditProfileScreen()),
                ),
              ),
            ],
          ),
        ),

        const SizedBox(height: 24),
        TileGrid(minTileWidth: 240, children: [
          MetricTile(
              label: 'Total scans',
              value: '${stats.totalScans}',
              accent: Accent.cyan),
          MetricTile(
              label: 'Anomalies',
              value: '${stats.anomaliesDetected}',
              accent: Accent.alert),
        ]),

        const SizedBox(height: 24),
        SCard(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            mainAxisSize: MainAxisSize.min,
            children: [
              const Eyebrow('Appearance', accent: Accent.violet),
              const SizedBox(height: 10),
              Text(
                'Dark is built for low-light field work; light is easier in '
                'daylight. Normal follows your device.',
                style: TextStyle(color: c.inkFaint, fontSize: 12, height: 1.6),
              ),
              const SizedBox(height: 20),
              for (final entry in const [
                (
                  ThemeMode.dark,
                  'Dark',
                  Icons.dark_mode_outlined,
                  'The instrument panel. Built for low-light field work.'
                ),
                (
                  ThemeMode.light,
                  'Light',
                  Icons.light_mode_outlined,
                  'Daylight and printing. Deeper accents, white ground.'
                ),
                (
                  ThemeMode.system,
                  'Normal',
                  Icons.devices_outlined,
                  'Follows your device and changes with it.'
                ),
              ])
                Padding(
                  padding: const EdgeInsets.only(bottom: 12),
                  child: _ThemeOption(
                    label: entry.$2,
                    icon: entry.$3,
                    hint: entry.$4,
                    selected: state.themeMode == entry.$1,
                    onTap: () => state.setThemeMode(entry.$1),
                  ),
                ),
            ],
          ),
        ),

        const SizedBox(height: 24),
        SCard(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            mainAxisSize: MainAxisSize.min,
            children: [
              const Eyebrow('Feedback & support', accent: Accent.violet),
              const SizedBox(height: 12),
              Text(
                'Missed anomalies and false positives are what move the model. '
                'Send them and they arrive with the context attached.',
                style: bodyStyle(c),
              ),
              const SizedBox(height: 20),
              GhostButton(
                label: 'Send feedback',
                accent: Accent.violet,
                icon: Icons.chat_bubble_outline,
                onPressed: () => Navigator.of(context).push(
                  MaterialPageRoute(builder: (_) => const FeedbackScreen()),
                ),
              ),
            ],
          ),
        ),
      ],
    );
  }
}

class _ThemeOption extends StatelessWidget {
  final String label;
  final IconData icon;
  final String hint;
  final bool selected;
  final VoidCallback onTap;

  const _ThemeOption({
    required this.label,
    required this.icon,
    required this.hint,
    required this.selected,
    required this.onTap,
  });

  @override
  Widget build(BuildContext context) {
    final c = SpectraColors.of(context);
    return InkWell(
      onTap: onTap,
      borderRadius: BorderRadius.circular(16),
      child: Container(
        padding: const EdgeInsets.all(16),
        decoration: BoxDecoration(
          color: selected ? c.cyan.withValues(alpha: 0.06) : c.surfaceSunken,
          border: Border.all(color: selected ? c.cyan : c.edge),
          borderRadius: BorderRadius.circular(16),
        ),
        child: Row(
          children: [
            Container(
              width: 40,
              height: 40,
              decoration: BoxDecoration(
                color:
                    selected ? c.cyan.withValues(alpha: 0.10) : c.surfaceRaised,
                borderRadius: BorderRadius.circular(12),
              ),
              child:
                  Icon(icon, size: 20, color: selected ? c.cyan : c.inkFaint),
            ),
            const SizedBox(width: 16),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                mainAxisSize: MainAxisSize.min,
                children: [
                  Text(label,
                      style: TextStyle(
                          color: selected ? c.cyan : c.ink,
                          fontSize: 14,
                          fontWeight: FontWeight.bold)),
                  const SizedBox(height: 4),
                  Text(hint,
                      style: TextStyle(
                          color: c.inkSoft, fontSize: 12, height: 1.5)),
                ],
              ),
            ),
          ],
        ),
      ),
    );
  }
}

/// Round avatar. Decodes the inline `data:` URL the console stores, since this
/// project has no Cloud Storage.
class Avatar extends StatelessWidget {
  final String url;
  final double size;
  const Avatar({super.key, required this.url, required this.size});

  @override
  Widget build(BuildContext context) {
    final c = SpectraColors.of(context);
    Widget inner =
        Icon(Icons.person_outline, color: c.inkSoft, size: size * 0.42);

    if (url.startsWith('data:image')) {
      try {
        final bytes = base64Decode(url.substring(url.indexOf(',') + 1));
        inner =
            Image.memory(bytes, fit: BoxFit.cover, width: size, height: size);
      } catch (_) {
        /* fall through to the placeholder */
      }
    } else if (url.startsWith('http')) {
      inner = Image.network(url,
          fit: BoxFit.cover,
          width: size,
          height: size,
          errorBuilder: (_, _, _) =>
              Icon(Icons.person_outline, color: c.inkSoft, size: size * 0.42));
    }

    return Container(
      width: size,
      height: size,
      decoration: BoxDecoration(
        color: c.surfaceRaised,
        shape: BoxShape.circle,
        border: Border.all(color: c.cyan.withValues(alpha: 0.5), width: 2),
      ),
      child: ClipOval(child: Center(child: inner)),
    );
  }
}

/// Photo, identity fields and interests.
class EditProfileScreen extends StatefulWidget {
  const EditProfileScreen({super.key});

  @override
  State<EditProfileScreen> createState() => _EditProfileScreenState();
}

class _EditProfileScreenState extends State<EditProfileScreen> {
  final _name = TextEditingController();
  final _org = TextEditingController();
  final _role = TextEditingController();
  final _custom = TextEditingController();
  List<String> interests = [];
  String avatarUrl = '';
  bool saving = false;
  bool _seeded = false;
  String? error;

  @override
  void didChangeDependencies() {
    super.didChangeDependencies();
    // Not initState: reading an InheritedWidget there is illegal, because the
    // element is not attached to the tree yet.
    if (_seeded) return;
    _seeded = true;
    final p = AppScope.of(context).profile;
    _name.text = p?.fullName ?? '';
    _org.text = p?.organization ?? '';
    _role.text = p?.role ?? '';
    interests = List<String>.from(p?.interests ?? const []);
    avatarUrl = p?.avatarUrl ?? '';
  }

  @override
  void dispose() {
    _name.dispose();
    _org.dispose();
    _role.dispose();
    _custom.dispose();
    super.dispose();
  }

  /// Downscales before storing: there is no Cloud Storage here, so the image
  /// lives inline on the operator's own record and a full-size phone photo
  /// would be re-read on every load.
  Future<void> _pickPhoto() async {
    final picked = await ImagePicker().pickImage(
      source: ImageSource.gallery,
      maxWidth: 256,
      maxHeight: 256,
      imageQuality: 82,
    );
    if (picked == null) return;
    final bytes = await picked.readAsBytes();
    if (!mounted) return;
    setState(() => avatarUrl = 'data:image/jpeg;base64,${base64Encode(bytes)}');
  }

  void _toggle(String value) {
    setState(() {
      if (interests.contains(value)) {
        interests.remove(value);
      } else if (interests.length < _maxInterests) {
        interests.add(value);
      }
    });
  }

  void _addCustom() {
    final value = _custom.text.trim();
    if (value.isEmpty || interests.length >= _maxInterests) return;
    // Case-insensitive, so "water quality" does not join "Water quality".
    final exists = interests.any((i) => i.toLowerCase() == value.toLowerCase());
    if (!exists) setState(() => interests.add(value));
    _custom.clear();
  }

  Future<void> _save() async {
    if (_name.text.trim().isEmpty) {
      setState(() => error = 'Identity designation is required.');
      return;
    }
    setState(() {
      saving = true;
      error = null;
    });

    final state = AppScope.of(context);
    final failure = await state.updateProfile(state.profile!.copyWith(
      fullName: _name.text.trim(),
      organization: _org.text.trim(),
      role: _role.text.trim().isEmpty ? 'Operator' : _role.text.trim(),
      avatarUrl: avatarUrl,
      interests: interests,
    ));

    if (!mounted) return;
    if (failure != null) {
      setState(() {
        saving = false;
        error = failure;
      });
      return;
    }
    Navigator.of(context).pop();
  }

  @override
  Widget build(BuildContext context) {
    final c = SpectraColors.of(context);
    final full = interests.length >= _maxInterests;

    return Scaffold(
      backgroundColor: c.ground,
      appBar: AppBar(
        backgroundColor: c.chrome,
        surfaceTintColor: Colors.transparent,
        foregroundColor: c.ink,
        elevation: 0,
        shape: Border(bottom: BorderSide(color: c.edgeSoft)),
        title: Text('EDIT PROFILE',
            style: TextStyle(
                color: c.cyan,
                fontSize: 14,
                fontWeight: FontWeight.w900,
                letterSpacing: 2.0)),
      ),
      body: SingleChildScrollView(
        padding: const EdgeInsets.fromLTRB(20, 24, 20, 48),
        child: Center(
          child: ConstrainedBox(
            constraints: const BoxConstraints(maxWidth: 640),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                if (error != null) ...[
                  Notice(error!, accent: Accent.alert, icon: Icons.error_outline),
                  const SizedBox(height: 24),
                ],

                const Eyebrow('Photo'),
                const SizedBox(height: 12),
                Row(
                  children: [
                    Avatar(url: avatarUrl, size: 76),
                    const SizedBox(width: 18),
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        mainAxisSize: MainAxisSize.min,
                        children: [
                          Wrap(
                            spacing: 8,
                            runSpacing: 8,
                            children: [
                              GhostButton(
                                label: avatarUrl.isEmpty ? 'Upload' : 'Change',
                                accent: Accent.cyan,
                                onPressed: _pickPhoto,
                              ),
                              if (avatarUrl.isNotEmpty)
                                GhostButton(
                                  label: 'Remove',
                                  accent: Accent.alert,
                                  onPressed: () =>
                                      setState(() => avatarUrl = ''),
                                ),
                            ],
                          ),
                          const SizedBox(height: 10),
                          Text(
                            'Downscaled to 256px before it is stored. Not '
                            'saved until you press Save.',
                            style: TextStyle(
                                color: c.inkFaint, fontSize: 11, height: 1.5),
                          ),
                        ],
                      ),
                    ),
                  ],
                ),

                const SizedBox(height: 28),
                SField(label: 'Identity designation', controller: _name),
                const SizedBox(height: 18),
                SField(
                    label: 'Organisation',
                    controller: _org,
                    hint: 'Field unit or institution'),
                const SizedBox(height: 18),
                SField(label: 'Role', controller: _role),

                const SizedBox(height: 28),
                Row(
                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                  children: [
                    const Eyebrow('Interests'),
                    Text('${interests.length}/$_maxInterests',
                        style: readoutStyle(c)),
                  ],
                ),
                const SizedBox(height: 12),
                Wrap(
                  spacing: 8,
                  runSpacing: 8,
                  children: [
                    for (final option in _interestOptions)
                      _InterestChip(
                        label: option,
                        selected: interests.contains(option),
                        disabled: !interests.contains(option) && full,
                        onTap: () => _toggle(option),
                      ),
                    for (final extra
                        in interests.where((i) => !_interestOptions.contains(i)))
                      _InterestChip(
                        label: extra,
                        selected: true,
                        custom: true,
                        onTap: () => _toggle(extra),
                      ),
                  ],
                ),
                const SizedBox(height: 16),
                Row(
                  crossAxisAlignment: CrossAxisAlignment.end,
                  children: [
                    Expanded(
                      child: SField(
                        label: 'Add your own',
                        controller: _custom,
                        maxLength: 40,
                        hint: full ? 'Limit reached' : 'Type and press Add',
                        onSubmitted: (_) => _addCustom(),
                      ),
                    ),
                    const SizedBox(width: 12),
                    GhostButton(
                      label: 'Add',
                      onPressed: full ? null : _addCustom,
                    ),
                  ],
                ),

                const SizedBox(height: 32),
                SButton(
                    label: 'Save',
                    gradient: true,
                    loading: saving,
                    onPressed: _save),
              ],
            ),
          ),
        ),
      ),
    );
  }
}

class _InterestChip extends StatelessWidget {
  final String label;
  final bool selected;
  final bool disabled;
  final bool custom;
  final VoidCallback onTap;

  const _InterestChip({
    required this.label,
    required this.selected,
    required this.onTap,
    this.disabled = false,
    this.custom = false,
  });

  @override
  Widget build(BuildContext context) {
    final c = SpectraColors.of(context);
    final color = custom ? c.violet : c.cyan;

    return InkWell(
      onTap: disabled ? null : onTap,
      borderRadius: BorderRadius.circular(999),
      child: Container(
        padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 8),
        decoration: BoxDecoration(
          color: selected ? color.withValues(alpha: 0.10) : c.surfaceSunken,
          border: Border.all(color: selected ? color : c.edge),
          borderRadius: BorderRadius.circular(999),
        ),
        child: Row(
          mainAxisSize: MainAxisSize.min,
          children: [
            Text(label,
                style: TextStyle(
                  color: disabled ? c.inkFaint : (selected ? color : c.inkSoft),
                  fontSize: 12,
                )),
            if (custom) ...[
              const SizedBox(width: 8),
              Icon(Icons.close, size: 12, color: color),
            ],
          ],
        ),
      ),
    );
  }
}

/// Operator feedback, written to `feedback/{uid}`.
class FeedbackScreen extends StatefulWidget {
  const FeedbackScreen({super.key});

  @override
  State<FeedbackScreen> createState() => _FeedbackScreenState();
}

class _FeedbackScreenState extends State<FeedbackScreen> {
  static const _categories = {
    'bug': 'Something broke',
    'accuracy': 'Detection quality',
    'feature': 'Feature request',
    'praise': 'What works well',
    'other': 'Anything else',
  };

  String category = 'bug';
  int rating = 0;
  final _message = TextEditingController();
  bool busy = false;
  bool sent = false;
  String? error;

  @override
  void dispose() {
    _message.dispose();
    super.dispose();
  }

  Future<void> _send() async {
    if (_message.text.trim().length < 10) {
      setState(() => error = 'Tell us a little more — at least a sentence.');
      return;
    }
    setState(() {
      busy = true;
      error = null;
    });

    final failure = await AppScope.of(context).sendFeedback(
      category: category,
      rating: rating,
      message: _message.text,
      route: '/settings',
    );

    if (!mounted) return;
    setState(() {
      busy = false;
      error = failure;
      sent = failure == null;
    });
  }

  @override
  Widget build(BuildContext context) {
    final c = SpectraColors.of(context);

    return Scaffold(
      backgroundColor: c.ground,
      appBar: AppBar(
        backgroundColor: c.chrome,
        surfaceTintColor: Colors.transparent,
        foregroundColor: c.ink,
        elevation: 0,
        shape: Border(bottom: BorderSide(color: c.edgeSoft)),
        title: Text('FEEDBACK',
            style: TextStyle(
                color: c.cyan,
                fontSize: 14,
                fontWeight: FontWeight.w900,
                letterSpacing: 2.0)),
      ),
      body: SingleChildScrollView(
        padding: const EdgeInsets.fromLTRB(20, 24, 20, 48),
        child: Center(
          child: ConstrainedBox(
            constraints: const BoxConstraints(maxWidth: 640),
            child: sent
                ? SCard(
                    accent: Accent.cyan,
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        const Eyebrow('Operator feedback', accent: Accent.cyan),
                        const SizedBox(height: 10),
                        Text('Thanks — that helps', style: titleStyle(c)),
                        const SizedBox(height: 12),
                        Text(
                          'Your report reached the team. Detection-quality '
                          'notes are the ones that change the model, so they '
                          'are read first.',
                          style: bodyStyle(c),
                        ),
                      ],
                    ),
                  )
                : Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      const Eyebrow('What is this about?'),
                      const SizedBox(height: 12),
                      for (final entry in _categories.entries)
                        Padding(
                          padding: const EdgeInsets.only(bottom: 8),
                          child: InkWell(
                            onTap: () => setState(() => category = entry.key),
                            borderRadius: BorderRadius.circular(12),
                            child: Container(
                              width: double.infinity,
                              padding: const EdgeInsets.symmetric(
                                  horizontal: 16, vertical: 14),
                              decoration: BoxDecoration(
                                color: category == entry.key
                                    ? c.cyan.withValues(alpha: 0.06)
                                    : c.surfaceSunken,
                                border: Border.all(
                                    color: category == entry.key
                                        ? c.cyan
                                        : c.edge),
                                borderRadius: BorderRadius.circular(12),
                              ),
                              child: Text(entry.value,
                                  style: TextStyle(
                                    color:
                                        category == entry.key ? c.cyan : c.ink,
                                    fontSize: 14,
                                    fontWeight: FontWeight.w600,
                                  )),
                            ),
                          ),
                        ),

                      const SizedBox(height: 24),
                      const Eyebrow('How is the console working for you?'),
                      const SizedBox(height: 8),
                      Row(
                        children: [
                          for (var star = 1; star <= 5; star++)
                            IconButton(
                              onPressed: () => setState(
                                  () => rating = rating == star ? 0 : star),
                              icon: Icon(
                                star <= rating ? Icons.star : Icons.star_border,
                                color: star <= rating ? c.warn : c.inkFaint,
                              ),
                            ),
                          const SizedBox(width: 8),
                          Text(rating == 0 ? 'not rated' : '$rating/5',
                              style: readoutStyle(c)),
                        ],
                      ),

                      const SizedBox(height: 20),
                      SField(
                        label: 'Your notes',
                        controller: _message,
                        maxLines: 6,
                        maxLength: 1200,
                        error: error,
                        hint: 'What happened, what you expected, and anything '
                            'we would need to reproduce it.',
                      ),

                      const SizedBox(height: 24),
                      SButton(
                          label: 'Send',
                          gradient: true,
                          loading: busy,
                          onPressed: _send),
                      const SizedBox(height: 16),
                      Text(
                        'Prefer email or an attachment? Write to $contactEmail',
                        style: TextStyle(
                            color: c.inkFaint, fontSize: 11, height: 1.5),
                      ),
                    ],
                  ),
          ),
        ),
      ),
    );
  }
}

import 'package:flutter/material.dart';

import 'screens/widgets.dart';
import 'services.dart';
import 'theme.dart';

/// Chrome for every signed-in route — a Flutter mirror of
/// `web/src/components/AppShell.tsx`.
///
/// A 240px sidebar on desktop and a bottom tab bar on the phone: the same four
/// primary destinations, the same "Reference" group, the same 56px header with
/// the status pill, version chip and account button. The breakpoint matches
/// Tailwind's `lg` (1024px), so the browser build switches at exactly the point
/// the console does.

const double kSidebarWidth = 240;
const double kLgBreakpoint = 1024;
const double kContentMaxWidth = 1152; // Tailwind max-w-6xl

class NavItem {
  final String label;
  final IconData icon;
  const NavItem(this.label, this.icon);
}

/// Primary destinations — also the mobile tab bar.
const kNav = [
  NavItem('Home', Icons.desktop_windows_outlined),
  NavItem('Upload', Icons.cloud_upload_outlined),
  NavItem('History', Icons.insert_chart_outlined),
  NavItem('Profile', Icons.person_outline),
];

/// Secondary destinations — the sidebar's "Reference" group.
const kSecondary = [
  NavItem('Telemetry', Icons.timeline),
  NavItem('Knowledge Base', Icons.menu_book_outlined),
  NavItem('About us', Icons.info_outline),
];

class AppShell extends StatelessWidget {
  final int index;
  final ValueChanged<int> onSelect;
  final Widget child;

  /// Shown as the header's live pill, e.g. "Neural gateway active".
  final String? status;

  const AppShell({
    super.key,
    required this.index,
    required this.onSelect,
    required this.child,
    this.status,
  });

  @override
  Widget build(BuildContext context) {
    final c = SpectraColors.of(context);
    final wide = MediaQuery.sizeOf(context).width >= kLgBreakpoint;

    final main = Column(
      children: [
        _Header(status: status, showBrand: !wide),
        Expanded(
          child: SingleChildScrollView(
            padding: EdgeInsets.fromLTRB(
              wide ? 32 : 16,
              24,
              wide ? 32 : 16,
              wide ? 48 : 112,
            ),
            child: Center(
              child: ConstrainedBox(
                constraints:
                    const BoxConstraints(maxWidth: kContentMaxWidth),
                child: child,
              ),
            ),
          ),
        ),
      ],
    );

    return Scaffold(
      body: Container(
        // The page wash is part of the design in both themes, so it is painted
        // rather than inherited.
        decoration: BoxDecoration(
          gradient: LinearGradient(
            begin: Alignment.topCenter,
            end: Alignment.bottomCenter,
            colors: c.pageWash,
            stops: const [0, 0.45, 1],
          ),
        ),
        child: SafeArea(
          child: wide
              ? Row(
                  children: [
                    _Sidebar(index: index, onSelect: onSelect),
                    Expanded(child: main),
                  ],
                )
              : main,
        ),
      ),
      bottomNavigationBar: wide ? null : _MobileTabs(index: index, onSelect: onSelect),
    );
  }
}

class _Sidebar extends StatelessWidget {
  final int index;
  final ValueChanged<int> onSelect;
  const _Sidebar({required this.index, required this.onSelect});

  @override
  Widget build(BuildContext context) {
    final c = SpectraColors.of(context);
    final state = AppScope.of(context);

    return Container(
      width: kSidebarWidth,
      padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 24),
      decoration: BoxDecoration(
        color: c.chrome,
        border: Border(right: BorderSide(color: c.edgeSoft)),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Padding(
            padding: const EdgeInsets.symmetric(horizontal: 8),
            child: Row(
              children: [
                Icon(Icons.grid_view, size: 20, color: c.cyan),
                const SizedBox(width: 10),
                Text('SPECTRA_AI',
                    style: TextStyle(
                      color: c.cyan,
                      fontSize: 14,
                      fontWeight: FontWeight.w900,
                      letterSpacing: 2.0,
                    )),
              ],
            ),
          ),
          const SizedBox(height: 32),

          for (var i = 0; i < kNav.length; i++)
            Padding(
              padding: const EdgeInsets.only(bottom: 4),
              child: _SidebarLink(
                item: kNav[i],
                selected: index == i,
                onTap: () => onSelect(i),
              ),
            ),

          const SizedBox(height: 32),
          const Padding(
            padding: EdgeInsets.symmetric(horizontal: 12),
            child: Eyebrow('Reference'),
          ),
          const SizedBox(height: 12),
          for (var i = 0; i < kSecondary.length; i++)
            Padding(
              padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 6),
              child: InkWell(
                onTap: () => onSelect(kNav.length + i),
                child: Text(
                  kSecondary[i].label,
                  style: TextStyle(
                    color: index == kNav.length + i ? c.cyan : c.inkFaint,
                    fontSize: 12,
                  ),
                ),
              ),
            ),

          const Spacer(),
          Container(
            padding: const EdgeInsets.all(12),
            decoration: BoxDecoration(
              color: c.surface,
              border: Border.all(color: c.edgeSoft),
              borderRadius: BorderRadius.circular(12),
            ),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              mainAxisSize: MainAxisSize.min,
              children: [
                Text(
                  state.profile?.fullName ?? '',
                  maxLines: 1,
                  overflow: TextOverflow.ellipsis,
                  style: TextStyle(
                      color: c.ink, fontSize: 12, fontWeight: FontWeight.w500),
                ),
                const SizedBox(height: 4),
                Text(
                  state.profile?.email ?? '',
                  maxLines: 1,
                  overflow: TextOverflow.ellipsis,
                  style: TextStyle(
                      color: c.inkFaint, fontSize: 10, fontFamily: 'monospace'),
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }
}

class _SidebarLink extends StatelessWidget {
  final NavItem item;
  final bool selected;
  final VoidCallback onTap;
  const _SidebarLink({
    required this.item,
    required this.selected,
    required this.onTap,
  });

  @override
  Widget build(BuildContext context) {
    final c = SpectraColors.of(context);
    return InkWell(
      onTap: onTap,
      borderRadius: BorderRadius.circular(12),
      child: Container(
        padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 10),
        decoration: BoxDecoration(
          color: selected ? c.cyan.withValues(alpha: 0.10) : null,
          borderRadius: BorderRadius.circular(12),
        ),
        child: Row(
          children: [
            Icon(item.icon, size: 16, color: selected ? c.cyan : c.inkFaint),
            const SizedBox(width: 12),
            Expanded(
              child: Text(
                item.label.toUpperCase(),
                style: TextStyle(
                  color: selected ? c.cyan : c.inkFaint,
                  fontSize: 12,
                  fontWeight: FontWeight.w600,
                  letterSpacing: 1.4,
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class _Header extends StatelessWidget {
  final String? status;
  final bool showBrand;
  const _Header({this.status, required this.showBrand});

  @override
  Widget build(BuildContext context) {
    final c = SpectraColors.of(context);

    return Container(
      height: 56,
      padding: EdgeInsets.symmetric(horizontal: showBrand ? 16 : 32),
      decoration: BoxDecoration(
        color: c.chrome.withValues(alpha: 0.95),
        border: Border(bottom: BorderSide(color: c.edgeSoft)),
      ),
      child: Row(
        children: [
          if (showBrand) ...[
            Icon(Icons.grid_view, size: 20, color: c.cyan),
            const SizedBox(width: 8),
            Text('SPECTRA_AI',
                style: TextStyle(
                  color: c.cyan,
                  fontSize: 14,
                  fontWeight: FontWeight.w900,
                  letterSpacing: 1.7,
                )),
          ],
          if (status != null && !showBrand)
            Container(
              padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 5),
              decoration: BoxDecoration(
                border: Border.all(color: c.cyan.withValues(alpha: 0.35)),
                borderRadius: BorderRadius.circular(999),
              ),
              child: Row(
                mainAxisSize: MainAxisSize.min,
                children: [
                  const PulseDot(),
                  const SizedBox(width: 8),
                  Text(status!.toUpperCase(),
                      style: TextStyle(
                        color: c.cyan,
                        fontSize: 10,
                        fontFamily: 'monospace',
                        letterSpacing: 0.8,
                      )),
                ],
              ),
            ),
          const Spacer(),
          SChip('v$appVersion'),
          const SizedBox(width: 12),
          const _AccountButton(),
        ],
      ),
    );
  }
}

/// The avatar pop-up: identity, appearance, and sign-out.
class _AccountButton extends StatelessWidget {
  const _AccountButton();

  @override
  Widget build(BuildContext context) {
    final c = SpectraColors.of(context);
    final state = AppScope.of(context);
    final initials = (state.profile?.fullName ?? '')
        .split(RegExp(r'\s+'))
        .where((p) => p.isNotEmpty)
        .take(2)
        .map((p) => p[0].toUpperCase())
        .join();

    return PopupMenuButton<String>(
      tooltip: 'Account',
      color: c.surface,
      offset: const Offset(0, 44),
      shape: RoundedRectangleBorder(
        borderRadius: BorderRadius.circular(16),
        side: BorderSide(color: c.edge),
      ),
      onSelected: (value) {
        switch (value) {
          case 'dark':
            state.setThemeMode(ThemeMode.dark);
          case 'light':
            state.setThemeMode(ThemeMode.light);
          case 'system':
            state.setThemeMode(ThemeMode.system);
          case 'signout':
            state.signOut();
        }
      },
      itemBuilder: (context) => [
        PopupMenuItem(
          enabled: false,
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            mainAxisSize: MainAxisSize.min,
            children: [
              Text(state.profile?.fullName ?? '',
                  style: TextStyle(
                      color: c.ink,
                      fontSize: 13,
                      fontWeight: FontWeight.bold)),
              const SizedBox(height: 2),
              Text(state.profile?.email ?? '',
                  style: TextStyle(
                      color: c.inkFaint,
                      fontSize: 10,
                      fontFamily: 'monospace')),
            ],
          ),
        ),
        const PopupMenuDivider(),
        _themeItem(c, 'dark', 'Dark', Icons.dark_mode_outlined, state),
        _themeItem(c, 'light', 'Light', Icons.light_mode_outlined, state),
        _themeItem(c, 'system', 'Normal', Icons.devices_outlined, state),
        const PopupMenuDivider(),
        PopupMenuItem(
          value: 'signout',
          child: Row(
            children: [
              Icon(Icons.logout, size: 16, color: c.alert),
              const SizedBox(width: 12),
              Text('Sign out', style: TextStyle(color: c.alert, fontSize: 13)),
            ],
          ),
        ),
      ],
      child: Container(
        width: 32,
        height: 32,
        alignment: Alignment.center,
        decoration: BoxDecoration(
          color: c.surfaceRaised,
          shape: BoxShape.circle,
          border: Border.all(color: c.cyan.withValues(alpha: 0.40)),
        ),
        child: initials.isEmpty
            ? Icon(Icons.person_outline, size: 16, color: c.inkSoft)
            : Text(initials,
                style: TextStyle(
                    color: c.inkSoft,
                    fontSize: 11,
                    fontWeight: FontWeight.bold)),
      ),
    );
  }

  PopupMenuItem<String> _themeItem(SpectraColors c, String value, String label,
      IconData icon, AppState state) {
    final selected = state.themeMode.name == value;
    return PopupMenuItem(
      value: value,
      child: Row(
        children: [
          Icon(icon, size: 16, color: selected ? c.cyan : c.inkFaint),
          const SizedBox(width: 12),
          Text(label,
              style: TextStyle(
                  color: selected ? c.cyan : c.inkSoft, fontSize: 13)),
          if (selected) ...[
            const Spacer(),
            Icon(Icons.check, size: 14, color: c.cyan),
          ],
        ],
      ),
    );
  }
}

class _MobileTabs extends StatelessWidget {
  final int index;
  final ValueChanged<int> onSelect;
  const _MobileTabs({required this.index, required this.onSelect});

  @override
  Widget build(BuildContext context) {
    final c = SpectraColors.of(context);
    return Container(
      decoration: BoxDecoration(
        color: c.chrome.withValues(alpha: 0.95),
        border: Border(top: BorderSide(color: c.edgeSoft)),
      ),
      child: SafeArea(
        top: false,
        child: Row(
          children: [
            for (var i = 0; i < kNav.length; i++)
              Expanded(
                child: InkWell(
                  onTap: () => onSelect(i),
                  child: Padding(
                    padding: const EdgeInsets.symmetric(vertical: 10),
                    child: Column(
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        Container(
                          width: 40,
                          height: 24,
                          alignment: Alignment.center,
                          decoration: BoxDecoration(
                            color: index == i
                                ? c.cyan.withValues(alpha: 0.10)
                                : null,
                            borderRadius: BorderRadius.circular(8),
                          ),
                          child: Icon(kNav[i].icon,
                              size: 18,
                              color: index == i ? c.cyan : c.inkFaint),
                        ),
                        const SizedBox(height: 4),
                        Text(
                          kNav[i].label.toUpperCase(),
                          style: TextStyle(
                            color: index == i ? c.cyan : c.inkFaint,
                            fontSize: 9,
                            fontFamily: 'monospace',
                            letterSpacing: 0.8,
                          ),
                        ),
                      ],
                    ),
                  ),
                ),
              ),
          ],
        ),
      ),
    );
  }
}

import 'package:firebase_core/firebase_core.dart';
import 'package:flutter/material.dart';

import 'firebase_options.dart';
import 'screens/about.dart';
import 'screens/dashboard.dart';
import 'screens/history.dart';
import 'screens/knowledge.dart';
import 'screens/login.dart';
import 'screens/profile.dart';
import 'screens/telemetry.dart';
import 'screens/upload.dart';
import 'screens/widgets.dart';
import 'services.dart';
import 'shell.dart';
import 'theme.dart';

/// HyperDetect AI — one Flutter codebase for Android and the browser.
///
/// The UI is a direct port of the Next.js console: same palette, same sidebar
/// and header, same component vocabulary (see `screens/widgets.dart`), same
/// destinations. All three clients read and write the same Realtime Database
/// nodes, so a scan made on any of them appears on the others.
Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();

  // Options are passed explicitly because the web target has no
  // google-services.json to read. Failing soft keeps the app launchable so the
  // operator sees a real message instead of a dead screen.
  String? bootError;
  try {
    await Firebase.initializeApp(
      options: DefaultFirebaseOptions.currentPlatform,
    );
  } catch (e) {
    bootError = '$e';
  }

  runApp(HyperDetectApp(bootError: bootError));
}

class HyperDetectApp extends StatefulWidget {
  final String? bootError;
  const HyperDetectApp({super.key, this.bootError});

  @override
  State<HyperDetectApp> createState() => _HyperDetectAppState();
}

class _HyperDetectAppState extends State<HyperDetectApp> {
  final AppState state = AppState();

  @override
  void initState() {
    super.initState();
    if (widget.bootError == null) state.bind();
  }

  @override
  Widget build(BuildContext context) {
    return AppScope(
      state: state,
      child: AnimatedBuilder(
        animation: state,
        builder: (context, _) => MaterialApp(
          title: 'SPECTRA_AI — HyperDetect',
          debugShowCheckedModeBanner: false,
          theme: buildTheme(Brightness.light),
          darkTheme: buildTheme(Brightness.dark),
          // Dark is the default: this console is an instrument panel, and an
          // operator on a light-themed OS should not have it turn white without
          // asking. Light and Normal stay one tap away in the account menu.
          themeMode: state.themeMode,
          home: widget.bootError != null
              ? _BootFailure(message: widget.bootError!)
              : const _Gateway(),
        ),
      ),
    );
  }
}

/// Resolves auth state, then routes. Waits for `ready` so a signed-in operator
/// is never bounced to the login screen during the auth round trip.
class _Gateway extends StatelessWidget {
  const _Gateway();

  @override
  Widget build(BuildContext context) {
    final state = AppScope.of(context);
    if (!state.ready) {
      return Scaffold(
        body: Center(
          child: Row(
            mainAxisSize: MainAxisSize.min,
            children: [
              const PulseDot(),
              const SizedBox(width: 12),
              Text('RESTORING SESSION…',
                  style: readoutStyle(SpectraColors.of(context))),
            ],
          ),
        ),
      );
    }
    return state.signedIn ? const HomeShell() : const LoginScreen();
  }
}

class _BootFailure extends StatelessWidget {
  final String message;
  const _BootFailure({required this.message});

  @override
  Widget build(BuildContext context) {
    final c = SpectraColors.of(context);
    return Scaffold(
      body: Center(
        child: SingleChildScrollView(
          padding: const EdgeInsets.all(28),
          child: ConstrainedBox(
            constraints: const BoxConstraints(maxWidth: 520),
            child: SCard(
              accent: Accent.warn,
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                mainAxisSize: MainAxisSize.min,
                children: [
                  const Eyebrow('Configuration', accent: Accent.warn),
                  const SizedBox(height: 10),
                  Text('Firebase is not configured', style: titleStyle(c)),
                  const SizedBox(height: 12),
                  Text(
                    'Run "flutterfire configure --project=hyperdetectai-46288" '
                    'in the mobile/ directory, then rebuild. Sign-in and sync '
                    'need it.',
                    style: bodyStyle(c),
                  ),
                  const SizedBox(height: 18),
                  Container(
                    padding: const EdgeInsets.all(12),
                    decoration: BoxDecoration(
                      color: c.surfaceSunken,
                      borderRadius: BorderRadius.circular(12),
                    ),
                    child: Text(message, style: readoutStyle(c)),
                  ),
                ],
              ),
            ),
          ),
        ),
      ),
    );
  }
}

/// The signed-in shell. Index order matches `kNav` then `kSecondary`.
class HomeShell extends StatefulWidget {
  const HomeShell({super.key});

  @override
  State<HomeShell> createState() => _HomeShellState();
}

class _HomeShellState extends State<HomeShell> {
  int index = 0;

  static const List<String?> _status = [
    'Neural gateway active',
    'Ingest ready',
    null,
    null,
    'Telemetry live',
    null,
    null,
  ];

  Widget get _page => switch (index) {
        0 => const DashboardScreen(),
        1 => const UploadScreen(),
        2 => const HistoryScreen(),
        3 => const ProfileScreen(),
        4 => const TelemetryScreen(),
        5 => const KnowledgeScreen(),
        _ => const AboutScreen(),
      };

  @override
  Widget build(BuildContext context) {
    return AppShell(
      index: index,
      onSelect: (i) => setState(() => index = i),
      status: _status[index.clamp(0, _status.length - 1)],
      child: _page,
    );
  }
}

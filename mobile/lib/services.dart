import 'package:firebase_auth/firebase_auth.dart';
import 'package:firebase_core/firebase_core.dart';
import 'package:firebase_database/firebase_database.dart';
import 'package:flutter/material.dart';

import 'models.dart';

/// Firebase wiring and app state.
///
/// The database region is named explicitly on purpose. This project's instance
/// lives in `asia-southeast1`, and the default `FirebaseDatabase.instance`
/// resolves to the project's us-central1 instance — which reads as a perfectly
/// working app against an empty database, the least debuggable failure there is.
const String databaseUrl =
    'https://hyperdetectai-46288-default-rtdb.asia-southeast1.firebasedatabase.app';

const String contactEmail = 'regondamaruthi@gmail.com';
const String contactWhatsAppDisplay = '+91 78938 90241';
const String contactWhatsAppE164 = '917893890241';
const String appVersion = '4.0.2';

FirebaseDatabase get db => FirebaseDatabase.instanceFor(
      app: Firebase.app(),
      databaseURL: databaseUrl,
    );

/// Turns a Firebase auth error into something a human can act on.
String authMessage(Object error) {
  final code = error is FirebaseAuthException ? error.code : '';
  switch (code) {
    case 'email-already-in-use':
      return 'An operator is already registered with that email.';
    case 'invalid-email':
      return 'That email address is not valid.';
    case 'weak-password':
      return 'Access key is too weak. Use at least 8 characters.';
    case 'user-not-found':
      return 'No operator registered with that email.';
    case 'wrong-password':
    case 'invalid-credential':
      return 'Incorrect email or access key.';
    case 'too-many-requests':
      return 'Too many attempts. Wait a moment and try again.';
    case 'network-request-failed':
      return 'Network unreachable. Check your connection.';
    case 'operation-not-allowed':
      return 'That sign-in method is not enabled in the Firebase console.';
    default:
      return error is FirebaseAuthException
          ? (error.message ?? 'Authentication failed.')
          : 'Authentication failed.';
  }
}

/// Returns an error message, or null when the input is acceptable.
String? validateCredentials(String email, String password) {
  if (email.trim().isEmpty) return 'Email terminal is required.';
  if (!RegExp(r'^[^\s@]+@[^\s@]+\.[^\s@]+$').hasMatch(email.trim())) {
    return 'That email address is not valid.';
  }
  if (password.length < 8) {
    return 'Access key must be at least 8 characters.';
  }
  return null;
}

/// Session, profile and scan history for the signed-in operator.
class AppState extends ChangeNotifier {
  OperatorProfile? _profile;
  List<ScanRecord> _scans = const [];
  bool _ready = false;
  ThemeMode _themeMode = ThemeMode.system;

  OperatorProfile? get profile => _profile;
  List<ScanRecord> get scans => _scans;
  ScanStats get stats => ScanStats.of(_scans);
  bool get ready => _ready;
  bool get signedIn => _profile != null;
  ThemeMode get themeMode => _themeMode;

  void setThemeMode(ThemeMode mode) {
    _themeMode = mode;
    notifyListeners();
  }

  /// Watches auth state so a restored session lands without a manual sign-in.
  void bind() {
    FirebaseAuth.instance.authStateChanges().listen((user) async {
      if (user == null) {
        _profile = null;
        _scans = const [];
        _ready = true;
        notifyListeners();
        return;
      }
      _profile = await _loadProfile(user);
      _scans = await loadScans(user.uid);
      _ready = true;
      notifyListeners();
    });
  }

  Future<OperatorProfile> _loadProfile(User user) async {
    final fallback = OperatorProfile(
      uid: user.uid,
      fullName: user.displayName ?? user.email?.split('@').first ?? 'Operator',
      email: user.email ?? '',
      organization: '',
      role: 'Field Operator',
      credential: 'Spectral Analysis Authorization',
      authLevel: 7,
      avatarUrl: user.photoURL ?? '',
      interests: const [],
      createdAt: DateTime.now().millisecondsSinceEpoch,
    );

    try {
      final snap = await db.ref('users/${user.uid}').get();
      final value = snap.value;
      if (value is Map) {
        return OperatorProfile.fromMap(
          user.uid,
          Map<String, dynamic>.from(value),
        );
      }
      // No node yet — normal for a first Google sign-in, which never goes
      // through registration. Seed it so the profile screen has something.
      await db.ref('users/${user.uid}').set(fallback.toMap());
    } catch (_) {
      // A rules failure or a dead connection must not block sign-in.
    }
    return fallback;
  }

  Future<List<ScanRecord>> loadScans(String uid) async {
    try {
      final snap = await db
          .ref('scans/$uid')
          .orderByChild('createdAt')
          .limitToLast(100)
          .get();

      final out = <ScanRecord>[];
      for (final child in snap.children) {
        final value = child.value;
        if (value is! Map) continue;
        final record =
            ScanRecord.fromNode(Map<String, dynamic>.from(value));
        if (record != null) out.add(record);
      }
      out.sort((a, b) => b.createdAt.compareTo(a.createdAt));
      return out;
    } catch (_) {
      return const [];
    }
  }

  Future<void> refresh() async {
    final uid = _profile?.uid;
    if (uid == null) return;
    _scans = await loadScans(uid);
    notifyListeners();
  }

  /// Applies the edit locally first, then persists. A failed write is reported
  /// rather than rolled back — silently reverting a field somebody just typed
  /// reads as a bug.
  Future<String?> updateProfile(OperatorProfile next) async {
    _profile = next;
    notifyListeners();
    try {
      if (next.fullName.isNotEmpty) {
        await FirebaseAuth.instance.currentUser
            ?.updateDisplayName(next.fullName);
      }
      await db.ref('users/${next.uid}').set(next.toMap());
      return null;
    } catch (e) {
      return 'Could not save your profile: $e';
    }
  }

  Future<String?> signIn(String email, String password) async {
    final invalid = validateCredentials(email, password);
    if (invalid != null) return invalid;
    try {
      await FirebaseAuth.instance.signInWithEmailAndPassword(
        email: email.trim(),
        password: password,
      );
      return null;
    } catch (e) {
      return authMessage(e);
    }
  }

  Future<String?> register(
    String fullName,
    String email,
    String password,
    String organization,
  ) async {
    if (fullName.trim().isEmpty) return 'Identity designation is required.';
    final invalid = validateCredentials(email, password);
    if (invalid != null) return invalid;

    try {
      final cred = await FirebaseAuth.instance.createUserWithEmailAndPassword(
        email: email.trim(),
        password: password,
      );
      await cred.user?.updateDisplayName(fullName);

      final created = OperatorProfile(
        uid: cred.user!.uid,
        fullName: fullName,
        email: email.trim(),
        organization: organization,
        role: 'Field Operator',
        credential: 'Spectral Analysis Authorization',
        authLevel: 7,
        avatarUrl: '',
        interests: const [],
        createdAt: DateTime.now().millisecondsSinceEpoch,
      );
      await db.ref('users/${created.uid}').set(created.toMap());
      return null;
    } catch (e) {
      return authMessage(e);
    }
  }

  Future<String?> resetPassword(String email) async {
    if (email.trim().isEmpty) return 'Enter your email first.';
    try {
      await FirebaseAuth.instance.sendPasswordResetEmail(email: email.trim());
      return null;
    } catch (e) {
      return authMessage(e);
    }
  }

  Future<void> signOut() async {
    await FirebaseAuth.instance.signOut();
  }

  /// Operator feedback, written to the one tree an authenticated operator may
  /// append to without being able to read anyone else's.
  Future<String?> sendFeedback({
    required String category,
    required int rating,
    required String message,
    required String route,
  }) async {
    final uid = _profile?.uid;
    if (uid == null) return 'No operator is signed in.';
    try {
      final node = db.ref('feedback/$uid').push();
      await node.set({
        'id': node.key,
        'ownerUid': uid,
        'name': _profile?.fullName ?? '',
        'email': _profile?.email ?? '',
        'category': category,
        'rating': rating,
        'message': message.trim(),
        'scanId': '',
        'route': route,
        'appVersion': appVersion,
        'userAgent': 'android-flutter',
        'createdAt': DateTime.now().millisecondsSinceEpoch,
        'synced': true,
      });
      return null;
    } catch (e) {
      return 'Could not send: $e';
    }
  }
}

/// Inherited handle on [AppState] — one store, reachable from any screen.
///
/// Lives here rather than beside the app widget so the shell and the screens
/// can reach it without importing `main.dart` and closing an import cycle.
class AppScope extends InheritedNotifier<AppState> {
  const AppScope({super.key, required AppState state, required super.child})
      : super(notifier: state);

  static AppState of(BuildContext context) {
    final scope = context.dependOnInheritedWidgetOfExactType<AppScope>();
    assert(scope != null, 'AppScope is missing above this widget');
    return scope!.notifier!;
  }
}
